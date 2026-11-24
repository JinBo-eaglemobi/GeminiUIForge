package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.uiforge.data.TemplateFile
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.extend.rememberClipboardAction
import com.uiforge.utils.toShortHash
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.ui.uistudio.UIStudioViewModel
import com.uiforge.ui.uistudio.model.UIAssetItem
import com.uiforge.utils.readLocalFileBytes
import com.uiforge.utils.toImageBitmap

/**
 * UI Studio 素材树叶子节点单项组件（带微缩图、尺寸药丸、拖拽手柄、PC 鼠标右键与移动端更多操作菜单）。
 *
 * @param item 素材项元数据
 * @param isSelected 当前是否被选中
 * @param indentPadding 层级缩进宽度
 * @param viewModel UI Studio 核心 ViewModel
 * @param templateRepo 模板工程仓储
 * @param onRename 重命名触发回调
 * @param onDelete 删除触发回调
 * @param onDragHover 拖拽经过全局坐标回调
 * @param onDragEnd 拖拽结束回调
 * @param modifier 外部修饰符
 */
@Composable
fun UIStudioAssetTreeLeafItem(
    item: UIAssetItem,
    isSelected: Boolean,
    indentPadding: Dp,
    viewModel: UIStudioViewModel,
    templateRepo: TemplateRepository,
    onRename: (UIAssetItem) -> Unit,
    onDelete: (UIAssetItem) -> Unit,
    onSelect: ((isCtrlOrCmd: Boolean, isShift: Boolean) -> Unit)? = null,
    onBatchDeleteRequested: (() -> Unit)? = null,
    allVisibleHashes: List<String> = emptyList(),
    onDragHover: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val dynamicBodyStyle = if (spacing.isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    val state = viewModel.state
    val copy = rememberClipboardAction()
    val coroutineScope = rememberCoroutineScope()
    var bitmap by remember(item.relativePath, item.updatedAt) { mutableStateOf<ImageBitmap?>(null) }
    var showContextMenu by remember { mutableStateOf(false) }
    var showMoveFolderDialog by remember { mutableStateOf(false) }
    var showBatchMoveFolderDialog by remember { mutableStateOf(false) }
    var rowCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val isBeingDragged = state.draggedAssetHash == item.hash

    LaunchedEffect(item.relativePath, item.updatedAt) {
        withContext(Dispatchers.Default) {
            val bytes = readLocalFileBytes(item.relativePath)
                ?: try {
                    TemplateFile(item.relativePath).readBytes()
                } catch (_: Exception) {
                    null
                }
            if (bytes != null && bytes.isNotEmpty()) {
                bitmap = bytes.toImageBitmap()
            } else {
                bitmap = null
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val minMenuWidth = maxOf(220.dp, maxWidth)
        val maxMenuWidth = maxOf(280.dp, maxWidth)

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (isSelected) MaterialTheme.colorScheme.selectedBackground else MaterialTheme.colorScheme.surface,
            border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder) else null,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = indentPadding, end = 4.dp, top = 1.dp, bottom = 1.dp)
                .clip(RoundedCornerShape(6.dp))
                .alpha(if (isBeingDragged) 0.4f else 1.0f)
                .onGloballyPositioned { rowCoords = it }
                // 1. 鼠标右键菜单 (PointerEventPass.Initial 优先快速捕获)
                .pointerInput(item.hash) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                // 若当前右击的项不在已选中集合中，则将选中态重置为该单项；若已在多选集合中，则保留多选状态
                                if (!state.selectedAssetHashes.contains(item.hash)) {
                                    viewModel.assetLibrary.selectAsset(item.hash, isCtrlOrCmd = false, isShift = false)
                                }
                                showContextMenu = true
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
                // 2. 整行整块即刻拖拽与单击融合手势 (无需对准细小手柄或长按，任意位置按下移动 >6px 即拖动)
                .pointerInput(item.hash) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (!down.pressed) return@awaitEachGesture
                        if (currentEvent.buttons.isSecondaryPressed) return@awaitEachGesture

                        val isCtrl = currentEvent.keyboardModifiers.isCtrlPressed || currentEvent.keyboardModifiers.isMetaPressed
                        val isShift = currentEvent.keyboardModifiers.isShiftPressed

                        var isDragging = false
                        var totalDistance = 0f

                        drag(down.id) { change ->
                            val dragAmount = change.positionChange()
                            totalDistance += dragAmount.getDistance()
                            if (!isDragging && totalDistance > 6f) {
                                isDragging = true
                                viewModel.assetLibrary.setDraggedAssetHash(item.hash)
                            }
                            if (isDragging) {
                                rowCoords?.localToWindow(change.position)?.let { winPos ->
                                    onDragHover(winPos)
                                    viewModel.viewport.updateDragCursorPosition(winPos)
                                }
                                change.consume()
                            }
                        }

                        if (isDragging) {
                            viewModel.viewport.updateDragCursorPosition(null)
                            onDragEnd()
                        } else if (totalDistance <= 6f) {
                            if (onSelect != null) {
                                onSelect(isCtrl, isShift)
                            } else {
                                viewModel.assetLibrary.selectAsset(item.hash, isCtrl, isShift)
                            }
                        }
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .semantics {
                        onClick {
                            viewModel.assetLibrary.selectAsset(item.hash)
                            true
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 微缩图容器
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val isMatting = state.isMattingAsset && state.mattingAssetHash == item.hash
                    if (bitmap != null && !isMatting) {
                        Image(
                            bitmap = bitmap!!,
                            contentDescription = item.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } else if (isMatting) {
                        CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 1.5.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 素材名称（宽高移至右下侧独立预览面板展示）
                Text(
                    text = item.name,
                    style = dynamicBodyStyle.copy(fontWeight = FontWeight.Normal),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )

                // 右侧更多操作图标（触控端与移动端便捷入口）
                IconButton(
                    onClick = { showContextMenu = true },
                    modifier = Modifier
                        .size(20.dp)
                        .tip("更多操作")
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "更多",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        // 丰富的右键 (PC) / 长按 (移动端) 上下文菜单，自适应宽度 + 明确悬浮立体质感
        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false },
            modifier = Modifier
                .widthIn(min = minMenuWidth, max = maxMenuWidth)
                .shadow(elevation = 10.dp, shape = RoundedCornerShape(10.dp))
                .border(
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(10.dp)
                )
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(10.dp))
                .padding(vertical = 4.dp)
        ) {
            val isMultiSelected = state.selectedAssetHashes.size > 1 && state.selectedAssetHashes.contains(item.hash)

            if (isMultiSelected) {
                // === 多选专属上下文菜单 ===
                // 1. 顶部多选状态提示
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "已选择 ${state.selectedAssetHashes.size} 项素材",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Collections,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {},
                    enabled = false
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                // 2. 批量彻底删除 (点击弹出二次确认)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "批量彻底删除 (${state.selectedAssetHashes.size})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onBatchDeleteRequested?.invoke()
                    }
                )
                // 3. 批量移动至文件夹...
                DropdownMenuItem(
                    text = { Text("批量移动至文件夹...", style = MaterialTheme.typography.bodySmall, maxLines = 1) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DriveFileMove,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        showBatchMoveFolderDialog = true
                    }
                )
                // 4. 全选所有素材
                DropdownMenuItem(
                    text = { Text("全选所有素材", style = MaterialTheme.typography.bodySmall, maxLines = 1) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.SelectAll,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        viewModel.assetLibrary.selectAllAssets(allVisibleHashes)
                    }
                )
                // 5. 取消多选
                DropdownMenuItem(
                    text = { Text("取消多选", style = MaterialTheme.typography.bodySmall, maxLines = 1) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        viewModel.assetLibrary.clearAssetSelection()
                    }
                )
            } else {
                // === 单项专属常规上下文菜单 ===
                DropdownMenuItem(
                    text = { Text("一键去除背景 (生成透明图)", style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showContextMenu = false
                        viewModel.assetLibrary.removeAssetBackground(item.hash)
                    }
                )
                DropdownMenuItem(
                    text = { Text("添加到当前视图画布", style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showContextMenu = false
                        viewModel.assetLibrary.addAssetToCanvas(item, repo = templateRepo)
                    }
                )
                DropdownMenuItem(
                    text = { Text("重命名素材", style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showContextMenu = false
                        onRename(item)
                    }
                )
                DropdownMenuItem(
                    text = { Text("在系统资源管理器中显示", style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showContextMenu = false
                        viewModel.assetLibrary.revealAssetInExplorer(item)
                    }
                )
                DropdownMenuItem(
                    text = { Text("移动至文件夹...", style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showContextMenu = false
                        showMoveFolderDialog = true
                    }
                )
                DropdownMenuItem(
                    text = { Text("复制文件路径", style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showContextMenu = false
                        copy(item.relativePath, "已复制素材路径: ${item.relativePath}")
                    }
                )
                DropdownMenuItem(
                    text = { Text("复制资源哈希 (Hash)", style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showContextMenu = false
                        val hash = item.hash?.toShortHash()
                        if (!hash.isNullOrBlank()) {
                            copy(hash, "已复制资源哈希: $hash")
                        } else {
                            coroutineScope.launch {
                                val computed = viewModel.assetLibrary.getOrComputeAssetHash(item)?.toShortHash()
                                if (!computed.isNullOrBlank()) {
                                    copy(computed, "已复制资源哈希: $computed")
                                } else {
                                    com.uiforge.utils.Toast.show("暂无可用哈希码", com.uiforge.ui.component.ToastType.INFO)
                                }
                            }
                        }
                    }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                )
                DropdownMenuItem(
                    text = { Text("删除素材", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false) },
                    leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        showContextMenu = false
                        onDelete(item)
                    }
                )
            }
        }
    }

    // 移动素材至文件夹弹窗
    if (showMoveFolderDialog) {
        AlertDialog(
            onDismissRequest = { showMoveFolderDialog = false },
            title = {
                Text(
                    text = "移动素材至文件夹",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val folders = state.assetLibrary.folders
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "请选择目标文件夹：",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // 根目录选项
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (item.folderId == null) MaterialTheme.colorScheme.selectedBackground else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = if (item.folderId == null) BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.assetLibrary.moveAssetToFolder(item.hash, null, templateRepo)
                                showMoveFolderDialog = false
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "根目录 (无文件夹)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (item.folderId == null) {
                                Text(
                                    text = "当前位置",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // 各个文件夹选项
                    folders.forEach { folder ->
                        val isCurrent = item.folderId == folder.id
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.selectedBackground else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = if (isCurrent) BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.assetLibrary.moveAssetToFolder(item.hash, folder.id, templateRepo)
                                    showMoveFolderDialog = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "当前位置",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveFolderDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    // 批量移动多选素材至文件夹弹窗
    if (showBatchMoveFolderDialog) {
        AlertDialog(
            onDismissRequest = { showBatchMoveFolderDialog = false },
            title = {
                Text(
                    text = "批量移动 ${state.selectedAssetHashes.size} 项素材至文件夹",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                val folders = state.assetLibrary.folders
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "请选择目标文件夹：",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // 根目录选项
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.assetLibrary.moveAssetsToFolder(state.selectedAssetHashes, null, templateRepo)
                                showBatchMoveFolderDialog = false
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "根目录 (无文件夹)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 各个文件夹选项
                    folders.forEach { folder ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.assetLibrary.moveAssetsToFolder(state.selectedAssetHashes, folder.id, templateRepo)
                                    showBatchMoveFolderDialog = false
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Default.Folder, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = folder.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBatchMoveFolderDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}
