package com.uiforge.service.sandbox

import com.uiforge.model.ui.SerialRect

/**
 * 图集单帧坐标映射条目（对应 `atlas.json` 内单张子图的物理图集路径与裁切矩形）。
 */
data class AtlasFrameEntry(
    val imagePath: String,
    val rect: SerialRect
)
