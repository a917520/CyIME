package com.kingzcheung.xime.service

/** Selected text survives editor rejection; only an explicit retry may deliver it again. */
internal data class PendingCandidateCommit(
    val owner: InputCommandOwner,
    val text: String,
    val t9: Boolean,
    val learnSelection: Boolean = true,
    val caret: CommitCaret = CommitCaret.NONE,
    /** 通讯录的人名：上屏不学习（见 [CandidateAction.isPrivate]）。 */
    val isPrivate: Boolean = false,
    /** 插件面板候选：上屏到应用并关面板（见 [CandidateAction.panelCommit]）。 */
    val panelCommit: Boolean = false,
    /**
     * 双语上划选中的只是当前组合的一段：英文上屏后保留 Rime 里剩下的组合，
     * 让后面的字继续从候选栏选，而不是清掉整段编码。
     */
    val preserveComposition: Boolean = false,
    /** 双语上划的英文：前一格已经是英文词时自动补一个词间空格（不重复补已有空白）。 */
    val autoSpaceBeforeEnglish: Boolean = false,
)
