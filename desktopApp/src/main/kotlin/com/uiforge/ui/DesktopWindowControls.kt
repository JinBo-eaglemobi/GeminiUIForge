package com.uiforge.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import com.uiforge.ui.component.tip

/**
 * PC 桌面端自定义标题栏右侧三联控制按钮组件。
 * 提供最小化、最大化/还原、关闭（带经典工业红底悬停与二次确认）。
 */
@Composable
fun DesktopWindowControls(
    isMaximized: Boolean,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onRequestClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VerticalDivider(
            modifier = Modifier.height(20.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        // 1. 最小化按钮
        val minSource = remember { MutableInteractionSource() }
        val minHovered by minSource.collectIsHoveredAsState()
        val minPressed by minSource.collectIsPressedAsState()
        val minBg by animateColorAsState(
            when {
                minPressed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                minHovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                else -> Color.Transparent
            }
        )
        val minIconColor = if (minHovered || minPressed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

        Box(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight()
                .hoverable(minSource)
                .clickable(interactionSource = minSource, indication = null, onClick = onMinimize)
                .pointerHoverIcon(PointerIcon.Default)
                .tip("最小化"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                if (minBg != Color.Transparent) drawRect(minBg)
                val stroke = 1.2.dp.toPx()
                val len = 10.dp.toPx()
                val startX = (size.width - len) / 2f
                val y = size.height / 2f
                drawLine(minIconColor, Offset(startX, y), Offset(startX + len, y), stroke)
            }
        }

        // 2. 最大化 / 还原按钮
        val maxSource = remember { MutableInteractionSource() }
        val maxHovered by maxSource.collectIsHoveredAsState()
        val maxPressed by maxSource.collectIsPressedAsState()
        val maxBg by animateColorAsState(
            when {
                maxPressed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                maxHovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                else -> Color.Transparent
            }
        )
        val maxIconColor = if (maxHovered || maxPressed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant

        Box(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight()
                .hoverable(maxSource)
                .clickable(interactionSource = maxSource, indication = null, onClick = onToggleMaximize)
                .pointerHoverIcon(PointerIcon.Default)
                .tip(if (isMaximized) "还原" else "最大化"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                if (maxBg != Color.Transparent) drawRect(maxBg)
                val stroke = 1.2.dp.toPx()
                if (!isMaximized) {
                    val s = 10.dp.toPx()
                    val l = (size.width - s) / 2f
                    val t = (size.height - s) / 2f
                    drawRect(maxIconColor, Offset(l, t), Size(s, s), style = Stroke(stroke))
                } else {
                    val s = 8.dp.toPx()
                    val offset = 2.dp.toPx()
                    val baseL = (size.width - s - offset) / 2f
                    val baseT = (size.height - s - offset) / 2f
                    // 后方矩形
                    drawRect(maxIconColor, Offset(baseL + offset, baseT), Size(s, s), style = Stroke(stroke))
                    // 前方矩形
                    drawRect(maxIconColor, Offset(baseL, baseT + offset), Size(s, s), style = Stroke(stroke))
                }
            }
        }

        // 3. 关闭按钮
        val closeSource = remember { MutableInteractionSource() }
        val closeHovered by closeSource.collectIsHoveredAsState()
        val closePressed by closeSource.collectIsPressedAsState()
        val closeBg by animateColorAsState(
            when {
                closePressed -> MaterialTheme.colorScheme.errorContainer
                closeHovered -> MaterialTheme.colorScheme.error
                else -> Color.Transparent
            }
        )
        val closeIconColor = when {
            closePressed -> MaterialTheme.colorScheme.onErrorContainer
            closeHovered -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        Box(
            modifier = Modifier
                .width(44.dp)
                .fillMaxHeight()
                .hoverable(closeSource)
                .clickable(interactionSource = closeSource, indication = null, onClick = onRequestClose)
                .pointerHoverIcon(PointerIcon.Default)
                .tip("关闭"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                if (closeBg != Color.Transparent) drawRect(closeBg)
                val stroke = 1.2.dp.toPx()
                val cs = 10.dp.toPx()
                val l = (size.width - cs) / 2f
                val t = (size.height - cs) / 2f
                drawLine(closeIconColor, Offset(l, t), Offset(l + cs, t + cs), stroke)
                drawLine(closeIconColor, Offset(l + cs, t), Offset(l, t + cs), stroke)
            }
        }
    }
}
