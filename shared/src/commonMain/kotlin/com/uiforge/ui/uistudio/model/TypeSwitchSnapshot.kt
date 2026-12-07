package com.uiforge.ui.uistudio.model

import com.uiforge.model.ui.BlockProperties

/**
 * 未保存期间组件类型切换的属性与引用快照。
 */
data class TypeSwitchSnapshot(
    val properties: BlockProperties?,
    val assetHash: String?,
    val targetPageId: String?
)
