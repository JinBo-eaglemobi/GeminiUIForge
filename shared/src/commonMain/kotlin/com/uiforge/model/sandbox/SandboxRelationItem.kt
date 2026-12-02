package com.uiforge.model.sandbox

/**
 * 沙盒图元结构化关联关系条目。
 */
data class SandboxRelationItem(
    val category: SandboxRelationCategory,
    val targetId: String,
    val targetName: String,
    val summary: String,
    val navigableNodeId: String? = null,
    val externalSrc: String? = null
)
