package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BorderClear
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppIconButtonVariant
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.uistudio.UIStudioViewModel
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.canvas_hand_tool_cd
import uiforge.composeapp.generated.resources.canvas_hand_tool_enter
import uiforge.composeapp.generated.resources.canvas_hand_tool_exit
import kotlin.math.roundToInt

/**
 * 画布右上角悬浮视口缩放与自适应居中工具栏。
 * 包含缩小、当前缩放比（点击重置 100%）、放大、自适应居中、边框开关及抓手平移开关。
 */
@Composable
fun UIStudioCanvasToolbar(
    viewModel: UIStudioViewModel,
    isHandToolActive: Boolean = false,
    onToggleHandTool: () -> Unit = {},
    modifier: Modifier = Modifier,
    containerSize: IntSize = IntSize.Zero
) {
    val spacing = LocalAppSpacing.current
    val state = viewModel.state
    val zoomPercent = (state.scale * 100f).roundToInt()
    val dynamicTextStyle = if (spacing.isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        shape = AppShapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
            .shadow(elevation = 6.dp, shape = AppShapes.medium)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = 2.dp)
        ) {
            // 1. 缩小
            AppIconButton(
                imageVector = Icons.Default.Remove,
                contentDescription = "缩小",
                onClick = { viewModel.viewport.zoomOut() },
                tier = AppIconButtonTier.COMPACT,
                tint = MaterialTheme.colorScheme.onSurface,
                tooltip = "缩小画布 (滚轮向下)"
            )

            // 2. 缩放百分比胶囊（点击还原 100% 原寸，不影响画布坐标）
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(AppShapes.small)
                    .clickable {
                        viewModel.viewport.resetZoomTo100()
                    }
                    .padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                    .tip("还原为 100% 原始比例 (保持当前坐标)")
            ) {
                Text(
                    text = "$zoomPercent%",
                    style = dynamicTextStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 3. 放大
            AppIconButton(
                imageVector = Icons.Default.Add,
                contentDescription = "放大",
                onClick = { viewModel.viewport.zoomIn() },
                tier = AppIconButtonTier.COMPACT,
                tint = MaterialTheme.colorScheme.onSurface,
                tooltip = "放大画布 (滚轮向上)"
            )

            // 分割线
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(spacing.iconCompactSize)
                    .padding(horizontal = 2.dp)
            ) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // 4. 一键还原 100% 缩放值
            AppIconButton(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = "还原 100%",
                onClick = { viewModel.viewport.resetZoomTo100() },
                tier = AppIconButtonTier.COMPACT,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                tooltip = "一键还原 100% 缩放值 (保持当前坐标)"
            )

            // 5. 一键自适应居中
            AppIconButton(
                imageVector = Icons.Default.CenterFocusStrong,
                contentDescription = "居中",
                onClick = { viewModel.viewport.triggerFitToViewport() },
                tier = AppIconButtonTier.COMPACT,
                tint = MaterialTheme.colorScheme.onSurface,
                tooltip = "一键自适应视口居中"
            )

            // 分割线
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(spacing.iconCompactSize)
                    .padding(horizontal = 2.dp)
            ) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // 6. 一键切换图元边框显隐（纯净视觉预览模式）
            val isBordersVisible = state.isBlockBordersVisible
            AppIconButton(
                imageVector = if (isBordersVisible) Icons.Default.BorderOuter else Icons.Default.BorderClear,
                contentDescription = if (isBordersVisible) "隐藏图元边框" else "显示图元边框",
                onClick = { viewModel.canvasEditor.toggleBlockBordersVisibility() },
                tier = AppIconButtonTier.COMPACT,
                tint = if (isBordersVisible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                tooltip = if (isBordersVisible) "一键隐藏图元边框 (纯净预览模式)" else "恢复显示图元边框"
            )

            // 分割线
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(spacing.iconCompactSize)
                    .padding(horizontal = 2.dp)
            ) {
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            // 7. 抓手平移模式开关（支持触控板免按住键盘直接双击拖动整页平移，快捷键 H）
            AppIconButton(
                imageVector = Icons.Default.PanTool,
                contentDescription = stringResource(Res.string.canvas_hand_tool_cd),
                onClick = onToggleHandTool,
                tier = AppIconButtonTier.COMPACT,
                variant = if (isHandToolActive) AppIconButtonVariant.FILLED_TONAL else AppIconButtonVariant.GHOST,
                tint = if (isHandToolActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                tooltip = stringResource(if (isHandToolActive) Res.string.canvas_hand_tool_exit else Res.string.canvas_hand_tool_enter)
            )
        }
    }
}
