package com.uiforge.ui.uistudio.model

import com.uiforge.model.ui.UIBlockType

/**
 * 未保存期间组件类型切换缓存的检索主键。
 */
data class TypeSwitchCacheKey(
    val pageId: String,
    val blockId: String,
    val type: UIBlockType
)
