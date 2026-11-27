package com.uiforge.ui.uistudio.model

/**
 * UI Studio 当前活跃交互焦点区域枚举，用于精确路由 Delete 等全局快捷键。
 */
enum class UIStudioFocusArea {
    /** 画布与图层层级树（Delete 删除选中图元） */
    CANVAS_OR_HIERARCHY,

    /** 左侧视图界面列表面板（Delete 删除当前选中视图） */
    VIEWS_PANEL,

    /** 左侧素材库面板（Delete 触发选中素材删除） */
    ASSET_PANEL
}
