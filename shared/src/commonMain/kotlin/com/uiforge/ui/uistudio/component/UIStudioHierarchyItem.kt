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
import androidx.compose.material.icons.automirrored.filled.ArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.uiforge.extend.rememberClipboardAction
import com.uiforge.getCurrentTimeMillis
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.model.ui.BlockProperties
import com.uiforge.model.ui.DropPosition
import com.uiforge.model.ui.UIStudioBlock
import com.uiforge.model.ui.UIBlockType
import com.uiforge.ui.component.getIcon
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.ui.uistudio.UIStudioViewModel
import com.uiforge.utils.readLocalFileBytes
import com.uiforge.utils.toImageBitmap
import com.uiforge.utils.toShortHash

/**
 * UI Studio 单个组件/图层树节点行项组件 (Hierarchy Item)。
 *
 * 遵循一文件一 Composable 铁律。
 * 支持树形缩进、选中高亮、可见性眼睛切换、锁定切换、拖拽手柄以及解耦的专业右键/更多菜单操作。
 *
 * @param block 当前图层组件
 * @param depth 嵌套缩进深度 (0 为根级)
 * @param isAncestorHidden 祖先节点是否处于隐藏变暗状态
 * @param viewModel UI Studio 核心 ViewModel
 * @param templateRepo 模板工程仓储
 * @param parentBlock 直接父级组件 (用于嵌套判定与移出操作)
 * @param draggedBlockId 正在被拖拽的图层 ID
 * @param hoveredBlockId 拖拽悬浮命中的目标图层 ID
 * @param dropPosition 拖拽插入相对位置 (BEFORE / AFTER / INSIDE)
 * @param onPositioned 位置坐标回调
 * @param assetPathResolver 哈希→素材相对路径解析器（素材库唯一账本）
 * @param modifier 外部修饰符
 */
@Composable
fun UIStudioHierarchyItem(
    block: UIStudioBlock,
    depth: Int,
    isAncestorHidden: Boolean,
    viewModel: UIStudioViewModel,
    templateRepo: TemplateRepository,
    parentBlock: UIStudioBlock? = null,
    draggedBlockId: String? = null,
    hoveredBlockId: String? = null,
    dropPosition: DropPosition = DropPosition.INSIDE,
    onPositioned: (String, Rect) -> Unit = { _, _ -> },
    onStartDrag: (String, Offset) -> Unit = { _, _ -> },
    onDrag: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    assetPathResolver: (String?) -> String? = { null },
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val dynamicBodyStyle = if (spacing.isCompact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium
    val dynamicMenuStyle = if (spacing.isCompact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge
    val state = viewModel.state
    val copy = rememberClipboardAction()
    val isSelected = state.selectedBlockId == block.id
    var showContextMenu by remember { mutableStateOf(false) }
    val hasChildren = block.children.isNotEmpty()
    val isContainer = block.type == UIBlockType.COMPONENT || block.type == UIBlockType.LIST || hasChildren || block.targetPageId != null
    val isEffectiveHidden = isAncestorHidden || !block.isVisible
    val isDragged = draggedBlockId == block.id
    val isHovered = hoveredBlockId == block.id
    val hasParent = parentBlock != null || block.parent != null

    // 真实图片缩略图异步加载（哈希引用模型：素材库按 assetHash 唯一解析路径）
    val assetItem = remember(block.id, block.assetHash, state.assetLibrary.items) {
        state.assetLibrary.items.find { (block.assetHash != null && it.hash == block.assetHash) || it.name == block.id }
    }
    val effectivePath = assetPathResolver(block.assetHash) ?: assetItem?.relativePath

    var bitmap by remember(effectivePath, block.id) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(effectivePath, block.id) {
        if (!effectivePath.isNullOrBlank()) {
            withContext(Dispatchers.Default) {
                val bytes = readLocalFileBytes(effectivePath)
                if (bytes != null) {
                    bitmap = bytes.toImageBitmap()
                } else {
                    bitmap = null
                }
            }
        } else {
            bitmap = null
        }
    }

    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val contentAlpha = when {
        isDragged -> 0.3f
        isEffectiveHidden -> 0.4f
        else -> 1.0f
    }

    Column(modifier = modifier.fillMaxWidth()) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val hostWidth = maxWidth
            val minMenuWidth = maxOf(190.dp, hostWidth * 0.85f)
            val maxMenuWidth = maxOf(250.dp, hostWidth)

            val itemBorder = when {
                isHovered && dropPosition == DropPosition.INSIDE -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.selectedBorder)
                isSelected -> BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder)
                else -> null
            }

            Surface(
                color = when {
                    isHovered && dropPosition == DropPosition.INSIDE -> MaterialTheme.colorScheme.selectedBackground.copy(alpha = 0.5f)
                    isSelected -> MaterialTheme.colorScheme.selectedBackground
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(6.dp),
                border = itemBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.dp)
                    .onGloballyPositioned { coordinates ->
                        rowCoordinates = coordinates
                        onPositioned(block.id, coordinates.boundsInWindow())
                    }
                    // 1. 鼠标右键菜单 (PointerEventPass.Initial 优先快速捕获)
                    .pointerInput(block.id) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                    showContextMenu = true
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    }
                    // 2. 整行整块即刻拖拽与单击/双击融合手势 (无需对准细小手柄或长按，任意位置按下移动 >6px 即拖动)
                    .pointerInput(block.id, hasChildren, block.type, block.targetPageId) {
                        var lastClickTime = 0L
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
                                    val windowPos = rowCoordinates?.localToWindow(change.position) ?: change.position
                                    onStartDrag(block.id, windowPos)
                                }
                                if (isDragging) {
                                    change.consume()
                                    val windowPos = rowCoordinates?.localToWindow(change.position) ?: change.position
                                    onDrag(windowPos)
                                }
                            }

                            if (isDragging) {
                                onDragEnd()
                            } else if (totalDistance <= 6f) {
                                val currentTime = getCurrentTimeMillis()
                                if (currentTime - lastClickTime < 300L) {
                                    // 双击打开绑定的独立页面 (targetPageId) 或 LIST 组件配置的子项单页 (defaultItem)
                                    val listDefaultItem = if (block.type == UIBlockType.LIST) {
                                        (block.properties as? BlockProperties.ListProperties)?.defaultItem?.takeIf { it.isNotBlank() }
                                    } else null
                                    val refPageId = block.targetPageId?.takeIf { it.isNotBlank() } ?: listDefaultItem
                                    if (refPageId != null && state.project?.studioPages?.any { it.id == refPageId } == true) {
                                        viewModel.pageManager.openContainerTab(block.id)
                                    }
                                    lastClickTime = 0L
                                } else {
                                    lastClickTime = currentTime
                                    viewModel.canvasEditor.selectBlock(block.id)
                                }
                            }
                        }
                    }
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // BEFORE 拖拽插入提示指示线
                    if (isHovered && dropPosition == DropPosition.BEFORE) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(MaterialTheme.colorScheme.selectedBorder)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (depth * 14 + 4).dp, end = 4.dp, top = 3.dp, bottom = 3.dp)
                            .clickable {
                                viewModel.canvasEditor.selectBlock(block.id)
                            }
                            .semantics {
                                onClick {
                                    viewModel.canvasEditor.selectBlock(block.id)
                                    true
                                }
                            }
                    ) {
                        // 图层真实图片缩略图 (若无图片则优雅回退为类型图标)
                        if (bitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .border(
                                        BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                        RoundedCornerShape(3.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = bitmap!!,
                                    contentDescription = block.id,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(1.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = block.type.getIcon(),
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = contentAlpha),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // 组件名称
                        Text(
                            text = block.id,
                            style = dynamicBodyStyle.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        // 锁定开关
                        IconButton(
                            onClick = { viewModel.canvasEditor.toggleBlockLock(block.id, templateRepo) },
                            modifier = Modifier
                                .size(20.dp)
                                .tip(if (block.isLocked) "解除锁定" else "锁定组件 (禁止画布移动)")
                        ) {
                            Icon(
                                imageVector = if (block.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "锁定",
                                tint = if (block.isLocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        // 眼睛可见性开关
                        IconButton(
                            onClick = { viewModel.canvasEditor.toggleBlockVisibility(block.id, templateRepo) },
                            modifier = Modifier
                                .size(20.dp)
                                .tip(if (block.isVisible) "隐藏组件" else "显示组件")
                        ) {
                            Icon(
                                imageVector = if (block.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "可见性",
                                tint = if (block.isVisible) MaterialTheme.colorScheme.outline.copy(alpha = 0.6f) else MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                modifier = Modifier.size(13.dp)
                            )
                        }

                        // 更多操作按钮 (解耦移动端手势冲突)
                        IconButton(
                            onClick = { showContextMenu = true },
                            modifier = Modifier
                                .size(20.dp)
                                .tip("更多操作")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "更多",
                                tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // AFTER 拖拽插入提示指示线
                    if (isHovered && dropPosition == DropPosition.AFTER) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(MaterialTheme.colorScheme.selectedBorder)
                        )
                    }
                }
            }

            // 右键 / 更多操作上下文菜单 (纯中文)
            DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false },
                modifier = Modifier
                    .widthIn(min = minMenuWidth, max = maxMenuWidth)
                    .shadow(elevation = 10.dp, shape = RoundedCornerShape(10.dp))
                    .border(
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        RoundedCornerShape(10.dp)
                    )
                    .background(
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        RoundedCornerShape(10.dp)
                    )
            ) {
                DropdownMenuItem(
                    text = { Text("上移一层", style = dynamicMenuStyle) },
                    leadingIcon = { Icon(Icons.Default.KeyboardArrowUp, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                    onClick = {
                        viewModel.canvasEditor.moveBlockUp(block.id, templateRepo)
                        showContextMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("下移一层", style = dynamicMenuStyle) },
                    leadingIcon = { Icon(Icons.Default.KeyboardArrowDown, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                    onClick = {
                        viewModel.canvasEditor.moveBlockDown(block.id, templateRepo)
                        showContextMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("置于顶层", style = dynamicMenuStyle) },
                    leadingIcon = { Icon(Icons.Default.VerticalAlignTop, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                    onClick = {
                        viewModel.canvasEditor.bringBlockToFront(block.id, templateRepo)
                        showContextMenu = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("置于底层", style = dynamicMenuStyle) },
                    leadingIcon = { Icon(Icons.Default.VerticalAlignBottom, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                    onClick = {
                        viewModel.canvasEditor.sendBlockToBack(block.id, templateRepo)
                        showContextMenu = false
                    }
                )

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = spacing.extraSmall, horizontal = spacing.small),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                // 锁定/解锁组件
                DropdownMenuItem(
                    text = { Text(if (block.isLocked) "解除锁定" else "锁定组件", style = dynamicMenuStyle) },
                    leadingIcon = {
                        Icon(
                            if (block.isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                            null,
                            modifier = Modifier.size(spacing.iconCompactSize)
                        )
                    },
                    onClick = {
                        viewModel.canvasEditor.toggleBlockLock(block.id, templateRepo)
                        showContextMenu = false
                    }
                )

                // 容器或列表操作：绑定了独立页面或有效子项单页时允许打开对应视图
                val listDefaultItem = if (block.type == UIBlockType.LIST) {
                    (block.properties as? BlockProperties.ListProperties)?.defaultItem?.takeIf { it.isNotBlank() }
                } else null
                val openablePageId = block.targetPageId?.takeIf { it.isNotBlank() } ?: listDefaultItem
                if (openablePageId != null && state.project?.studioPages?.any { it.id == openablePageId } == true) {
                    DropdownMenuItem(
                        text = { Text(if (block.type == UIBlockType.LIST) "打开子项单页 ($openablePageId)" else "打开独立页面视图", style = dynamicMenuStyle) },
                        leadingIcon = { Icon(Icons.Default.Layers, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                        onClick = {
                            viewModel.pageManager.openContainerTab(block.id)
                            showContextMenu = false
                        }
                    )
                }

                if (isContainer && block.targetPageId.isNullOrBlank()) {
                    DropdownMenuItem(
                        text = { Text("解散父容器", style = dynamicMenuStyle) },
                        leadingIcon = { Icon(Icons.Default.LayersClear, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                        onClick = {
                            viewModel.canvasEditor.ungroupContainer(block.id, templateRepo)
                            showContextMenu = false
                        }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = spacing.extraSmall, horizontal = spacing.small),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                if (!block.assetHash.isNullOrBlank()) {
                    val shortHash = block.assetHash.toShortHash()
                    DropdownMenuItem(
                        text = { Text("复制资源哈希 (Hash)", style = dynamicMenuStyle) },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                        onClick = {
                            copy(shortHash, "已复制资源哈希: $shortHash")
                            showContextMenu = false
                        }
                    )
                }

                DropdownMenuItem(
                    text = { Text("复制图元 ID", style = dynamicMenuStyle) },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                    onClick = {
                        copy(block.id, "已复制图元 ID: ${block.id}")
                        showContextMenu = false
                    }
                )

                DropdownMenuItem(
                    text = { Text("重命名", style = dynamicMenuStyle) },
                    leadingIcon = { Icon(Icons.Default.Edit, null, modifier = Modifier.size(spacing.iconCompactSize)) },
                    onClick = {
                        viewModel.canvasEditor.startRenameBlock(block.id)
                        showContextMenu = false
                    }
                )

                DropdownMenuItem(
                    text = { Text("删除组件", style = dynamicMenuStyle, color = MaterialTheme.colorScheme.error) },
                    leadingIcon = { Icon(Icons.Default.DeleteOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(spacing.iconCompactSize)) },
                    onClick = {
                        viewModel.canvasEditor.requestDeleteBlock(block.id, templateRepo)
                        showContextMenu = false
                    }
                )
            }
        }
    }
}
