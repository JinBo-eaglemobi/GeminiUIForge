package com.uiforge.ui.component.chat.traffic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.uiforge.model.chat.TrafficDirection
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppMenu
import com.uiforge.ui.component.AppMenuItemRow
import com.uiforge.ui.component.AppMenuTier
import com.uiforge.ui.component.AppSearchField
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.selectedBackground
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*

/**
 * 报文档案列表紧凑工具栏：搜索 / 方向过滤 / 排序 / 清空
 *
 * 严格遵循一文件一 Composable 红线与 UI 人机工程学规范。
 */
@Composable
fun TrafficListToolbar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    directionFilter: TrafficDirection?,
    onDirectionFilterChange: (TrafficDirection?) -> Unit,
    sortOrder: TrafficSortOrder,
    onSortOrderChange: (TrafficSortOrder) -> Unit,
    isEnabled: Boolean,
    onClearRequested: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    var isSortMenuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(spacing.rightSidebarHeaderHeight),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. 搜索框（弹性占满左侧余宽）
        AppSearchField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = stringResource(Res.string.traffic_search_hint),
            enabled = isEnabled,
            height = spacing.searchFieldHeight,
            modifier = Modifier.weight(1f)
        )

        // 2. 方向过滤药丸分段（全部 / REQ / RESP）
        Surface(
            shape = AppShapes.small,
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
            modifier = Modifier.height(spacing.searchFieldHeight)
        ) {
            Row(
                modifier = Modifier.padding(spacing.extraSmall / 2),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isAllSelected = directionFilter == null
                Box(
                    modifier = Modifier
                        .clip(AppShapes.extraSmall)
                        .background(if (isAllSelected) MaterialTheme.colorScheme.selectedBackground else Color.Transparent)
                        .clickable(enabled = isEnabled) { onDirectionFilterChange(null) }
                        .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(Res.string.traffic_filter_all),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAllSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val isReqSelected = directionFilter == TrafficDirection.REQ
                Box(
                    modifier = Modifier
                        .clip(AppShapes.extraSmall)
                        .background(if (isReqSelected) MaterialTheme.colorScheme.selectedBackground else Color.Transparent)
                        .clickable(enabled = isEnabled) { onDirectionFilterChange(TrafficDirection.REQ) }
                        .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(Res.string.traffic_filter_req),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isReqSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val isRespSelected = directionFilter == TrafficDirection.RESP
                Box(
                    modifier = Modifier
                        .clip(AppShapes.extraSmall)
                        .background(if (isRespSelected) MaterialTheme.colorScheme.selectedBackground else Color.Transparent)
                        .clickable(enabled = isEnabled) { onDirectionFilterChange(TrafficDirection.RESP) }
                        .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(Res.string.traffic_filter_resp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isRespSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3. 排序下拉菜单
        Box {
            AppButton(
                onClick = { isSortMenuOpen = true },
                text = stringResource(sortOrder.labelRes),
                icon = Icons.AutoMirrored.Filled.Sort,
                tier = AppButtonTier.COMPACT,
                variant = AppButtonVariant.OUTLINED,
                enabled = isEnabled,
                tooltip = stringResource(Res.string.traffic_sort_menu_title),
                shape = AppShapes.small
            )

            AppMenu(
                expanded = isSortMenuOpen,
                onDismissRequest = { isSortMenuOpen = false },
                tier = AppMenuTier.COMPACT,
                title = stringResource(Res.string.traffic_sort_menu_title)
            ) {
                TrafficSortOrder.entries.forEach { order ->
                    AppMenuItemRow(
                        title = stringResource(order.labelRes),
                        isSelected = (sortOrder == order),
                        onClick = {
                            onSortOrderChange(order)
                            isSortMenuOpen = false
                        }
                    )
                }
            }
        }

        // 4. 清空档案按钮（红色警示色）
        AppIconButton(
            onClick = onClearRequested,
            imageVector = Icons.Default.DeleteOutline,
            contentDescription = stringResource(Res.string.traffic_clear_menu_label),
            tooltip = stringResource(Res.string.traffic_clear_menu_label),
            tier = AppIconButtonTier.COMPACT,
            enabled = isEnabled,
            tint = if (isEnabled) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        )
    }
}
