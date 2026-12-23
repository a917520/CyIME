package com.kingzcheung.xime.translate

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import com.kingzcheung.xime.gloss.CandidateGlossary
import com.kingzcheung.xime.settings.BilingualTranslationSource
import com.kingzcheung.xime.settings.BilingualTranslationTarget
import com.kingzcheung.xime.settings.CandidateTranslationOrigin
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 双栏候选的插件译文：复用翻译插件/剪贴板翻译的配置与 AUTO 路由（在线接口优先，
 * 未配置 API 时直接走宿主离线模型），结果按「目标语言 + 候选原文」缓存给 Compose 查。
 *
 * 在线接口返回的译文会立即记入 [BilingualMemoryDictionary]（用户 12-23 定义：用了在线翻译
 * 就记录，不需要等上划输出）；之后的查询最优先走记忆词库，没有防抖延迟。
 */
internal object CandidateModelTranslation {
    // 展开候选列表可能很长：缓存放大一些，避免滚动/翻页时把已显示的译文挤出 LRU 后「突然消失」。
    private const val MAX_ENTRIES = 1024
    private val cache = object : LinkedHashMap<String, String>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > MAX_ENTRIES
    }
    private val revisionState = mutableIntStateOf(0)

    /** Compose 读取：每存进一条新译文就变化，候选栏按它重新取译文。 */
    val revision: Int get() = revisionState.intValue

    private fun key(text: String, target: BilingualTranslationTarget) = "${target.code}\u0000$text"

    fun peek(text: String, target: BilingualTranslationTarget): String? =
        synchronized(cache) { cache[key(text, target)] }

    fun put(text: String, target: BilingualTranslationTarget, raw: String) {
        val cleaned = cleanCandidateModelTranslation(raw) ?: return
        synchronized(cache) { cache[key(text, target)] = cleaned }
        revisionState.intValue++
    }

    /** 仅测试或用户清空译文缓存时使用。 */
    fun clear() {
        synchronized(cache) { cache.clear() }
        revisionState.intValue++
    }
}

/**
 * 模型翻译启动延迟的默认值（毫秒，用户 12-23 最初定的 0.3 秒；之后改为 0–1000 可调，
 * 实际值读 [com.kingzcheung.xime.settings.SettingsPreferences.bilingualTranslationDelayMs]）。
 * 打字中候选每变一次就重置计时；记忆词库与离线词典查询不受这个延迟限制。
 */
internal const val LIVE_TRANSLATION_DEBOUNCE_MS = 300L

/**
 * 展开候选一次最多补译的词条数（用户 12-23）：默认前 20 个词，设置「展开候选翻译词数」可改。
 * 记忆词库/词典命中的不算在内；超出这个数的词条不发起模型翻译。
 */
internal const val DEFAULT_EXPANDED_TRANSLATION_LIMIT = 20

/** 前 [limit] 个词条的下标范围（不够就到末尾）；没有词条或限额为 0 时为 null。 */
internal fun expandedTranslationWordRange(total: Int, limit: Int): IntRange? {
    if (total <= 0 || limit <= 0) return null
    return 0..minOf(limit, total) - 1
}

/**
 * 模型偶尔返回换行或首尾空白；候选气泡只放一行干净的译文。
 * 候选是词或短语，翻译模型常自动补句末句号，这个点不能跟着气泡/上划输出；
 * 保留问号、感叹号、省略号和常见英文缩写（U.S. 等）里的点。
 */
internal fun cleanCandidateModelTranslation(raw: String): String? {
    val text = raw.replace(Regex("\\s+"), " ").trim()
    if (text.isEmpty()) return null
    if (!text.endsWith(".") && !text.endsWith("。")) return text
    val base = text.dropLast(1).trimEnd()
    if (base.isEmpty() || base.endsWith(".") || base.endsWith("。")) return text
    // 最后一个词内部还有点的多为缩写（U.S. / e.g.），不当作模型补的句末标点。
    if (base.substringAfterLast(' ').contains('.')) return text
    return base.ifEmpty { text }
}

internal val BilingualTranslationTarget.translateLanguage: TranslateLanguage
    get() = when (this) {
        BilingualTranslationTarget.ENGLISH -> TranslateLanguage.EN
        BilingualTranslationTarget.JAPANESE -> TranslateLanguage.JA
        BilingualTranslationTarget.KOREAN -> TranslateLanguage.KO
    }

/** 离线翻译模型在记忆词库里的固定标签（在线接口未配置/回退离线时的引擎标识）。 */
internal const val OFFLINE_MODEL_KEY = "offline"

/**
 * 一个在线翻译「模型」的标识（用户 12-23：区分不同在线模型）：
 * OpenAI 兼容接口按「地址 + 模型名」区分，讯飞星火、讯飞机器翻译各自一种；
 * 没有可用在线接口时归为 [OFFLINE_MODEL_KEY]（离线模型的结果不记入记忆词库）。
 */
internal fun providerModelKey(provider: OnlineTranslateProvider): String = when (provider) {
    is OnlineTranslateProvider.OpenAi -> "openai|${provider.baseUrl}|${provider.model}"
    is OnlineTranslateProvider.Spark -> "spark"
    is OnlineTranslateProvider.XunfeiIts -> "its"
    else -> OFFLINE_MODEL_KEY
}

/** 记忆词库管理界面里显示的模型名。 */
internal fun modelDisplayName(key: String): String = when {
    key == OFFLINE_MODEL_KEY -> "离线翻译模型"
    key == "spark" -> "讯飞星火"
    key == "its" -> "讯飞机器翻译"
    key.startsWith("openai|") -> {
        val parts = key.split('|')
        "OpenAI · ${parts.getOrElse(2) { "" }}"
    }
    else -> key
}

/**
 * 模型词库管理界面显示的接口链接等详细（用户 12-23）：
 * OpenAI 兼容接口显示配置里的请求地址；星火/讯飞翻译显示各自的固定服务地址；离线模型/未知标识没有链接。
 */
internal fun modelLink(key: String): String? = when {
    key.startsWith("openai|") -> key.split('|').getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    key == "spark" -> ClipboardTranslator.SPARK_URL
    key == "its" -> ClipboardTranslator.ITS_URL
    else -> null
}

/** 已配在线翻译接口时 AUTO 可在线优先并在网络失败时自动回退离线；没配好接口就直接走离线。 */
internal fun candidatePluginEngineChoice(context: Context): TranslateEngineChoice {
    val provider = ClipboardTranslator.resolveOnlineProvider(ClipboardTranslator.configStore(context))
    return if (ClipboardTranslator.isOnlineConfigured(provider)) TranslateEngineChoice.AUTO
        else TranslateEngineChoice.OFFLINE
}

internal fun candidatePluginOnlineConfigured(context: Context): Boolean =
    ClipboardTranslator.isOnlineConfigured(
        ClipboardTranslator.resolveOnlineProvider(ClipboardTranslator.configStore(context)))

/** 翻译一条候选；失败返回 Result.failure，调用方不缓存失败结果，下次候选刷新可以重试。 */
internal suspend fun translateCandidateWithPlugin(
    context: Context,
    text: String,
    target: BilingualTranslationTarget,
): Result<String> {
    val app = context.applicationContext
    val provider = ClipboardTranslator.resolveOnlineProvider(ClipboardTranslator.configStore(app))
    val result = ClipboardTranslator.translate(
        context = app,
        text = text,
        source = TranslateLanguage.ZH,
        target = target.translateLanguage,
        choice = if (ClipboardTranslator.isOnlineConfigured(provider)) TranslateEngineChoice.AUTO
            else TranslateEngineChoice.OFFLINE,
    )
    return when (result) {
        is ClipboardTranslateResult.Success -> {
            // 在线接口返回译文就记入自学习词库（不需要等上划输出）；离线模型结果不记。
            if (result.engine == TranslateEngineUsed.ONLINE) {
                BilingualMemoryDictionary.learn(app, text, result.text, target, providerModelKey(provider))
            }
            Result.success(result.text)
        }
        is ClipboardTranslateResult.Error -> Result.failure(IllegalStateException(result.message))
        is ClipboardTranslateResult.NeedOfflineModel -> Result.failure(IllegalStateException(result.message))
        is ClipboardTranslateResult.DownloadingOfflineModel -> Result.failure(IllegalStateException("离线翻译模型正在下载"))
    }
}

/**
 * 候选栏和展开页可能同时要补译：离线翻译引擎同一时间只认最新一条请求，
 * 这里用同一把锁把逐条推理串起来，避免两边并发把对方的请求顶掉。
 */
private val inferenceMutex = Mutex()

internal suspend fun translateCandidateWithPluginSerialized(
    context: Context,
    text: String,
    target: BilingualTranslationTarget,
): Result<String> = inferenceMutex.withLock { translateCandidateWithPlugin(context, text, target) }

/**
 * 一条候选当前应显示的译文及来源（用户 12-23 定义的优先级）：
 * 在线翻译自学习词库最优先 → 离线词典 → 插件（在线/离线模型）缓存。
 */
internal fun resolveBilingualTranslation(
    text: String,
    source: BilingualTranslationSource,
    target: BilingualTranslationTarget,
): Pair<CandidateTranslationOrigin, String>? {
    BilingualMemoryDictionary.lookup(text, target)?.let { return CandidateTranslationOrigin.MEMORY to it }
    if (source.usesDictionary && target == BilingualTranslationTarget.ENGLISH) {
        val dictionary = CandidateGlossary.englishFor(text)
        if (!dictionary.isNullOrBlank()) return CandidateTranslationOrigin.DICTIONARY to dictionary
    }
    if (source.usesPlugin) {
        val model = CandidateModelTranslation.peek(text, target)
        if (!model.isNullOrBlank()) return CandidateTranslationOrigin.PLUGIN to model
    }
    return null
}

/** 与候选平行的译文；空串表示这一格还没有译文。 */
internal fun resolveBilingualTranslations(
    texts: List<String>,
    source: BilingualTranslationSource,
    target: BilingualTranslationTarget,
): List<String> {
    if (texts.isEmpty()) return emptyList()
    return texts.map { resolveBilingualTranslation(it, source, target)?.second.orEmpty() }
}
