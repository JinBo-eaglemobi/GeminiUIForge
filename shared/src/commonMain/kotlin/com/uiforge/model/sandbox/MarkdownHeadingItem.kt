package com.uiforge.model.sandbox

/**
 * Markdown 标题大纲项模型。
 *
 * @property id 唯一标识
 * @property level 标题层级（1..6，对应 H1..H6）
 * @property title 剥离 Markdown 修饰语法后的纯文本标题
 * @property lineIndex 在源文档中的 0-based 行号
 * @property scrollRatio 该行在全文中的归一化位置比 [0f..1f]，用于精准滚动定位
 */
data class MarkdownHeadingItem(
    val id: String,
    val level: Int,
    val title: String,
    val lineIndex: Int,
    val scrollRatio: Float
)
