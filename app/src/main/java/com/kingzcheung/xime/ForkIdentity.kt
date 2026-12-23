package com.kingzcheung.xime

/**
 * 语桥输入法（YuQiao IME）：基于 Cyletix/CyIME 的非官方修改版。
 * 集中放 fork 的身份与来源链接，关于页 / 更新检查 / 安装完整性检查共用。
 */
object ForkIdentity {
    const val APP_NAME = "语桥输入法"
    const val APP_NAME_EN = "YuQiao IME"
    const val REPO_OWNER = "a917520"
    const val REPO_NAME = "CyIME"
    const val REPO_URL = "https://github.com/a917520/CyIME"
    const val UPSTREAM_URL = "https://github.com/Cyletix/CyIME"
    const val UPSTREAM_RELEASES_URL = "$UPSTREAM_URL/releases"
    const val RELEASES_PAGE = "$REPO_URL/releases"
    const val ISSUES_URL = "$REPO_URL/issues"
    const val RELEASES_API = "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases?per_page=30"
    /** Release tag 以这个前缀开头，避免误触发上游按 `v*.*.*` 运行的 tag 发布工作流。 */
    const val RELEASE_TAG_PREFIX = "yuqiao-v"
    /** 改版打包的 APK 文件名前缀（gradle appName 也改成它）。 */
    const val APK_PREFIX = "YuQiao"
    const val USAGE_URL = "$REPO_URL/blob/feat/bilingual-dual-row-input/docs/usage.md"
    const val LICENSE_URL = "$UPSTREAM_URL/blob/main/LICENSE"
    const val AI_NOTICE_URL = "$REPO_URL/blob/feat/bilingual-dual-row-input/AI-NOTICE.md"
    const val README_URL = "$REPO_URL#readme"
}
