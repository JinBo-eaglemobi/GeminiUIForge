package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.ui.common.VerticalScrollbarAdapter
import com.uiforge.ui.component.LocalAppFocusCoordinator
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.badgeBackground
import com.uiforge.ui.theme.badgeContent
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.ui.uistudio.UIStudioViewModel
import com.uiforge.ui.uistudio.model.UIStudioFocusArea
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*

/**
 * UI Studio 左上侧视图界面管理面板
 *
 * 支持：
 * 1. 「+ 新建」分层菜单：新建空白页面 / 新建视图文件夹 / 添加内置模板（二级菜单：init_layout、common）；
 * 2. 树状逻辑文件夹管理（展开/折叠、嵌套子文件夹、重命名、删除并安全移出视图）；
 * 3. 视图自由拖拽至文件夹或根目录（磁盘上仍保持平级同目录存储，全局查重防冲突）。
 */
@Composable
fun UIStudioViewsPanel(
    viewModel: UIStudioViewModel,
    templateRepo: TemplateRepository,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val state = viewModel.state
    val allPages = state.project?.studioPages ?: emptyList()
    val allFolders = state.project?.studioViewFolders ?: emptyList()

    val folderBoundsMap = remember { mutableStateMapOf<String, Rect>() }
    var rootDropBounds by remember { mutableStateOf<Rect?>(null) }
    var lastActiveDragId by remember { mutableStateOf<String?>(null) }
    var lastDropTargetFolderId by remember { mutableStateOf<String?>(null) }
    var isHoveringRootDrop by remember { mutableStateOf(false) }

    LaunchedEffect(state.draggedPageId, state.dragCursorPosition) {
        val currentDragId = state.draggedPageId
        val pos = state.dragCursorPosition
        if (currentDragId != null) {
            lastActiveDragId = currentDragId
            if (pos != null) {
                val matchedFolder = folderBoundsMap.entries.firstOrNull { it.value.contains(pos) }?.key
                if (matchedFolder != null) {
                    lastDropTargetFolderId = matchedFolder
                    isHoveringRootDrop = false
                    viewModel.pageManager.setHoveredViewFolderId(matchedFolder)
                } else if (rootDropBounds?.contains(pos) == true) {
                    lastDropTargetFolderId = null
                    isHoveringRootDrop = true
                    viewModel.pageManager.setHoveredViewFolderId(null)
                } else {
                    isHoveringRootDrop = false
                    viewModel.pageManager.setHoveredViewFolderId(null)
                }
            }
        } else if (lastActiveDragId != null) {
            val droppedPageId = lastActiveDragId!!
            val targetFolder = lastDropTargetFolderId
            val shouldMoveToRoot = isHoveringRootDrop
            lastActiveDragId = null
            lastDropTargetFolderId = null
            isHoveringRootDrop = false
            viewModel.pageManager.setHoveredViewFolderId(null)
            if (targetFolder != null) {
                viewModel.pageManager.moveViewToFolder(droppedPageId, targetFolder, templateRepo)
            } else if (shouldMoveToRoot) {
                viewModel.pageManager.moveViewToFolder(droppedPageId, null, templateRepo)
            }
        }
    }

    val treeNodes = remember(allPages, allFolders, state.viewSearchQuery, state.expandedViewFolderIds) {
        if (state.viewSearchQuery.isNotBlank()) {
            allPages
                .filter { it.id.contains(state.viewSearchQuery, ignoreCase = true) }
                .map { ViewTreeNode.PageNode(it, depth = 0) }
        } else {
            val folderIdSet = allFolders.map { it.id }.toSet()
            val result = mutableListOf<ViewTreeNode>()

            fun countRecursive(folderId: String): Int {
                val direct = allPages.count { it.folderId == folderId }
                val sub = allFolders.filter { it.parentId == folderId }.sumOf { countRecursive(it.id) }
                return direct + sub
            }

            fun appendFolderTree(parentId: String?, depth: Int) {
                allFolders.filter { it.parentId == parentId }.forEach { folder ->
                    val count = countRecursive(folder.id)
                    result.add(ViewTreeNode.FolderNode(folder, depth, count))
                    if (state.expandedViewFolderIds.contains(folder.id)) {
                        appendFolderTree(folder.id, depth + 1)
                        allPages.filter { it.folderId == folder.id }.forEach { page ->
                            result.add(ViewTreeNode.PageNode(page, depth + 1))
                        }
                    }
                }
            }

            appendFolderTree(null, 0)
            allPages.filter { it.folderId == null || !folderIdSet.contains(it.folderId) }.forEach { page ->
                result.add(ViewTreeNode.PageNode(page, depth = 0))
            }
            result
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dynamicTitleStyle = if (spacing.isCompact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium
                val dynamicChipStyle = if (spacing.isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Layers,
                        contentDescription = stringResource(Res.string.uistudio_views_title),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(spacing.iconStandardSize)
                    )
                    Spacer(modifier = Modifier.width(spacing.extraSmall))
                    Text(
                        text = stringResource(Res.string.uistudio_views_title),
                        style = dynamicTitleStyle,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(spacing.extraSmall))
                    Surface(
                        shape = RoundedCornerShape(spacing.small),
                        color = MaterialTheme.colorScheme.badgeBackground
                    ) {
                        Text(
                            text = "${allPages.size}",
                            style = dynamicChipStyle,
                            modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.inspectorFieldPaddingVertical),
                            color = MaterialTheme.colorScheme.badgeContent
                        )
                    }
                }

                UIStudioViewsNewMenu(
                    viewModel = viewModel,
                    templateRepo = templateRepo
                )
            }

            UIStudioSearchField(
                value = state.viewSearchQuery,
                onValueChange = { viewModel.pageManager.updateViewSearchQuery(it) },
                placeholder = stringResource(Res.string.uistudio_search_views_placeholder)
            )

            if (state.draggedPageId != null) {
                Surface(
                    shape = RoundedCornerShape(spacing.small),
                    color = if (isHoveringRootDrop) MaterialTheme.colorScheme.selectedBackground else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (isHoveringRootDrop) MaterialTheme.colorScheme.selectedBorder else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { rootDropBounds = it.boundsInWindow() }
                ) {
                    Text(
                        text = stringResource(Res.string.view_drop_root_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHoveringRootDrop) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                    )
                }
            } else {
                rootDropBounds = null
            }

            // 注册当前面板的非文本持焦令牌，确保空面板与列表面板点击时均不会误触发全局根容器抢焦
            val focusRequester = remember { FocusRequester() }
            val focusCoordinator = LocalAppFocusCoordinator.current
            val focusOwnerToken = remember { Any() }
            DisposableEffect(focusCoordinator) {
                onDispose {
                    if (focusCoordinator?.activeNonTextFocusOwner === focusOwnerToken) {
                        focusCoordinator.activeNonTextFocusOwner = null
                    }
                }
            }

            if (treeNodes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .focusable()
                        .onFocusChanged { focusState ->
                            // 同步空状态视图面板的持焦状态到全局协调器
                            if (focusState.isFocused) {
                                focusCoordinator?.activeNonTextFocusOwner = focusOwnerToken
                            } else if (focusCoordinator?.activeNonTextFocusOwner === focusOwnerToken) {
                                focusCoordinator.activeNonTextFocusOwner = null
                            }
                        }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                                    if (ev.type == PointerEventType.Press) {
                                        // 任意鼠标按压立即登记非文本持焦并激活面板焦点
                                        viewModel.pageManager.setFocusArea(UIStudioFocusArea.VIEWS_PANEL)
                                        focusCoordinator?.activeNonTextFocusOwner = focusOwnerToken
                                        runCatching { focusRequester.requestFocus() }
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.viewSearchQuery.isBlank()) {
                            stringResource(Res.string.uistudio_views_empty)
                        } else {
                            stringResource(Res.string.uistudio_views_no_match)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val listState = rememberLazyListState()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(end = spacing.small)
                            .focusRequester(focusRequester)
                            .focusable()
                            .onFocusChanged { focusState ->
                                // 同步视图列表面板的持焦状态到全局协调器
                                if (focusState.isFocused) {
                                    focusCoordinator?.activeNonTextFocusOwner = focusOwnerToken
                                } else if (focusCoordinator?.activeNonTextFocusOwner === focusOwnerToken) {
                                    focusCoordinator.activeNonTextFocusOwner = null
                                }
                            }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        if (ev.type == PointerEventType.Press) {
                                            // 任意鼠标按压立即登记非文本持焦并激活面板焦点
                                            viewModel.pageManager.setFocusArea(UIStudioFocusArea.VIEWS_PANEL)
                                            focusCoordinator?.activeNonTextFocusOwner = focusOwnerToken
                                            runCatching { focusRequester.requestFocus() }
                                        }
                                    }
                                }
                            }
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyDown) {
                                    when (keyEvent.key) {
                                        Key.F2 -> {
                                            val currentPage = allPages.find { it.id == state.currentViewId }
                                            if (currentPage != null) {
                                                viewModel.canvasEditor.startRenameView(currentPage)
                                                true
                                            } else false
                                        }
                                        Key.Delete -> {
                                            val currentPage = allPages.find { it.id == state.currentViewId }
                                            if (currentPage != null) {
                                                viewModel.pageManager.requestDeleteView(currentPage)
                                                true
                                            } else false
                                        }
                                        else -> false
                                    }
                                } else false
                            },
                        verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                    ) {
                        items(
                            items = treeNodes,
                            key = { node ->
                                when (node) {
                                    is ViewTreeNode.FolderNode -> "folder_${node.folder.id}"
                                    is ViewTreeNode.PageNode -> "page_${node.page.id}"
                                }
                            }
                        ) { node ->
                            when (node) {
                                is ViewTreeNode.FolderNode -> {
                                    UIStudioViewFolderRow(
                                        folder = node.folder,
                                        depth = node.depth,
                                        itemCount = node.count,
                                        isExpanded = state.expandedViewFolderIds.contains(node.folder.id),
                                        isDragHovered = state.hoveredViewFolderId == node.folder.id,
                                        onToggleExpand = { viewModel.pageManager.toggleViewFolderExpand(node.folder.id) },
                                        onNewSubFolder = { viewModel.pageManager.openNewViewFolderDialog(node.folder.id) },
                                        onRename = { viewModel.pageManager.startRenameViewFolder(node.folder) },
                                        onDelete = { viewModel.pageManager.requestDeleteViewFolder(node.folder) },
                                        onBoundsChanged = { rect -> folderBoundsMap[node.folder.id] = rect }
                                    )
                                }
                                is ViewTreeNode.PageNode -> {
                                    UIStudioViewRowItem(
                                        page = node.page,
                                        isSelected = node.page.id == state.currentViewId,
                                        canDelete = true,
                                        depth = node.depth,
                                        viewModel = viewModel,
                                        templateRepo = templateRepo
                                    )
                                }
                            }
                        }
                    }

                    VerticalScrollbarAdapter(
                        scrollState = listState,
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                    )
                }
            }
        }
    }

    UIStudioViewsPanelDialogs(
        viewModel = viewModel,
        templateRepo = templateRepo
    )
}
