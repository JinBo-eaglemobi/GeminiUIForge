package com.uiforge.ui.component

/**
 * 下拉选择框预设展示形态枚举。
 */
enum class AppDropdownSelectVariant {
    /** 工业流线胶囊（无独立外边框，半透明底色，UI Studio 属性面板标准风格） */
    CAPSULE,

    /** 经典带边框表单框（适合设置弹窗与独立表单） */
    OUTLINED,

    /** 表格单元格专用紧凑模式（32dp 极简紧凑无多余内边距） */
    COMPACT_CELL,

    /** 操作按钮形态（带边框或纯色背景，常用于动作菜单触发器） */
    BUTTON
}
