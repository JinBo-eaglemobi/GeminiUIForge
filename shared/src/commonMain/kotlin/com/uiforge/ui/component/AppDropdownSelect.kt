package com.uiforge.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.selectedBorder

/**
 * 全项目统一通用下拉选择组件 (AppDropdownSelect)。
 *
 * 核心特性：
 * 1. 【行业规范对齐】：区别于打字复合框 (ComboBox)，专注于值选择与动作菜单，全面替代散落的 Dropdown；
 * 2. 【多形态预设】：支持胶囊 [AppDropdownSelectVariant.CAPSULE]、边框表单 [AppDropdownSelectVariant.OUTLINED]、
 *    表格单元格 [AppDropdownSelectVariant.COMPACT_CELL] 与操作按钮 [AppDropdownSelectVariant.BUTTON]；
 * 3. 【高度可定制展示框】：提供 [customTrigger] 插槽，可完全自定义外部宿主展示卡片，面对极端个性化 UI 零阻碍；
 * 4. 【智能几何对齐】：
 *    - 无论向上还是向下弹出，均以展示组件顶边/底边为物理起点；
 *    - 自适应向左/向右展开，保证最长文案完整展示；
 *    - [matchAnchorWidth] 默认 true（受展示框限制）；设为 false 时依据最大候选文本自动向外弹性撑开并受视口 85% 保护；
 * 5. 【零胶水代码】：组件内部全自动托管展开/收起状态，业务调用彻底告别 `remember { mutableStateOf(false) }`。
 *
 * @param items 下拉候选项列表
 * @param selectedItem 当前选中的项
 * @param onItemSelected 项选中的回调
 * @param itemLabel 将项转为显示文本的函数
 * @param modifier 外部修饰符
 * @param variant 预设展示形态，默认为 [AppDropdownSelectVariant.CAPSULE]
 * @param matchAnchorWidth 是否限制弹出菜单宽度与展示组件相同，默认为 true
 * @param placeholder 未选中时的占位文案
 * @param label 表单样式下浮动标签
 * @param itemIcon 候选项图标提取函数
 * @param leadingIcon 触发器左侧常驻图标
 * @param enabled 是否可用
 * @param showClearButton 是否展示清除按钮
 * @param onClear 点击清除时的回调
 * @param title 弹出菜单标题栏
 * @param emptyText 候选列表为空时的占位提示
 * @param textStyle 自定义文本样式
 * @param customTrigger 完全自定义展示框插槽（若非空，将覆盖 variant 默认外观）
 */
@Composable
fun <T> AppDropdownSelect(
    items: List<T>,
    selectedItem: T?,
    onItemSelected: (T) -> Unit,
    itemLabel: (T) -> String,
    modifier: Modifier = Modifier,
    variant: AppDropdownSelectVariant = AppDropdownSelectVariant.CAPSULE,
    matchAnchorWidth: Boolean = true,
    placeholder: String = "",
    label: String? = null,
    itemIcon: ((T) -> ImageVector?)? = null,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    showClearButton: Boolean = false,
    onClear: (() -> Unit)? = null,
    title: String? = null,
    emptyText: String? = null,
    textStyle: TextStyle? = null,
    customTrigger: (@Composable (selectedItem: T?, isExpanded: Boolean, toggle: () -> Unit) -> Unit)? = null
) {
    val spacing = LocalAppSpacing.current
    var isExpanded by remember { mutableStateOf(false) }

    val hasMenu = items.isNotEmpty() || emptyText != null
    val displayValue = if (selectedItem != null) itemLabel(selectedItem) else ""

    // 当不受展示框宽度限制时，动态估算候选项中最长文本自然撑开宽度
    val estimatedMaxContentWidthDp: Dp? = remember(items, matchAnchorWidth) {
        if (matchAnchorWidth || items.isEmpty()) {
            null
        } else {
            val maxTextWidthDp = items.maxOfOrNull { item ->
                val str = itemLabel(item)
                str.fold(0.dp) { acc, ch ->
                    acc + if (ch.code > 127) 14.dp else 8.dp
                }
            } ?: 0.dp
            maxTextWidthDp + (if (itemIcon != null) 28.dp else 0.dp) + 48.dp
        }
    }

    AppDropdownMenu(
        expanded = isExpanded,
        onDismissRequest = { isExpanded = false },
        modifier = modifier,
        matchAnchorWidth = matchAnchorWidth,
        contentWidthDp = estimatedMaxContentWidthDp,
        title = title,
        totalCount = if (items.isNotEmpty()) items.size else null,
        trigger = { expanded, _ ->
            val toggle = {
                if (enabled && hasMenu) {
                    isExpanded = !isExpanded
                }
            }

            if (customTrigger != null) {
                // 1. 完全自定义展示框
                customTrigger(selectedItem, expanded, toggle)
            } else {
                // 2. 预设形态渲染
                when (variant) {
                    AppDropdownSelectVariant.CAPSULE -> {
                        val capsuleShape = RoundedCornerShape(spacing.inspectorFieldCornerRadius)
                        val contentAlpha = if (enabled) 1f else 0.48f
                        val activeTint = if (displayValue.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = contentAlpha)
                        }
                        val capsuleBg = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                            alpha = if (enabled) 0.45f else 0.25f
                        )
                        val capsuleBorder = if (expanded && enabled) {
                            MaterialTheme.colorScheme.selectedBorder
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 0.35f else 0.2f)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(spacing.inspectorFieldHeight)
                                .clip(capsuleShape)
                                .background(capsuleBg)
                                .border(
                                    width = if (expanded && enabled) 1.dp else 0.8.dp,
                                    color = capsuleBorder,
                                    shape = capsuleShape
                                )
                                .clickable(enabled = enabled && hasMenu, onClick = toggle)
                                .pointerHoverIcon(if (enabled && hasMenu) PointerIcon.Hand else PointerIcon.Default)
                                .padding(horizontal = spacing.inspectorFieldPaddingHorizontal)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (leadingIcon != null) {
                                    Icon(
                                        imageVector = leadingIcon,
                                        contentDescription = null,
                                        tint = activeTint,
                                        modifier = Modifier.size(spacing.inspectorInlineIconSize)
                                    )
                                }
                                Text(
                                    text = displayValue.ifBlank { placeholder },
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    style = (textStyle ?: MaterialTheme.typography.bodyMedium).copy(color = activeTint)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (showClearButton && displayValue.isNotEmpty() && enabled && onClear != null) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "清除",
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier
                                            .size(spacing.inspectorInlineIconSize)
                                            .clickable { onClear() }
                                            .pointerHoverIcon(PointerIcon.Hand)
                                    )
                                    Spacer(Modifier.width(spacing.inspectorControlGap))
                                }
                                if (hasMenu && enabled) {
                                    Icon(
                                        imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(spacing.iconCompactSize)
                                    )
                                }
                            }
                        }
                    }

                    AppDropdownSelectVariant.OUTLINED -> {
                        OutlinedTextField(
                            value = displayValue,
                            onValueChange = { },
                            readOnly = true,
                            enabled = enabled,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = enabled && hasMenu, onClick = toggle),
                            label = label?.let { { Text(it) } },
                            placeholder = { Text(placeholder) },
                            leadingIcon = leadingIcon?.let {
                                { Icon(it, contentDescription = null, modifier = Modifier.size(spacing.iconStandardSize)) }
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (showClearButton && displayValue.isNotEmpty() && enabled && onClear != null) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "清除",
                                            tint = MaterialTheme.colorScheme.outline,
                                            modifier = Modifier
                                                .size(spacing.iconCompactSize)
                                                .clickable { onClear() }
                                                .pointerHoverIcon(PointerIcon.Hand)
                                        )
                                        Spacer(Modifier.width(spacing.extraSmall))
                                    }
                                    if (hasMenu && enabled) {
                                        Icon(
                                            imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .clickable(enabled = enabled, onClick = toggle)
                                                .pointerHoverIcon(PointerIcon.Hand)
                                        )
                                    }
                                }
                            },
                            shape = AppShapes.small,
                            colors = OutlinedTextFieldDefaults.colors()
                        )
                    }

                    AppDropdownSelectVariant.COMPACT_CELL -> {
                        val cellShape = AppShapes.extraSmall
                        val cellBorder = if (expanded && enabled) {
                            MaterialTheme.colorScheme.selectedBorder
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 0.35f else 0.2f)
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .clip(cellShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.35f))
                                .border(0.8.dp, cellBorder, cellShape)
                                .clickable(enabled = enabled && hasMenu, onClick = toggle)
                                .pointerHoverIcon(if (enabled && hasMenu) PointerIcon.Hand else PointerIcon.Default)
                                .padding(horizontal = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (leadingIcon != null) {
                                    Icon(
                                        imageVector = leadingIcon,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = displayValue.ifBlank { placeholder },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (hasMenu && enabled) {
                                Icon(
                                    imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }

                    AppDropdownSelectVariant.BUTTON -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.small),
                            modifier = Modifier
                                .clip(AppShapes.small)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppShapes.small)
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable(enabled = enabled && hasMenu, onClick = toggle)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .padding(horizontal = spacing.medium, vertical = spacing.small)
                        ) {
                            if (leadingIcon != null) {
                                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(spacing.iconStandardSize))
                            }
                            Text(
                                text = displayValue.ifBlank { placeholder },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(spacing.iconCompactSize)
                            )
                        }
                    }
                }
            }
        }
    ) { dismiss ->
        if (items.isEmpty()) {
            AppMenuItemRow(
                title = emptyText ?: "",
                onClick = dismiss
            )
        } else {
            items.forEach { item ->
                AppMenuItemRow(
                    title = itemLabel(item),
                    icon = itemIcon?.invoke(item),
                    isSelected = (item == selectedItem),
                    onClick = {
                        onItemSelected(item)
                        dismiss()
                    }
                )
            }
        }
    }
}
