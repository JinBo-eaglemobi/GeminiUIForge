package com.uiforge.ui.component.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.chat_thinking_level_menu_title
import uiforge.composeapp.generated.resources.chat_thinking_level_tip
import com.uiforge.model.ai.AiModelInfo
import com.uiforge.model.chat.ThinkingLevel
import com.uiforge.ui.component.AppMenu
import com.uiforge.ui.component.AppMenuTier
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.LocalAppSpacing
import org.jetbrains.compose.resources.stringResource

/**
 * 通用思考等级选择器组件（底栏药丸 + 卡片化下拉菜单）
 *
 * 遵循一文件一 Composable 铁律，供 UI Studio 对话输入栏与 Slots 工作台配置行统一复用。
 * 严格遵循【AppMenu 统一尺寸体系】：
 * - 动态测量触发按钮宽度并通过 anchorWidth = anchorWidthDp 透传给 AppMenu（tier = AppMenuTier.COMPACT）；
 * - 默认向上偏移安全展开（offset = DpOffset(0.dp, (-8).dp)），杜绝冲出视口截断；
 * - 仅当 [selectedModel].supportsThinking 为 true 时渲染，专属生图模型自动隐藏。
 */
@Composable
fun CommonThinkingLevelSelector(
    selectedModel: AiModelInfo,
    currentLevel: ThinkingLevel,
    onLevelSelected: (ThinkingLevel) -> Unit,
    modifier: Modifier = Modifier,
    useShortLabel: Boolean = true,
    isIconOnly: Boolean = false,
    offset: DpOffset = DpOffset(0.dp, (-8).dp)
) {
    if (!selectedModel.supportsThinking) return

    val spacing = LocalAppSpacing.current
    var isExpanded by remember { mutableStateOf(false) }
    var anchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val anchorWidthDp = with(density) { anchorWidthPx.toDp() }

    Box(modifier = modifier) {
        val isNonDefault = currentLevel != ThinkingLevel.DEFAULT
        val containerColor = if (isNonDefault) {
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        }
        val borderColor = if (isNonDefault) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        }
        val contentColor = if (isNonDefault) {
            MaterialTheme.colorScheme.tertiary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

        Surface(
            shape = MaterialTheme.shapes.small,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .height(32.dp)
                .onGloballyPositioned { coordinates ->
                    anchorWidthPx = coordinates.size.width
                }
                .clickable { isExpanded = true }
                .tip(stringResource(Res.string.chat_thinking_level_tip, currentLevel.displayName))
        ) {
            if (isIconOnly) {
                // 单图标紧凑模式 (Icon-Only Mode)
                Box(
                    modifier = Modifier.size(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = currentLevel.displayName,
                        modifier = Modifier.size(16.dp),
                        tint = contentColor
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                ) {
                    Icon(
                        imageVector = Icons.Default.Psychology,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = contentColor
                    )
                    Spacer(modifier = Modifier.width(spacing.extraSmall))
                    Text(
                        text = if (useShortLabel) currentLevel.shortLabel else currentLevel.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = contentColor
                    )
                }
            }
        }

        AppMenu(
            expanded = isExpanded,
            items = ThinkingLevel.entries,
            onDismissRequest = { isExpanded = false },
            onItemSelected = { level ->
                onLevelSelected(level)
                isExpanded = false
            },
            tier = AppMenuTier.COMPACT,
            anchorWidth = anchorWidthDp,
            title = stringResource(Res.string.chat_thinking_level_menu_title),
            offset = offset,
            itemContent = { level ->
                CommonThinkingLevelCard(
                    level = level,
                    isSelected = level == currentLevel,
                    onSelect = {
                        onLevelSelected(level)
                        isExpanded = false
                    }
                )
            }
        )
    }
}
