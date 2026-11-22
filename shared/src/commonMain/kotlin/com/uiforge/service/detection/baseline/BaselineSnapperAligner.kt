package com.uiforge.service.detection.baseline

import com.uiforge.model.ui.SerialRect
import com.uiforge.model.ui.UIBlockType
import com.uiforge.service.detection.DetectionEngineMode
import com.uiforge.service.detection.IComponentAligner
import com.uiforge.utils.SmartEdgeSnapper
import com.uiforge.utils.SnappingResult

/**
 * 经典微观吸附对齐引擎 (Baseline Micro-Snapper)
 *
 * 基于 Skia 像素矩阵差分、周界环境背景采样、不动点收敛锁定与死区过滤。
 * 专精 0 误差微观像素级严丝合缝对齐。
 */
class BaselineSnapperAligner : IComponentAligner {
    override val mode: DetectionEngineMode = DetectionEngineMode.BASELINE_SNAPPER
    override val displayName: String = "经典微观吸附"

    override fun align(
        imageBytes: ByteArray,
        logicalBounds: SerialRect,
        blockType: UIBlockType,
        canvasWidth: Float,
        canvasHeight: Float
    ): SnappingResult? {
        return SmartEdgeSnapper.snapBounds(
            imageBytes = imageBytes,
            logicalBounds = logicalBounds,
            canvasWidth = canvasWidth,
            canvasHeight = canvasHeight
        )
    }
}
