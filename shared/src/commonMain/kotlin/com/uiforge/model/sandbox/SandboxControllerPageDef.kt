package com.uiforge.model.sandbox

/**
 * 沙盒布局控制器单个状态页签定义（如 `0,隐藏头部`）。
 */
data class SandboxControllerPageDef(
    val index: Int,
    val name: String,
    val rawEntry: String
)
