package com.kingzcheung.xime.translate

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.kingzcheung.xime.settings.BilingualTranslationTarget
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.util.FileLogger
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 在线翻译自学习词库（用户 12-23 定义）：
 * - **记录**：在线翻译接口返回译文时立即记入（不需要等上划/长按输出）；离线模型和离线词典的译文不记。
 * - **区分语言方向**：每条记录带语言对（如 `zh>en`，也可手动添加 en>ja 等语言对）；
 *   双语候选查询只取 `zh>目标语言` 的记录，切换翻译类型时不会串方向。
 * - **区分模型**：每条记录带模型标识（OpenAI 兼容「地址+模型名」/ 讯飞星火 / 讯飞机器翻译）。
 * - **使用**：查询时最优先于离线词典和在线/离线模型，且没有 0.3 秒防抖限制；设置里选择用哪个模型的记录
 *   （默认自动跟随当前在线接口）。
 * - **管理**：可在设置里查看、修改、删除，可导出/导入 TSV 文件（`原文\t译文\t语言对\t模型`）。
 *
 * 存储：应用私有目录下的 TSV 文件，后台线程加载；学习/修改/导入在调用方线程上追加或重写。
 */
object BilingualMemoryDictionary {
    const val FILE_NAME = "bilingual_translation_memory.tsv"
    const val AUTO_MODEL = "auto"
    private const val MAX_ENTRIES = 5000
    private const val TAG = "BilingualMemory"

    /** 词条/自定义词汇可选的原文语言与译文语言。 */
    data class MemoryLanguage(val code: String, val label: String)

    val LANGUAGE_OPTIONS = listOf(
        MemoryLanguage("zh", "中文"),
        MemoryLanguage("en", "English"),
        MemoryLanguage("ja", "日本語"),
        MemoryLanguage("ko", "한국어"),
    )

    fun languageLabel(code: String): String = LANGUAGE_OPTIONS.firstOrNull { it.code == code }?.label ?: code

    /** 合法的语言方向：两种受支持语言、且原文语言和译文语言不同，如 zh>en、en>zh、ja>ko。 */
    fun isValidLanguagePair(language: String): Boolean {
        val parts = language.split('>')
        if (parts.size != 2) return false
        return parts[0] != parts[1] && LANGUAGE_OPTIONS.any { it.code == parts[0] } &&
            LANGUAGE_OPTIONS.any { it.code == parts[1] }
    }

    data class MemoryEntry(val original: String, val translation: String, val language: String, val model: String)

    private val lock = Any()
    private val entries = LinkedHashMap<String, MemoryEntry>()
    private val loading = AtomicBoolean(false)
    @Volatile private var loaded = false
    @Volatile var enabled: Boolean = true
        internal set
    @Volatile private var selectedModelPref: String = AUTO_MODEL
    @Volatile private var currentProviderKey: String? = null
    private val revisionState = mutableIntStateOf(0)

    /** Compose 读取：学习、修改、删除、导入、加载完成都会变化，界面据此重新取译文/列表。 */
    val revision: Int get() = revisionState.intValue

    val hasEntries: Boolean get() = synchronized(lock) { entries.isNotEmpty() }

    fun file(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

    private fun languageOf(target: BilingualTranslationTarget) = "zh>${target.code}"

    /**
     * 读取设置并在后台加载文件（首次）。设置页与键盘各自调用一次即可；
     * 当前在线接口的模型标识也在此时解析，供「自动」选择使用。
     */
    fun prepare(context: Context) {
        val app = context.applicationContext
        refreshSettings(app)
        if (loaded || !loading.compareAndSet(false, true)) return
        kotlin.concurrent.thread(name = "bilingual-memory", isDaemon = true) {
            try {
                currentProviderKey = resolveProviderKey(app)
                load(file(app))
                loaded = true
                revisionState.intValue++
            } catch (error: Exception) {
                FileLogger.w(TAG, "自学习词库加载失败：${error.message}")
            } finally {
                loading.set(false)
            }
        }
    }

    /** 把偏好里的开关/所选模型读进内存；变化时递增 revision 让界面重查。 */
    fun refreshSettings(context: Context) {
        val app = context.applicationContext
        val nextEnabled = SettingsPreferences.isBilingualMemoryEnabled(app)
        val nextModel = SettingsPreferences.bilingualMemoryModel(app)
        val changed = nextEnabled != enabled || nextModel != selectedModelPref
        enabled = nextEnabled
        selectedModelPref = nextModel
        if (changed) revisionState.intValue++
    }

    private fun resolveProviderKey(app: Context): String = runCatching {
        providerModelKey(ClipboardTranslator.resolveOnlineProvider(ClipboardTranslator.configStore(app)))
    }.getOrNull() ?: OFFLINE_MODEL_KEY

    /** 当前生效的模型：「自动」= 当前在线接口；接口还没解析出来时暂不命中。 */
    fun effectiveModel(): String? = when {
        selectedModelPref != AUTO_MODEL -> selectedModelPref
        else -> currentProviderKey
    }

    /** 最优先查询：原文 + 语言方向 + 当前所选模型 → 译文。 */
    fun lookup(original: String, target: BilingualTranslationTarget): String? {
        if (!enabled || original.isEmpty()) return null
        val model = effectiveModel() ?: return null
        return synchronized(lock) { entries[entryKey(original, languageOf(target), model)]?.translation }
    }

    /** 在线翻译返回即记录（用户 12-23：不需要等输出）。同一条重复记录直接跳过。 */
    fun learn(context: Context, original: String, translation: String, target: BilingualTranslationTarget, model: String) =
        learnInto(file(context), original, translation, languageOf(target), model)

    internal fun learnInto(targetFile: File, original: String, translation: String, language: String, model: String) {
        val entry = sanitize(original, translation, language, model) ?: return
        synchronized(lock) {
            val key = entryKey(entry.original, entry.language, entry.model)
            if (entries[key] == entry) return
            entries[key] = entry
            while (entries.size > MAX_ENTRIES) {
                val eldest = entries.keys.firstOrNull() ?: break
                entries.remove(eldest)
            }
        }
        runCatching { appendEntry(targetFile, entry) }
            .onFailure { FileLogger.w(TAG, "自学习词库写入失败：${it.message}") }
        revisionState.intValue++
    }

    private fun appendEntry(targetFile: File, entry: MemoryEntry) {
        if (!targetFile.isFile) targetFile.writeText(headerText())
        targetFile.appendText("\n${entry.original}\t${entry.translation}\t${entry.language}\t${entry.model}")
    }

    fun entriesSnapshot(): List<MemoryEntry> = synchronized(lock) { entries.values.toList() }

    fun distinctModels(): List<String> = synchronized(lock) { entries.values.mapTo(HashSet()) { it.model }.toList() }

    fun countForModel(model: String): Int = synchronized(lock) { entries.values.count { it.model == model } }

    /** 修改一条译文（可修改要求）：重写文件并更新内存。 */
    fun updateTranslation(context: Context, entry: MemoryEntry, newTranslation: String): Boolean {
        return updateTranslationInto(file(context), entry, newTranslation)
    }

    /** 删除一条记录。 */
    fun delete(context: Context, entry: MemoryEntry): Boolean {
        return deleteInto(file(context), entry)
    }

    internal fun updateTranslationInto(targetFile: File, entry: MemoryEntry, newTranslation: String): Boolean {
        val cleaned = newTranslation.trim()
        if (cleaned.isEmpty()) return false
        val updated = entry.copy(translation = cleaned)
        synchronized(lock) {
            val key = entryKey(entry.original, entry.language, entry.model)
            if (entries[key] != entry) return false
            entries[key] = updated
        }
        persist(targetFile)
        revisionState.intValue++
        return true
    }

    /**
     * 修改整条词条（用户 12-23）：原文、译文、原文语言、译文语言都可以改；
     * 模型标识不变（仍属于当前模型词库），原文/语言方向变了就换键，旧键移除。
     */
    fun updateEntry(
        context: Context,
        entry: MemoryEntry,
        newOriginal: String,
        newTranslation: String,
        sourceLanguage: String,
        targetLanguage: String,
    ): Boolean = updateEntryInto(file(context), entry, newOriginal, newTranslation, "$sourceLanguage>$targetLanguage")

    internal fun updateEntryInto(
        targetFile: File,
        entry: MemoryEntry,
        newOriginal: String,
        newTranslation: String,
        newLanguage: String,
    ): Boolean {
        val updated = sanitize(newOriginal, newTranslation, newLanguage, entry.model) ?: return false
        synchronized(lock) {
            val oldKey = entryKey(entry.original, entry.language, entry.model)
            if (entries[oldKey] != entry) return false
            val newKey = entryKey(updated.original, updated.language, updated.model)
            if (newKey != oldKey) entries.remove(oldKey)
            entries[newKey] = updated
        }
        persist(targetFile)
        revisionState.intValue++
        return true
    }

    /** 手动添加自定义词汇（可一次多行）：都记在当前模型词库下，返回实际写入条数。 */
    fun addCustomEntries(context: Context, model: String, drafts: List<MemoryEntry>): Int =
        addCustomEntriesInto(file(context), model, drafts)

    internal fun addCustomEntriesInto(targetFile: File, model: String, drafts: List<MemoryEntry>): Int {
        val accepted = LinkedHashMap<String, MemoryEntry>()
        for (draft in drafts) {
            val entry = sanitize(draft.original, draft.translation, draft.language, model) ?: continue
            accepted[entryKey(entry.original, entry.language, entry.model)] = entry
        }
        if (accepted.isEmpty()) return 0
        synchronized(lock) {
            entries.putAll(accepted)
            while (entries.size > MAX_ENTRIES) {
                val eldest = entries.keys.firstOrNull() ?: break
                entries.remove(eldest)
            }
        }
        persist(targetFile)
        revisionState.intValue++
        return accepted.size
    }

    internal fun deleteInto(targetFile: File, entry: MemoryEntry): Boolean {
        synchronized(lock) {
            val key = entryKey(entry.original, entry.language, entry.model)
            if (entries.remove(key) == null) return false
        }
        persist(targetFile)
        revisionState.intValue++
        return true
    }

    /** 导出为 TSV 文本（含说明头）。 */
    fun exportText(): String = synchronized(lock) {
        buildString {
            append(headerText())
            entries.values.forEach { append("\n${it.original}\t${it.translation}\t${it.language}\t${it.model}") }
        }
    }

    /** 导入 TSV 文本并合并：返回新增/更新的条数，非法行跳过。 */
    fun importText(context: Context, text: String): Int = importTextInto(file(context), text)

    internal fun importTextInto(targetFile: File, text: String): Int {
        var merged = 0
        val incoming = parseMemoryText(text)
        synchronized(lock) {
            for (entry in incoming) {
                val key = entryKey(entry.original, entry.language, entry.model)
                if (entries[key] == entry) continue
                entries[key] = entry
                merged++
            }
        }
        if (merged > 0) {
            persist(targetFile)
            revisionState.intValue++
        }
        return merged
    }

    private fun persist(targetFile: File) {
        val body = synchronized(lock) {
            buildString {
                append(headerText())
                entries.values.forEach { append("\n${it.original}\t${it.translation}\t${it.language}\t${it.model}") }
            }
        }
        runCatching { targetFile.writeText(body) }
            .onFailure { FileLogger.w(TAG, "自学习词库保存失败：${it.message}") }
    }

    private fun headerText(): String =
        "# CyIME 在线翻译自学习词库 v1\n# 格式：原文<TAB>译文<TAB>语言对(原文语言>译文语言，如 zh>en / en>zh)<TAB>模型\n"

    private fun entryKey(original: String, language: String, model: String) = "$language\u0000$model\u0000$original"

    private fun sanitize(original: String, translation: String, language: String, model: String): MemoryEntry? {
        val o = original.trim().replace('\t', ' ')
        val t = translation.trim().replace('\t', ' ').replace('\n', ' ')
        val m = model.trim().replace('\t', ' ')
        if (o.isEmpty() || t.isEmpty() || m.isEmpty()) return null
        if (!isValidLanguagePair(language)) return null
        return MemoryEntry(o, t, language, m)
    }

    internal fun parseMemoryText(text: String): List<MemoryEntry> {
        val result = ArrayList<MemoryEntry>()
        for (line in text.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
            val parts = trimmed.split('\t', limit = 4)
            if (parts.size < 4) continue
            val entry = sanitize(parts[0], parts[1], parts[2], parts[3]) ?: continue
            result += entry
        }
        return result
    }

    private fun load(source: File) {
        if (!source.isFile) return
        val parsed = parseMemoryText(source.readText())
        synchronized(lock) {
            entries.clear()
            parsed.forEach { entries[entryKey(it.original, it.language, it.model)] = it }
        }
    }

    // ================= 测试专用 =================

    internal fun loadForTest(source: File) {
        load(source)
        loaded = true
        revisionState.intValue++
    }

    internal fun setProviderKeyForTest(key: String?) {
        currentProviderKey = key
        revisionState.intValue++
    }

    internal fun setSelectedModelForTest(model: String) {
        selectedModelPref = model
        revisionState.intValue++
    }

    internal fun resetForTest() {
        synchronized(lock) { entries.clear() }
        loaded = false
        currentProviderKey = null
        selectedModelPref = AUTO_MODEL
        enabled = true
        revisionState.intValue++
    }
}

/** 管理界面里的语言对名称，如「中文→English」「日本語→한국어」。 */
internal fun languagePairDisplayName(language: String): String {
    val parts = language.split('>')
    if (parts.size != 2) return language
    return "${BilingualMemoryDictionary.languageLabel(parts[0])}→${BilingualMemoryDictionary.languageLabel(parts[1])}"
}

/**
 * 管理界面的「模型词库 → 具体词」两级列表：先按模型过滤，再看搜索词
 * （原文或译文包含即命中，忽略大小写；空搜索词列出该模型全部词条）。
 */
internal fun filterMemoryEntries(
    entries: List<BilingualMemoryDictionary.MemoryEntry>,
    model: String,
    query: String,
): List<BilingualMemoryDictionary.MemoryEntry> {
    val q = query.trim()
    return entries.filter { entry ->
        entry.model == model &&
            (q.isEmpty() || entry.original.contains(q, ignoreCase = true) ||
                entry.translation.contains(q, ignoreCase = true))
    }
}
