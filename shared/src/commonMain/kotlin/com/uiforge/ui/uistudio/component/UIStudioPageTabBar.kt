package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewQuilt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.extend.contextMenuClickable
import com.uiforge.ui.common.HorizontalScrollbarAdapter
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppMenu
import com.uiforge.ui.component.AppMenuItemRow
import com.uiforge.ui.component.AppMenuTier
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.warning
import com.uiforge.ui.uistudio.UIStudioViewModel
import com.uiforge.utils.findBlockById
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.uistudio_tab_close
import uiforge.composeapp.generated.resources.uistudio_tab_close_all
import uiforge.composeapp.generated.resources.uistudio_tab_close_others
import uiforge.composeapp.generated.resources.uistudio_tab_deleted_badge
import uiforge.composeapp.generated.resources.uistudio_tab_deleted_tip
import uiforge.composeapp.generated.resources.uistudio_tab_unsaved_tip

/**
 * UI Studio 中间视图工作区顶部多页面标签栏组件 (Page Tab Bar)。
 *
 * 遵循一文件一 Composable 铁律。
 * 支持展示当前打开的视图列表、标签页切换、常规关闭 (×) 以及快捷新建视图。
 *
 * @param viewModel UI Studio 核心 ViewModel
 * @param modifier 外部修饰符
 */
@Composable
fun UIStudioPageTabBar(
    viewModel: UIStudioViewModel,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val dynamicTabStyle = if (spacing.isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    val state = viewModel.state
    val allPages = state.project?.studioPages ?: emptyList()
    val openIds = state.openViewIds
    val currentActiveId = state.currentViewId
    val scrollState = rememberScrollState()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(spacing.sidebarTabBarHeight)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = spacing.extraSmall)
        ) {
            // 水平滚动的标签容器
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = spacing.extraSmall)
                        .horizontalScroll(scrollState)
                ) {
                    openIds.forEach { viewId ->
                    val page = allPages.find { it.id == viewId }
                    val isDeleted = page == null
                    val isActive = viewId == currentActiveId
                    val isDirty = state.dirtyPageIds.contains(viewId) && !isDeleted
                    var showContextMenu by remember { mutableStateOf(false) }

                    val tabBgColor = if (isActive) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        Color.Transparent
                    }
                    val contentColor = when {
                        isDeleted -> MaterialTheme.colorScheme.error
                        isActive -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(top = spacing.extraSmall / 2)
                                .clip(RoundedCornerShape(topStart = spacing.small, topEnd = spacing.small))
                                .background(tabBgColor)
                                .then(
                                    if (isDeleted) Modifier.tip(stringResource(Res.string.uistudio_tab_deleted_tip, viewId))
                                    else Modifier
                                )
                                .contextMenuClickable(
                                    onClick = { viewModel.pageManager.selectView(viewId) },
                                    onContextMenu = { showContextMenu = true }
                                )
                                .padding(horizontal = spacing.medium)
                        ) {
                            Icon(
                                imageVector = if (isDeleted) Icons.Default.ErrorOutline else Icons.AutoMirrored.Filled.ViewQuilt,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(spacing.inspectorInlineIconSize)
                            )
                            Text(
                                text = viewId,
                                style = dynamicTabStyle.copy(
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    textDecoration = if (isDeleted) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isDirty) {
                                Box(
                                    modifier = Modifier
                                        .size(spacing.small)
                                        .background(MaterialTheme.colorScheme.warning, CircleShape)
                                        .tip(stringResource(Res.string.uistudio_tab_unsaved_tip))
                                )
                            }
                            if (isDeleted) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = AppShapes.extraSmall
                                ) {
                                    Text(
                                        text = stringResource(Res.string.uistudio_tab_deleted_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(spacing.extraSmall))
                            // 关闭标签按钮
                            AppIconButton(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(Res.string.uistudio_tab_close),
                                onClick = { viewModel.pageManager.closeViewTab(viewId) },
                                tier = AppIconButtonTier.MICRO,
                                tooltip = stringResource(Res.string.uistudio_tab_close),
                                tint = MaterialTheme.colorScheme.outline
                            )
                        }

                        // 标签页右键菜单
                        AppMenu(
                            expanded = showContextMenu,
                            onDismissRequest = { showContextMenu = false },
                            tier = AppMenuTier.COMPACT
                        ) {
                            AppMenuItemRow(
                                title = stringResource(Res.string.uistudio_tab_close),
                                icon = Icons.Default.Close,
                                onClick = {
                                    showContextMenu = false
                                    viewModel.pageManager.closeViewTab(viewId)
                                }
                            )
                            AppMenuItemRow(
                                title = stringResource(Res.string.uistudio_tab_close_others),
                                icon = Icons.Default.Clear,
                                isEnabled = openIds.size > 1,
                                onClick = {
                                    showContextMenu = false
                                    viewModel.pageManager.closeOtherViewTabs(viewId)
                                }
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = spacing.extraSmall, horizontal = spacing.small))
                            AppMenuItemRow(
                                title = stringResource(Res.string.uistudio_tab_close_all),
                                icon = Icons.Default.Close,
                                iconTint = MaterialTheme.colorScheme.error,
                                textColor = MaterialTheme.colorScheme.error,
                                onClick = {
                                    showContextMenu = false
                                    viewModel.pageManager.closeAllViewTabs()
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(spacing.extraSmall))
                }
            }

            HorizontalScrollbarAdapter(
                scrollState = scrollState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            )
        }

        // 右侧一键关闭全部标签入口
        if (openIds.isNotEmpty()) {
            AppIconButton(
                imageVector = Icons.Default.Clear,
                onClick = { viewModel.pageManager.closeAllViewTabs() },
                tier = AppIconButtonTier.COMPACT,
                tooltip = stringResource(Res.string.uistudio_tab_close_all)
            )
        }
    }
}
}
