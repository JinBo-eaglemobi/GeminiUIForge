package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ViewQuilt
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.extend.contextMenuClickable
import com.uiforge.model.ui.UIStudioPage
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppMenu
import com.uiforge.ui.component.AppMenuItemRow
import com.uiforge.ui.component.AppMenuTier
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.badgeBackground
import com.uiforge.ui.theme.badgeContent
import com.uiforge.ui.theme.destructiveContent
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.ui.uistudio.UIStudioViewModel
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.view_menu_delete
import uiforge.composeapp.generated.resources.view_menu_duplicate
import uiforge.composeapp.generated.resources.view_menu_insert_instance
import uiforge.composeapp.generated.resources.view_menu_open_folder
import uiforge.composeapp.generated.resources.view_menu_rename
import uiforge.composeapp.generated.resources.view_menu_switch
import uiforge.composeapp.generated.resources.view_row_delete_tip
import uiforge.composeapp.generated.resources.view_row_rename_tip

/**
 * UI Studio 单个视图列表行组件。
 *
 * 支持左键单击切换、双端统一上下文菜单（PC 端鼠标右键 / 移动端长按）、快捷重命名与删除。
 *
 * @param page 当前视图页面数据
 * @param isSelected 当前是否被选中激活
 * @param canDelete 当前视图是否允许被删除（总视图数 > 1）
 * @param viewModel UI Studio 核心 ViewModel
 * @param templateRepo 模板仓储
 * @param modifier 外部修饰符
 */
@Composable
fun UIStudioViewRowItem(
    page: UIStudioPage,
    isSelected: Boolean,
    canDelete: Boolean,
    viewModel: UIStudioViewModel,
    templateRepo: TemplateRepository,
    depth: Int = 0,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val dynamicTitleStyle = if (spacing.isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
    val dynamicBadgeStyle = MaterialTheme.typography.labelSmall
    var showContextMenu by remember { mutableStateOf(false) }
    var rowCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val isBeingDragged = viewModel.state.draggedPageId == page.id

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = if (depth > 0) spacing.large * depth - spacing.small else 0.dp)
        ) {
            if (depth > 0) {
                // 文件夹子视图左侧树形层级引导线
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(spacing.iconStandardSize)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                )
                Spacer(modifier = Modifier.width(spacing.small))
            }
            Surface(
                shape = AppShapes.small,
                color = when {
                    isBeingDragged -> MaterialTheme.colorScheme.selectedBackground.copy(alpha = 0.5f)
                    isSelected -> MaterialTheme.colorScheme.selectedBackground
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = if (isSelected || isBeingDragged) BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder) else null,
                modifier = Modifier
                    .weight(1f)
                    .clip(AppShapes.small)
                .onGloballyPositioned { rowCoords = it }
                .contextMenuClickable(
                    onClick = { viewModel.pageManager.selectView(page.id) },
                    onContextMenu = {
                        showContextMenu = true
                    }
                )
                .pointerInput(page.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!down.pressed) return@awaitEachGesture
                        if (currentEvent.buttons.isSecondaryPressed) return@awaitEachGesture

                        var isDragging = false
                        var totalDistance = 0f

                        drag(down.id) { change ->
                            val dragAmount = change.positionChange()
                            totalDistance += dragAmount.getDistance()
                            if (!isDragging && totalDistance > 6f) {
                                isDragging = true
                                viewModel.pageManager.setDraggedPageId(page.id)
                            }
                            if (isDragging) {
                                rowCoords?.localToWindow(change.position)?.let { winPos ->
                                    viewModel.viewport.updateDragCursorPosition(winPos)
                                }
                                change.consume()
                            }
                        }

                        if (isDragging) {
                            viewModel.pageManager.setDraggedPageId(null)
                            viewModel.viewport.updateDragCursorPosition(null)
                        }
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ViewQuilt,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(spacing.inspectorInlineIconSize)
                    )
                    Text(
                        text = page.id,
                        style = dynamicTitleStyle,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = AppShapes.extraSmall,
                        color = MaterialTheme.colorScheme.badgeBackground
                    ) {
                        Text(
                            text = "${page.blocks.size}",
                            style = dynamicBadgeStyle,
                            color = MaterialTheme.colorScheme.badgeContent,
                            modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = 1.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                ) {
                    AppIconButton(
                        imageVector = Icons.Default.Edit,
                        onClick = { viewModel.canvasEditor.startRenameView(page) },
                        tier = AppIconButtonTier.MICRO,
                        tooltip = stringResource(Res.string.view_row_rename_tip),
                        tint = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )

                    if (canDelete) {
                        var isDeleteHovered by remember { mutableStateOf(false) }
                        AppIconButton(
                            imageVector = Icons.Default.DeleteOutline,
                            onClick = { viewModel.pageManager.requestDeleteView(page) },
                            tier = AppIconButtonTier.MICRO,
                            tooltip = stringResource(Res.string.view_row_delete_tip),
                            tint = if (isDeleteHovered) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.9f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier.pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        when (event.type) {
                                            PointerEventType.Enter -> isDeleteHovered = true
                                            PointerEventType.Exit -> isDeleteHovered = false
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
        }

        // 统一右键 (PC) / 长按 (移动端) 上下文菜单
        AppMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
            tier = AppMenuTier.COMPACT
        ) {
            AppMenuItemRow(
                title = stringResource(Res.string.view_menu_switch),
                icon = Icons.Default.Layers,
                onClick = {
                    showContextMenu = false
                    viewModel.pageManager.selectView(page.id)
                }
            )
            AppMenuItemRow(
                title = stringResource(Res.string.view_menu_rename),
                icon = Icons.Default.Edit,
                onClick = {
                    showContextMenu = false
                    viewModel.canvasEditor.startRenameView(page)
                }
            )
            AppMenuItemRow(
                title = stringResource(Res.string.view_menu_duplicate),
                icon = Icons.Default.ContentCopy,
                onClick = {
                    showContextMenu = false
                    viewModel.pageManager.duplicateView(page, templateRepo)
                }
            )
            AppMenuItemRow(
                title = stringResource(Res.string.view_menu_insert_instance),
                icon = Icons.Default.AddBox,
                onClick = {
                    showContextMenu = false
                    viewModel.canvasEditor.insertPageInstance(page.id, templateRepo)
                }
            )
            AppMenuItemRow(
                title = stringResource(Res.string.view_menu_open_folder),
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = {
                    showContextMenu = false
                    viewModel.pageManager.revealPageInExplorer(page.id)
                }
            )
            if (canDelete) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = spacing.extraSmall, horizontal = spacing.small),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                AppMenuItemRow(
                    title = stringResource(Res.string.view_menu_delete),
                    icon = Icons.Default.DeleteOutline,
                    iconTint = MaterialTheme.colorScheme.destructiveContent,
                    textColor = MaterialTheme.colorScheme.destructiveContent,
                    onClick = {
                        showContextMenu = false
                        viewModel.pageManager.requestDeleteView(page)
                    }
                )
            }
        }
    }
}
