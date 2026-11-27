package com.uiforge.service.atlas

/**
 * 单页矩形装箱布局结果。
 *
 * @property width 计算得到的图集页面宽度（像素）
 * @property height 计算得到的图集页面高度（像素）
 * @property frames 本页内所有已分配坐标的切片帧列表
 */
data class AtlasPageLayout(
    val width: Int,
    val height: Int,
    val frames: List<AtlasPackedFrame>
)
