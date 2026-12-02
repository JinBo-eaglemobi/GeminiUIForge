package com.uiforge.model.sandbox

/**
 * 沙盒布局页面动效（Transition）摘要定义。
 */
data class SandboxTransitionDef(
    val name: String,
    val autoPlay: Boolean = false,
    val targetNodeIds: List<String> = emptyList(),
    val itemCount: Int = 0
)
