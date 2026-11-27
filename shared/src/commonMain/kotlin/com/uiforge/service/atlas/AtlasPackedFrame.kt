package com.uiforge.service.atlas

import kotlinx.serialization.Serializable

/**
 * 图集装箱后的单个切片帧坐标信息。
 *
 * @property name 切片名称
 * @property x 在图集中的左上角 X 坐标（像素）
 * @property y 在图集中的左上角 Y 坐标（像素）
 * @property width 切片原始宽度（像素）
 * @property height 切片原始高度（像素）
 * @property rotated 是否旋转了 90 度（当前默认不旋转，为 false）
 */
@Serializable
data class AtlasPackedFrame(
    val name: String,
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val rotated: Boolean = false
)
