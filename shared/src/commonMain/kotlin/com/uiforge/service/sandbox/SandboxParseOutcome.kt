package com.uiforge.service.sandbox

import com.uiforge.model.sandbox.SandboxJsonNode
import com.uiforge.model.sandbox.SandboxLayoutFormat
import com.uiforge.model.sandbox.SandboxLayoutPage

/**
 * 外部 JSON 文件安全解析与布局转译的最终结果封装。
 */
data class SandboxParseOutcome(
    val formattedJson: String,
    val jsonTree: SandboxJsonNode?,
    val layoutFormat: SandboxLayoutFormat,
    val layoutPages: List<SandboxLayoutPage>,
    val errorMessage: String? = null,
    val warningMessage: String? = null
)
