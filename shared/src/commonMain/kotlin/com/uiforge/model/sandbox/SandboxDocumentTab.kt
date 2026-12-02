package com.uiforge.model.sandbox

/**
 * 沙盒临时预览页签状态模型。
 * 生命周期完全驻留内存，关闭页签或退出沙盒后立即销毁，不落盘任何记录。
 */
data class SandboxDocumentTab(
    val tabId: String,
    val fileName: String,
    val filePath: String,
    val baseDir: String,
    val fileSizeBytes: Long = 0L,
    val contentType: SandboxContentType = SandboxContentType.JSON_RAW,
    val isLayoutDetected: Boolean = false,
    val layoutFormat: SandboxLayoutFormat = SandboxLayoutFormat.UNKNOWN,
    val isUifbBinary: Boolean = false,
    val uifbMetadata: SandboxUifbMetadata? = null,
    val rawText: String = "",
    val formattedJson: String = "",
    val jsonTree: SandboxJsonNode? = null,
    val layoutPages: List<SandboxLayoutPage> = emptyList(),
    val activeLayoutPageIndex: Int = 0,
    val selectedLayoutNodeId: String? = null,
    val hiddenNodeIds: Set<String> = emptySet(),
    val activeControllerPages: Map<String, Int> = emptyMap(),
    val markdownHeadings: List<MarkdownHeadingItem> = emptyList(),
    val activeHeadingId: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val warningMessage: String? = null
) {
    /** 当前激活的布局页面（仅当存在解析出的布局页时非空） */
    val activeLayoutPage: SandboxLayoutPage?
        get() = layoutPages.getOrNull(activeLayoutPageIndex)
}
