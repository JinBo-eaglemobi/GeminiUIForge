package com.uiforge.ui.sandbox.component

import com.uiforge.model.sandbox.SandboxLayoutNode

/**
 * 前序扁平化展开后的沙盒布局节点（携带嵌套层级深度用于缩进渲染）。
 */
data class FlattenedLayoutNode(
    val node: SandboxLayoutNode,
    val depth: Int
)
