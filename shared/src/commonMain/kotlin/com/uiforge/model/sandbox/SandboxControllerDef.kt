package com.uiforge.model.sandbox

/**
 * 沙盒布局页面级控制器定义。
 */
data class SandboxControllerDef(
    val name: String,
    val pages: List<SandboxControllerPageDef>,
    val selectedIndex: Int = 0
)
