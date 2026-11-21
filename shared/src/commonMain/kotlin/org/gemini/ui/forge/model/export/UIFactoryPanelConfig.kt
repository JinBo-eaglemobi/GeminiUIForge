package org.gemini.ui.forge.model.export

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * 纯代码 UIFactory 单页面/面板静态配置数据模型 (IPanelConfig)。
 * 对应生成的静态文件路径恒为 res/layout/{name}.json。
 *
 * @property type 组件大类，根节点恒为 "panel"
 * @property name 页面唯一标识符（对应 UIStudioPage.id，如 "Main", "BottomView", "LineStakeView"）
 * @property x 相对直接父级的局部 X 坐标（像素），页面根节点恒为 0
 * @property y 相对直接父级的局部 Y 坐标（像素），页面根节点恒为 0
 * @property width 页面设计基准逻辑宽度
 * @property height 页面设计基准逻辑高度
 * @property alpha 页面根级不透明度 (0.0 ~ 1.0)
 * @property src 外部组件引用相对路径（仅当该图元为组件引用实例时非空，如 "res/layout/LineStakeView.json"）
 * @property controllers 页面根级状态机控制器列表（Root-Only，JsonObject 原样保真）
 * @property transitions 页面根级补间动效列表（Root-Only，JsonObject 原样保真）
 * @property elements 包含的所有直接子图元配置列表
 */
@Serializable
data class UIFactoryPanelConfig(
    val type: String = "panel",
    val name: String,
    val x: Int = 0,
    val y: Int = 0,
    val width: Int,
    val height: Int,
    val alpha: Float = 1.0f,
    val src: String? = null,
    val controllers: List<JsonObject> = emptyList(),
    val transitions: List<JsonObject> = emptyList(),
    val elements: List<JsonObject> = emptyList()
)
