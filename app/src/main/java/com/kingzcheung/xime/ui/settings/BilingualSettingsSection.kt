package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.twotone.School
import androidx.compose.material.icons.twotone.Spellcheck
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.kingzcheung.xime.gloss.CandidateGlossary
import com.kingzcheung.xime.model.ModelDownloadState
import com.kingzcheung.xime.model.ModelManager
import com.kingzcheung.xime.plugin.core.lua.OfflineTranslateHostApi
import com.kingzcheung.xime.plugin.core.lua.OfflineTranslateStatus
import com.kingzcheung.xime.settings.BilingualTranslationSource
import com.kingzcheung.xime.settings.BilingualTranslationTarget
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.translate.OfflineTranslation
import com.kingzcheung.xime.translate.BilingualMemoryDictionary
import com.kingzcheung.xime.translate.candidatePluginOnlineConfigured
import com.kingzcheung.xime.translate.filterMemoryEntries
import com.kingzcheung.xime.translate.languagePairDisplayName
import com.kingzcheung.xime.translate.modelDisplayName
import com.kingzcheung.xime.translate.modelLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 「候选词 → 双栏输入」整段设置：开关、三种译文方案、原文→译文类型选择，
 * 以及当前方案需要的词典/离线翻译模型下载提示。
 */
@Composable
internal fun BilingualInputSettingsContent() {
    val context = LocalContext.current
    var bilingual by remember { mutableStateOf(SettingsPreferences.isBilingualInputEnabled(context)) }
    var source by remember { mutableStateOf(SettingsPreferences.bilingualTranslationSource(context)) }
    var target by remember { mutableStateOf(SettingsPreferences.bilingualTranslationTarget(context)) }
    var dictionaryDownloadRequest by remember { mutableIntStateOf(0) }
    var pluginDownloadRequest by remember { mutableIntStateOf(0) }
    fun refreshGlossary() = CandidateGlossary.prepare(context)
    fun startDownloads() {
        if (source.usesDictionary && target == BilingualTranslationTarget.ENGLISH &&
            !CandidateGlossary.isInstalled(context)) dictionaryDownloadRequest++
        if (source.usesPlugin) pluginDownloadRequest++
    }
    // 进入设置页就到文件里读回自学习词库，管理/统计不等键盘先打开。
    LaunchedEffect(bilingual) {
        if (bilingual) BilingualMemoryDictionary.prepare(context)
    }

    Column(Modifier.testTag("bilingual-input-setting")) {
        SettingsToggleItem(
            Icons.TwoTone.Spellcheck, "双语双栏输入",
            "中文候选上方显示译文；点按上屏中文，在候选上向上滑动上屏译文。",
            bilingual, {
                bilingual = it
                SettingsPreferences.setBilingualInputEnabled(context, it)
                refreshGlossary()
                if (it) startDownloads()
            }, searchKey = "双语双栏输入",
        )
        if (!bilingual) return@Column

        Text(
            "翻译方案",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
        )
        BilingualTranslationSource.entries.forEach { option ->
            val selected = source == option
            Row(
                Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 3.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .selectable(selected = selected, role = Role.RadioButton, onClick = {
                        if (source != option) {
                            source = option
                            SettingsPreferences.setBilingualTranslationSource(context, option)
                            // 离线词典只翻英文：切回纯词典时把日/韩目标收回英文，避免选了一个永远没译文的方向。
                            if (option == BilingualTranslationSource.DICTIONARY &&
                                target != BilingualTranslationTarget.ENGLISH) {
                                target = BilingualTranslationTarget.ENGLISH
                                SettingsPreferences.setBilingualTranslationTarget(context, target)
                            }
                            refreshGlossary()
                            startDownloads()
                        }
                    })
                    .testTag("bilingual-source:${option.name}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected, onClick = null)
                Column(Modifier.weight(1f).padding(start = 4.dp, top = 6.dp, bottom = 6.dp, end = 8.dp)) {
                    Text(option.title(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(option.description(), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        Text(
            "翻译类型",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
        )
        BilingualTranslationTypeSelector(target) { next ->
            if (target != next) {
                target = next
                SettingsPreferences.setBilingualTranslationTarget(context, next)
                // 离线词典只有中译英；选择日/韩时自动切到能做的插件翻译方案。
                if (next != BilingualTranslationTarget.ENGLISH && source == BilingualTranslationSource.DICTIONARY) {
                    source = BilingualTranslationSource.PLUGIN
                    SettingsPreferences.setBilingualTranslationSource(context, source)
                }
                refreshGlossary()
                startDownloads()
            }
        }
        Text(
            when (source) {
                BilingualTranslationSource.DICTIONARY -> "原文：中文。译文：由本地离线词典查表；只支持中译英，速度最快。"
                BilingualTranslationSource.PLUGIN -> "原文：中文。译文：走翻译插件配置；已配置 API 时优先在线，没配置时自动使用离线翻译模型。"
                BilingualTranslationSource.DICTIONARY_AND_PLUGIN -> "原文：中文。译文：离线词典先查；查不到的空位再由插件翻译补齐。"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )
        if (source.usesDictionary && target == BilingualTranslationTarget.ENGLISH) {
            GlossDictionaryStatus(dictionaryDownloadRequest)
        }
        if (source.usesPlugin) {
            BilingualPluginTranslationStatus(target, pluginDownloadRequest)
        }

        BilingualExpandedLimitSetting()
        BilingualTranslationDelaySetting()
        BilingualMemorySetting()
    }
}

/** 展开候选一次最多对前多少个词调用模型翻译（用户 12-23：默认 20，可设置修改）。 */
@Composable
private fun BilingualExpandedLimitSetting() {
    val context = LocalContext.current
    var limit by remember { mutableStateOf(SettingsPreferences.bilingualExpandedTranslationLimit(context)) }
    Column(Modifier.fillMaxWidth().testTag("bilingual-expanded-limit")) {
        Text(
            "展开候选翻译词数",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
        )
        Text(
            "「更多候选」和左右滑出的长候选栏，打字停顿设置的延迟后每次最多对前这么多个词调用模型翻译；" +
                "记忆词库与离线词典命中的不受此限制。当前：$limit 个词。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Slider(
            value = limit.toFloat(),
            onValueChange = { limit = (it / 5).toInt() * 5 },
            onValueChangeFinished = { SettingsPreferences.setBilingualExpandedTranslationLimit(context, limit) },
            valueRange = SettingsPreferences.MIN_BILINGUAL_EXPANDED_LIMIT.toFloat()..
                SettingsPreferences.MAX_BILINGUAL_EXPANDED_LIMIT.toFloat(),
            steps = ((SettingsPreferences.MAX_BILINGUAL_EXPANDED_LIMIT - SettingsPreferences.MIN_BILINGUAL_EXPANDED_LIMIT) / 5 - 1),
            modifier = Modifier.padding(horizontal = 16.dp).testTag("bilingual-expanded-limit-slider"),
        )
    }
}

/** 模型翻译启动延迟：0–1000 毫秒可调（用户 12-23：原写死的 0.3 秒改成可修改）。 */
@Composable
private fun BilingualTranslationDelaySetting() {
    val context = LocalContext.current
    var delayMs by remember { mutableStateOf(SettingsPreferences.bilingualTranslationDelayMs(context)) }
    Column(Modifier.fillMaxWidth().testTag("bilingual-translation-delay")) {
        Text(
            "翻译启动延迟",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
        )
        Text(
            "打字停止后等待多久才开始调用在线/离线模型翻译（0–1000 毫秒，步进 50）。当前：${delayMs} 毫秒" +
                if (delayMs == 0) "（不等待，松开立即翻译）" else "",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Slider(
            value = delayMs.toFloat(),
            onValueChange = { delayMs = ((it / 50).toInt() * 50).coerceIn(
                SettingsPreferences.MIN_BILINGUAL_TRANSLATION_DELAY_MS,
                SettingsPreferences.MAX_BILINGUAL_TRANSLATION_DELAY_MS) },
            onValueChangeFinished = { SettingsPreferences.setBilingualTranslationDelayMs(context, delayMs) },
            valueRange = SettingsPreferences.MIN_BILINGUAL_TRANSLATION_DELAY_MS.toFloat()..
                SettingsPreferences.MAX_BILINGUAL_TRANSLATION_DELAY_MS.toFloat(),
            steps = ((SettingsPreferences.MAX_BILINGUAL_TRANSLATION_DELAY_MS -
                SettingsPreferences.MIN_BILINGUAL_TRANSLATION_DELAY_MS) / 50 - 1),
            modifier = Modifier.padding(horizontal = 16.dp).testTag("bilingual-translation-delay-slider"),
        )
    }
}

private fun BilingualTranslationSource.title(): String = when (this) {
    BilingualTranslationSource.DICTIONARY -> "离线词典"
    BilingualTranslationSource.PLUGIN -> "插件翻译"
    BilingualTranslationSource.DICTIONARY_AND_PLUGIN -> "词典 + 插件翻译"
}

private fun BilingualTranslationSource.description(): String = when (this) {
    BilingualTranslationSource.DICTIONARY -> "只查本地候选词典，速度快；目前只支持中文 → English。"
    BilingualTranslationSource.PLUGIN -> "复用翻译插件配置：配了 API 走在线，没配 API 自动使用离线翻译模型。"
    BilingualTranslationSource.DICTIONARY_AND_PLUGIN -> "词典命中的格子先用本地译文；没命中的由插件翻译补上。"
}

/** 左边框原文、中间箭头、右边框译文：右边可点选目标语言。 */
@Composable
private fun BilingualTranslationTypeSelector(
    target: BilingualTranslationTarget,
    onSelect: (BilingualTranslationTarget) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val border = MaterialTheme.colorScheme.outlineVariant
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.weight(1f).height(64.dp).border(1.dp, border, shape).padding(horizontal = 12.dp)
                .testTag("bilingual-translation-source"),
            contentAlignment = Alignment.CenterStart,
        ) {
            Column {
                Text("原文", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("中文", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            }
        }
        Text(
            "→",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        Box(
            Modifier.weight(1f).height(64.dp).border(1.dp, border, shape).clip(shape)
                .clickable { open = true }.padding(horizontal = 12.dp)
                .testTag("bilingual-translation-target"),
            contentAlignment = Alignment.CenterStart,
        ) {
            Column {
                Text("译文", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(target.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.width(4.dp))
                    Text("▾", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            DropdownMenu(
                expanded = open,
                onDismissRequest = { open = false },
                modifier = Modifier.testTag("bilingual-translation-target-menu"),
            ) {
                BilingualTranslationTarget.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            open = false
                            onSelect(option)
                        },
                        modifier = Modifier.testTag("bilingual-translation-target:${option.name}"),
                    )
                }
            }
        }
    }
}

/**
 * 插件翻译的说明与离线备用模型状态：
 * - 配置了在线 API 时说明在线优先、网络失败才回退；
 * - 没配 API 时自动用离线模型，缺模型时提供直接下载（和词典状态一样不用跳去扩展商店）。
 */
@Composable
private fun BilingualPluginTranslationStatus(target: BilingualTranslationTarget, startRequest: Int) {
    val context = LocalContext.current
    val downloads by ModelManager.downloadStates.collectAsState()
    var online by remember { mutableStateOf<Boolean?>(null) }
    var status by remember { mutableStateOf<OfflineTranslateStatus?>(null) }
    var request by remember { mutableIntStateOf(startRequest) }
    LaunchedEffect(startRequest) { if (startRequest > request) request = startRequest }
    LaunchedEffect(downloads, target) {
        val checked = withContext(Dispatchers.IO) {
            candidatePluginOnlineConfigured(context) to OfflineTranslation.status(context, "zh", target.code)
        }
        online = checked.first
        status = checked.second
    }
    val st = status
    LaunchedEffect(request, online, target, st?.state) {
        if (request > 0 && online == false && st?.state == OfflineTranslateHostApi.STATE_MISSING) {
            withContext(Dispatchers.IO) { OfflineTranslation.download(context, "zh", target.code) }
        }
    }
    val message = when {
        online == null -> "正在检查翻译插件与离线翻译模型…"
        online == true && st == null -> "已配置在线翻译接口，将优先在线翻译。"
        online == true && st?.state == OfflineTranslateHostApi.STATE_MISSING ->
            "已配置在线接口：优先在线翻译；离线备用模型还没下载（约 ${st.sizeMb} MB）。"
        online == true && st?.state == OfflineTranslateHostApi.STATE_DOWNLOADING ->
            "已配置在线接口：优先在线翻译；离线备用模型正在下载 ${st.progress}%…"
        online == true -> "已配置在线接口：优先在线翻译；网络不通且离线模型已下载时自动回退离线。"
        st == null -> "没配置在线 API，将自动使用离线翻译模型。"
        st.state == OfflineTranslateHostApi.STATE_READY ->
            "没配置在线 API，将自动使用已下载的离线翻译模型（${target.label}）。"
        st.state == OfflineTranslateHostApi.STATE_MISSING ->
            "没配置在线 API；需要下载离线翻译模型（约 ${st.sizeMb} MB）后才能显示插件译文。"
        st.state == OfflineTranslateHostApi.STATE_DOWNLOADING ->
            "没配置在线 API，正在下载离线翻译模型 ${st.progress}%…"
        st.state == OfflineTranslateHostApi.STATE_UNSUPPORTED ->
            "没配置在线 API；当前设备或 ${target.label} 不支持离线翻译，请到翻译插件设置里配置 API。" +
                if (st.reason.isNotBlank()) "（${st.reason}）" else ""
        else -> "正在检查翻译插件与离线翻译模型…"
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
        .testTag("bilingual-plugin-status")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = if (st?.state == OfflineTranslateHostApi.STATE_UNSUPPORTED && online == false)
                    MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (st?.state == OfflineTranslateHostApi.STATE_MISSING) {
                TextButton(
                    onClick = { request++ },
                    modifier = Modifier.testTag("bilingual-plugin-model-download"),
                ) { Text("下载") }
            }
        }
        val live = OfflineTranslation.route("zh", target.code)?.mapNotNull { direction ->
            (downloads[direction.modelId] as? ModelDownloadState.Downloading)
        }?.firstOrNull()
        if (live != null) {
            LinearProgressIndicator(
                progress = { live.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * 在线翻译自学习词库（用户 12-23 定义）：
 * - 开关（默认开）：在线接口返回译文即记录，查询最优先且无 0.3 秒延迟；
 * - 模型选择（区分不同在线模型 + 自动跟随当前接口）；每条记录还区分语言方向（中→英/日/韩）；
 * - 管理：查看/修改/删除；导入导出 TSV。
 */
@Composable
private fun BilingualMemorySetting() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(SettingsPreferences.isBilingualMemoryEnabled(context)) }
    var memoryModel by remember { mutableStateOf(SettingsPreferences.bilingualMemoryModel(context)) }
    var showManage by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<BilingualMemoryDictionary.MemoryEntry?>(null) }
    // 修改词条：原文输入框 / 原文语言 / 译文语言 / 译文输入框（用户 12-23）。
    var editOriginal by remember { mutableStateOf("") }
    var editTranslation by remember { mutableStateOf("") }
    var editSourceLanguage by remember { mutableStateOf("zh") }
    var editTargetLanguage by remember { mutableStateOf("en") }
    // 手动添加自定义词汇：弹窗里可以加多行（图形按钮添加/删除一行），一次保存。
    var addingModel by remember { mutableStateOf<String?>(null) }
    var addRows by remember { mutableStateOf<List<MemoryWordDraft>>(emptyList()) }
    var notice by remember { mutableStateOf<String?>(null) }
    val memoryRevision = BilingualMemoryDictionary.revision
    val entries = remember(memoryRevision) { BilingualMemoryDictionary.entriesSnapshot() }
    val models = remember(memoryRevision) { BilingualMemoryDictionary.distinctModels() }
    var modelMenuOpen by remember { mutableStateOf(false) }
    // 模型词库别名：只改显示；改完原名细节（模型/链接）仍显示在名称下方。
    var aliasRevision by remember { mutableIntStateOf(0) }
    val aliases = remember(aliasRevision) { SettingsPreferences.bilingualMemoryAliases(context) }
    fun labelOf(model: String): String = aliases[model]?.takeIf { it.isNotBlank() } ?: modelDisplayName(model)
    var renamingModel by remember { mutableStateOf<String?>(null) }
    var renameValue by remember { mutableStateOf("") }
    // 管理弹窗：先列出模型词库（点击某个模型）→ 再显示该模型的具体词（可搜索）。
    var browsingModel by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    fun applyMemorySettings(nextEnabled: Boolean = enabled, nextModel: String = memoryModel) {
        SettingsPreferences.setBilingualMemoryEnabled(context, nextEnabled)
        SettingsPreferences.setBilingualMemoryModel(context, nextModel)
        BilingualMemoryDictionary.refreshSettings(context)
    }

    fun startEditing(entry: BilingualMemoryDictionary.MemoryEntry) {
        val parts = entry.language.split('>')
        editing = entry
        editOriginal = entry.original
        editTranslation = entry.translation
        editSourceLanguage = parts.getOrElse(0) { "zh" }
        editTargetLanguage = parts.getOrElse(1) { "en" }
    }

    fun startAdding(model: String) {
        addingModel = model
        addRows = listOf(
            MemoryWordDraft(
                sourceLanguage = "zh",
                targetLanguage = SettingsPreferences.bilingualTranslationTarget(context).code,
            ),
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/tab-separated-values")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(BilingualMemoryDictionary.exportText().toByteArray())
                }
            }.onSuccess { notice = "已导出自学习词库" }
                .onFailure { notice = "导出失败：${it.message}" }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("读不到文件")
                val merged = BilingualMemoryDictionary.importText(context, text)
                notice = if (merged > 0) "导入并更新 $merged 条记录" else "没有可导入的新记录"
            }.onFailure { notice = "导入失败：${it.message}" }
        }
    }

    Column(Modifier.fillMaxWidth().testTag("bilingual-memory-setting")) {
        SettingsToggleItem(
            Icons.TwoTone.School, "在线翻译自学习词库",
            "使用在线翻译接口返回译文时立即记入本机词库（不需要等输出），之后查询最优先使用、没有 0.3 秒延迟；" +
                "每条按语言方向（中→英/日/韩）和在线模型区分。离线模型与离线词典的译文不记入。",
            enabled, {
                enabled = it
                applyMemorySettings(nextEnabled = it)
            }, searchKey = "自学习词库",
        )
        if (!enabled) return@Column

        Text(
            "使用哪个模型的记忆",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 2.dp),
        )
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(10.dp)).clickable { modelMenuOpen = true }
            .testTag("bilingual-memory-model")) {
            Text(
                if (memoryModel == BilingualMemoryDictionary.AUTO_MODEL) "自动（跟随当前翻译接口）"
                else labelOf(memoryModel),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
            DropdownMenu(
                expanded = modelMenuOpen,
                onDismissRequest = { modelMenuOpen = false },
                modifier = Modifier.testTag("bilingual-memory-model-menu"),
            ) {
                DropdownMenuItem(
                    text = { Text("自动（跟随当前翻译接口）") },
                    onClick = {
                        modelMenuOpen = false
                        memoryModel = BilingualMemoryDictionary.AUTO_MODEL
                        applyMemorySettings(nextModel = memoryModel)
                    },
                )
                models.forEach { model ->
                    DropdownMenuItem(
                        text = {
                            Text("${labelOf(model)}（${BilingualMemoryDictionary.countForModel(model)} 条）")
                        },
                        onClick = {
                            modelMenuOpen = false
                            memoryModel = model
                            applyMemorySettings(nextModel = memoryModel)
                        },
                        modifier = Modifier.testTag("bilingual-memory-model:$model"),
                    )
                }
            }
        }
        Text(
            "已记忆 ${entries.size} 条（区分中→英 / 中→日 / 中→韩和在线模型）。长按或上划输出译文后，" +
                "选中的中文原词也照常进用户词库调频（和中文输入习惯一致）。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Row(Modifier.padding(horizontal = 12.dp)) {
            TextButton(onClick = {
                browsingModel = null
                searchQuery = ""
                showManage = true
            }, modifier = Modifier.testTag("bilingual-memory-manage")) {
                Text("管理")
            }
            TextButton(
                onClick = { exportLauncher.launch("cyime-bilingual-memory.tsv") },
                modifier = Modifier.testTag("bilingual-memory-export"),
            ) { Text("导出") }
            TextButton(
                onClick = { importLauncher.launch(arrayOf("text/*")) },
                modifier = Modifier.testTag("bilingual-memory-import"),
            ) { Text("导入") }
        }
        notice?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )
        }
    }

    if (showManage) {
        AlertDialog(
            onDismissRequest = { showManage = false },
            title = { Text("在线翻译自学习词库") },
            text = {
                val activeModel = browsingModel
                if (entries.isEmpty()) {
                    Text("还没有记录。使用在线翻译接口返回译文时自动记入；离线模型和词典的译文不记。")
                } else if (activeModel == null) {
                    Column {
                        Text(
                            "先选择模型词库，点击后进入该模型的具体词。名称下方显示实际模型与链接；" +
                                "右下角「改名」只改显示名称，不改模型标识和学习路径。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        LazyColumn(Modifier.fillMaxWidth().height(420.dp)
                            .testTag("bilingual-memory-models")) {
                            items(models, key = { it }) { model ->
                                val label = labelOf(model)
                                val link = modelLink(model)
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable {
                                            browsingModel = model
                                            searchQuery = ""
                                        }
                                        .padding(vertical = 8.dp)
                                        .testTag("bilingual-memory-model-row:$model"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.weight(1f)) {
                                        Column(Modifier.fillMaxWidth().padding(end = 44.dp)) {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            Text(
                                                "模型：${modelDisplayName(model)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            if (link != null) {
                                                Text(
                                                    "链接：$link",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                )
                                            }
                                            Text(
                                                "${BilingualMemoryDictionary.countForModel(model)} 条 · 点击查看具体词",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        // 名称右下角的小「下标」：只改显示名（别名），不碰模型标识和词条归属。
                                        Text(
                                            "改名",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.align(Alignment.BottomEnd)
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    renamingModel = model
                                                    renameValue = SettingsPreferences.bilingualMemoryAlias(context, model)
                                                        ?: modelDisplayName(model)
                                                }
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                                .testTag("bilingual-memory-rename:$model"),
                                        )
                                    }
                                    Text(
                                        "›",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    browsingModel = null
                                    searchQuery = ""
                                },
                                modifier = Modifier.testTag("bilingual-memory-back"),
                            ) { Text("‹ 模型列表") }
                            Text(
                                labelOf(activeModel),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                        }
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            placeholder = { Text("搜索原文或译文") },
                            modifier = Modifier.fillMaxWidth().testTag("bilingual-memory-search"),
                        )
                        TextButton(
                            onClick = { startAdding(activeModel) },
                            modifier = Modifier.testTag("bilingual-memory-add"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("添加自定义词汇")
                        }
                        Spacer(Modifier.height(6.dp))
                        val filtered = filterMemoryEntries(entries, activeModel, searchQuery)
                        if (filtered.isEmpty()) {
                            Text(
                                if (searchQuery.isBlank()) "这个模型还没有记录"
                                else "没有匹配「$searchQuery」的记录",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            LazyColumn(Modifier.fillMaxWidth().height(300.dp)
                                .testTag("bilingual-memory-entries")) {
                                items(filtered, key = { "${it.language}\u0000${it.model}\u0000${it.original}" }) { entry ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable {
                                            startEditing(entry)
                                        }.padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${entry.original} → ${entry.translation}",
                                                style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                                            Text(
                                                languagePairDisplayName(entry.language),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { BilingualMemoryDictionary.delete(context, entry) },
                                            modifier = Modifier.testTag("bilingual-memory-delete"),
                                        ) { Icon(Icons.Filled.Delete, contentDescription = "删除") }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showManage = false }) { Text("关闭") } },
        )
    }
    editing?.let { entry ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("修改词条") },
            text = {
                Column {
                    // 布局：原文输入框 - 原文语言 - 译文语言 - 译文输入框（用户 12-23）。
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = editOriginal,
                            onValueChange = { editOriginal = it },
                            singleLine = true,
                            placeholder = { Text("原文") },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).testTag("bilingual-memory-edit-original"),
                        )
                        MemoryLanguagePicker(
                            selected = editSourceLanguage,
                            tag = "bilingual-memory-edit-source-language",
                            onSelect = { editSourceLanguage = it },
                        )
                        MemoryLanguagePicker(
                            selected = editTargetLanguage,
                            tag = "bilingual-memory-edit-target-language",
                            onSelect = { editTargetLanguage = it },
                        )
                        OutlinedTextField(
                            value = editTranslation,
                            onValueChange = { editTranslation = it },
                            singleLine = true,
                            placeholder = { Text("译文") },
                            textStyle = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f).testTag("bilingual-memory-edit-translation"),
                        )
                    }
                    if (editSourceLanguage == editTargetLanguage) {
                        Text(
                            "原文语言和译文语言不能相同",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Text(
                        "原文、译文和两种语言都可改；仍属于当前模型词库。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val ok = BilingualMemoryDictionary.updateEntry(
                        context, entry, editOriginal, editTranslation, editSourceLanguage, editTargetLanguage)
                    if (ok) {
                        notice = "已更新「${editOriginal.trim()}」"
                        editing = null
                    } else {
                        notice = "没有更新：原文或译文为空、语言相同，或记录已变化"
                    }
                }, modifier = Modifier.testTag("bilingual-memory-edit-save")) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("取消") } },
        )
    }
    renamingModel?.let { model ->
        AlertDialog(
            onDismissRequest = { renamingModel = null },
            title = { Text("重命名模型词库") },
            text = {
                Column {
                    Text(
                        "只修改显示名称（别名），不改模型标识、词条归属和学习路径；留空恢复默认名称。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = renameValue,
                        onValueChange = { renameValue = it.take(32) },
                        singleLine = true,
                        placeholder = { Text(modelDisplayName(model)) },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            .testTag("bilingual-memory-rename-value"),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = renameValue.trim().take(32)
                    // 和默认名一样就当没改名（不写别名）；清空则移除别名恢复默认显示。
                    SettingsPreferences.setBilingualMemoryAlias(
                        context, model, if (clean == modelDisplayName(model)) "" else clean)
                    aliasRevision++
                    renamingModel = null
                }, modifier = Modifier.testTag("bilingual-memory-rename-save")) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { renamingModel = null }) { Text("取消") } },
        )
    }
    // 只有「添加自定义词汇」才弹多行手动添加列表；编辑单条不在这个弹窗里。
    addingModel?.let { model ->
        AlertDialog(
            onDismissRequest = { addingModel = null },
            title = { Text("添加自定义词汇") },
            text = {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    Text(
                        "添加到「${labelOf(model)}」词库。每行依次填写：原文输入框 - 原文语言 - 译文语言 - 译文输入框；" +
                            "可以手动添加多行，一次保存。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    addRows.forEachIndexed { index, draft ->
                        Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = draft.original,
                                    onValueChange = { value ->
                                        addRows = addRows.mapIndexed { i, row ->
                                            if (i == index) row.copy(original = value) else row
                                        }
                                    },
                                    singleLine = true,
                                    placeholder = { Text("原文") },
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f).testTag("bilingual-memory-add-original:$index"),
                                )
                                MemoryLanguagePicker(
                                    selected = draft.sourceLanguage,
                                    tag = "bilingual-memory-add-source-language:$index",
                                    onSelect = { code ->
                                        addRows = addRows.mapIndexed { i, row ->
                                            if (i == index) row.copy(sourceLanguage = code) else row
                                        }
                                    },
                                )
                                MemoryLanguagePicker(
                                    selected = draft.targetLanguage,
                                    tag = "bilingual-memory-add-target-language:$index",
                                    onSelect = { code ->
                                        addRows = addRows.mapIndexed { i, row ->
                                            if (i == index) row.copy(targetLanguage = code) else row
                                        }
                                    },
                                )
                                OutlinedTextField(
                                    value = draft.translation,
                                    onValueChange = { value ->
                                        addRows = addRows.mapIndexed { i, row ->
                                            if (i == index) row.copy(translation = value) else row
                                        }
                                    },
                                    singleLine = true,
                                    placeholder = { Text("译文") },
                                    textStyle = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f).testTag("bilingual-memory-add-translation:$index"),
                                )
                            }
                            if (addRows.size > 1) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(
                                        onClick = {
                                            addRows = addRows.filterIndexed { i, _ -> i != index }
                                        },
                                        modifier = Modifier.testTag("bilingual-memory-add-remove:$index"),
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("删除这一行")
                                    }
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            addRows = addRows + MemoryWordDraft(
                                sourceLanguage = "zh",
                                targetLanguage = addRows.lastOrNull()?.targetLanguage ?: "en",
                            )
                        },
                        modifier = Modifier.testTag("bilingual-memory-add-row"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("添加一行")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val drafts = addRows.mapNotNull { draft ->
                        if (draft.original.isBlank() || draft.translation.isBlank() ||
                            draft.sourceLanguage == draft.targetLanguage) null
                        else BilingualMemoryDictionary.MemoryEntry(
                            original = draft.original.trim(),
                            translation = draft.translation.trim(),
                            language = "${draft.sourceLanguage}>${draft.targetLanguage}",
                            model = model,
                        )
                    }
                    if (drafts.isEmpty()) {
                        notice = "没有可添加的词条：请填写原文和译文，且原文语言和译文语言不能相同"
                    } else {
                        val added = BilingualMemoryDictionary.addCustomEntries(context, model, drafts)
                        notice = "已添加 $added 条自定义词汇"
                        addingModel = null
                    }
                }, modifier = Modifier.testTag("bilingual-memory-add-save")) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { addingModel = null }) { Text("取消") } },
        )
    }
}

/** 手动添加弹窗的一行草稿；编辑单条词条用独立状态，不复用多行列表。 */
private data class MemoryWordDraft(
    val original: String = "",
    val translation: String = "",
    val sourceLanguage: String = "zh",
    val targetLanguage: String = "en",
)

/** 语言下拉选择器：显示当前语言，点开可选全部支持语言（原文语言/译文语言都用它）。 */
@Composable
private fun MemoryLanguagePicker(
    selected: String,
    tag: String,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable { open = true }
            .padding(horizontal = 4.dp, vertical = 9.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "${BilingualMemoryDictionary.languageLabel(selected)} ▾",
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            BilingualMemoryDictionary.LANGUAGE_OPTIONS.forEach { language ->
                DropdownMenuItem(
                    text = { Text(language.label) },
                    onClick = {
                        open = false
                        onSelect(language.code)
                    },
                    modifier = Modifier.testTag("$tag:${language.code}"),
                )
            }
        }
    }
}
