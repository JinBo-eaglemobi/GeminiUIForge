package com.uiforge.model.ui

import kotlinx.serialization.Serializable

/**
 * UI Studio 页面（Page）组件扩展类型枚举。
 *
 * 对齐 `tsCore.UIFactory` 的容器/组件类型契约：
 * - [PANEL] 对应默认普通组件面板（界面显示为「(无)」，导出 `type: "panel"`）；
 * - 其余扩展类型对应按钮、标签、进度条、滚动条、滑动条与下拉框。
 *
 * @property exportType 导出至游戏工程布局 JSON 时的 `type` 字段值
 */
@Serializable
enum class UIPageExtensionType(val exportType: String) {
    /** 默认普通面板容器（界面显示为「(无)」） */
    PANEL("panel"),
    /** 按钮扩展组件 */
    BUTTON("button"),
    /** 标签扩展组件 */
    LABEL("label"),
    /** 进度条扩展组件 */
    PROGRESS_BAR("progressbar"),
    /** 滚动条扩展组件 */
    SCROLL_BAR("scrollbar"),
    /** 滑动条扩展组件 */
    SLIDER("slider"),
    /** 下拉框扩展组件 */
    COMBO_BOX("combobox")
}
