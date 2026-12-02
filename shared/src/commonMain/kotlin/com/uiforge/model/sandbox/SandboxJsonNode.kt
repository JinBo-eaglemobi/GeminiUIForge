package com.uiforge.model.sandbox

/**
 * 沙盒中解析出的交互式 JSON 树节点模型（只读不可变）。
 *
 * @property id 全局唯一路径节点标识（如 `$.layouts.MainPage.elements[0]`）
 * @property key 键名或数组下标展示名（如 `elements`、`[0]`、`root`）
 * @property valueKind 值类型分类
 * @property previewValue 标量值的预览文本或集合摘要（如 `12 项`、`{8 个字段}`）
 * @property rawCopyValue 供一键复制的纯文本值
 * @property depth 嵌套层级深度（根节点为 0）
 * @property children 子节点列表
 */
data class SandboxJsonNode(
    val id: String,
    val key: String,
    val valueKind: SandboxJsonKind,
    val previewValue: String,
    val rawCopyValue: String,
    val depth: Int,
    val children: List<SandboxJsonNode> = emptyList()
)
