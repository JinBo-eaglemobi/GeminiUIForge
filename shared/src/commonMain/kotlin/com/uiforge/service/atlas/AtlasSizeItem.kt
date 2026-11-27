package com.uiforge.service.atlas

/**
 * 矩形装箱算法输入尺寸条目。
 *
 * @property name 切片唯一名称
 * @property width 切片像素宽度
 * @property height 切片像素高度
 */
data class AtlasSizeItem(
    val name: String,
    val width: Int,
    val height: Int
)
