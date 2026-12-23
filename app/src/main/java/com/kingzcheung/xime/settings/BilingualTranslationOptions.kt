package com.kingzcheung.xime.settings

/**
 * 双语双栏的译文来源：
 * - 离线词典：只查 candidate-gloss，最快、完全离线；
 * - 插件翻译：复用翻译插件配置，配了 API 走在线，没配 API 自动用宿主离线模型；
 * - 词典 + 插件翻译：词典命中先用词典，查不到再由插件翻译补上。
 */
enum class BilingualTranslationSource(val usesDictionary: Boolean, val usesPlugin: Boolean) {
    DICTIONARY(usesDictionary = true, usesPlugin = false),
    PLUGIN(usesDictionary = false, usesPlugin = true),
    DICTIONARY_AND_PLUGIN(usesDictionary = true, usesPlugin = true),
}

/** 中文候选可翻译成的语言。离线词典只支持英文；其他语言由插件/离线翻译模型提供。 */
enum class BilingualTranslationTarget(val code: String, val label: String) {
    ENGLISH("en", "English"),
    JAPANESE("ja", "日本語"),
    KOREAN("ko", "한국어"),
}

/** 某一格气泡的译文实际来自哪里；上划时用来核对按下看到的译文没有被换掉。 */
enum class CandidateTranslationOrigin {
    /** 在线翻译自学习词库（最优先，无 0.3 秒防抖限制）。 */
    MEMORY,
    DICTIONARY,
    PLUGIN,
}
