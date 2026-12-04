package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.uiforge.model.ui.SerialRect
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.canvasSelection
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * UI Studio 顶层独立高亮选框与 8 向控制手柄浮层组件。
 *
 * 按 T 键进入变换模式后置顶渲染于画布全部图元之上（zIndex = 1000f），
 * 提供双层高对比度外框、8 个白底高亮边框圆形控制手柄与智能防遮挡尺寸 HUD 药丸。
 */
@Composable
fun UIStudioBlockSelectionOverlay(
    selectedAbsBounds: SerialRect?,
    zoom: Float,
    pageWidth: Float,
    pageHeight: Float,
    modifier: Modifier = Modifier
) {
    val absBounds = selectedAbsBounds ?: return
    val widthDp = absBounds.width
    val heightDp = absBounds.height
    if (widthDp <= 0f || heightDp <= 0f) return

    val spacing = LocalAppSpacing.current
    val safeZoom = zoom.coerceAtLeast(0.1f)
    val selectionColor = MaterialTheme.colorScheme.canvasSelection
    val shadowColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.8f)
    val handleFillColor = MaterialTheme.colorScheme.onPrimary

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(1000f)
    ) {
        // 1. 双层高对比边框与 8 控制点手柄
        Canvas(modifier = Modifier.fillMaxSize()) {
            val leftPx = absBounds.left.dp.toPx()
            val topPx = absBounds.top.dp.toPx()
            val widthPx = widthDp.dp.toPx()
            val heightPx = heightDp.dp.toPx()

            val mainStrokeWidth = (2.2.dp / safeZoom).coerceIn(1.5.dp, 3.5.dp).toPx()
            val shadowStrokeWidth = mainStrokeWidth + (1.8.dp / safeZoom).coerceIn(1.dp, 2.5.dp).toPx()
            val handleRadius = (4.5.dp / safeZoom).coerceIn(3.5.dp, 6.5.dp).toPx()
            val handleStroke = (1.5.dp / safeZoom).coerceIn(1.dp, 2.dp).toPx()

            drawRect(
                color = shadowColor,
                topLeft = Offset(leftPx, topPx),
                size = Size(widthPx, heightPx),
                style = Stroke(width = shadowStrokeWidth)
            )
            drawRect(
                color = selectionColor,
                topLeft = Offset(leftPx, topPx),
                size = Size(widthPx, heightPx),
                style = Stroke(width = mainStrokeWidth)
            )

            val cx = leftPx + widthPx / 2f
            val cy = topPx + heightPx / 2f
            val rightPx = leftPx + widthPx
            val bottomPx = topPx + heightPx

            val handlePoints = listOf(
                Offset(leftPx, topPx),
                Offset(cx, topPx),
                Offset(rightPx, topPx),
                Offset(leftPx, cy),
                Offset(rightPx, cy),
                Offset(leftPx, bottomPx),
                Offset(cx, bottomPx),
                Offset(rightPx, bottomPx)
            )

            handlePoints.forEach { pt ->
                drawCircle(
                    color = shadowColor,
                    radius = handleRadius + handleStroke,
                    center = pt
                )
                drawCircle(
                    color = handleFillColor,
                    radius = handleRadius,
                    center = pt
                )
                drawCircle(
                    color = selectionColor,
                    radius = handleRadius,
                    center = pt,
                    style = Stroke(width = handleStroke)
                )
            }
        }

        // 2. 智能防遮挡 HUD 尺寸药丸标签
        val wInt = abs(widthDp).roundToInt()
        val hInt = abs(heightDp).roundToInt()
        val isNearTop = absBounds.top <= 40f
        val isNearBottom = absBounds.bottom >= (pageHeight - 60f)
        val pillOffsetYDp = when {
            isNearTop && isNearBottom -> absBounds.top + (12f / safeZoom)
            isNearBottom -> (absBounds.top - (26f / safeZoom)).coerceAtLeast(0f)
            else -> absBounds.top + heightDp + (6f / safeZoom)
        }

        Box(
            modifier = Modifier
                .offset(x = absBounds.left.dp, y = pillOffsetYDp.dp)
                .width(widthDp.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = AppShapes.small,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
                border = BorderStroke(0.6.dp, selectionColor.copy(alpha = 0.85f)),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall / 2),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$wInt × $hInt",
                        color = selectionColor,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
