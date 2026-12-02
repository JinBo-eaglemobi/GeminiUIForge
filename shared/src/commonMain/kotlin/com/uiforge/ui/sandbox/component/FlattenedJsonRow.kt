package com.uiforge.ui.sandbox.component

import com.uiforge.model.sandbox.SandboxJsonNode

/**
 * 展平后的 JSON 结构树单行视图模型。
 */
data class FlattenedJsonRow(
    val node: SandboxJsonNode,
    val depth: Int
)
