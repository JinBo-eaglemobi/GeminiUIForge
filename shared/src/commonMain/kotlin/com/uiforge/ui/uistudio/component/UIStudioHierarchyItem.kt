package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.uiforge.extend.rememberClipboardAction
import com.uiforge.getCurrentTimeMillis
import com.uiforge.data.repository.TemplateRepository
import com.uiforge.model.ui.BlockProperties
import com.uiforge.model.ui.DropPosition
import com.uiforge.model.ui.UIStudioBlock
import com.uiforge.model.ui.UIBlockType
import com.uiforge.ui.component.AppMenu
import com.uiforge.ui.component.AppMenuItemRow
import com.uiforge.ui.component.AppMenuSectionHeader
import com.uiforge.ui.component.AppMenuTier
import com.uiforge.ui.component.AppSubMenu
import com.uiforge.ui.component.CursorMenuAnchor
import com.uiforge.ui.component.getDisplayNameRes
import com.uiforge.ui.component.getIcon
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.ui.uistudio.UIStudioViewModel
import com.uiforge.ui.uistudio.dialog.ReplaceBlockDialog
import com.uiforge.utils.toShortHash
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*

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
@OptIn(ExperimentalComposeUiApi::class)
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
    val state = viewModel.state
    val copy = rememberClipboardAction()
    val density = LocalDensity.current
    val isSelected = state.selectedBlockId == block.id
    var showContextMenu by remember { mutableStateOf(false) }
    var showReplaceDialog by remember { mutableStateOf(false) }
    var menuAnchorOffset by remember { mutableStateOf(Offset.Zero) }
    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var moreBtnCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val hasChildren = block.children.isNotEmpty()
    val isContainer = block.type == UIBlockType.COMPONENT || block.type == UIBlockType.LIST || hasChildren || block.targetPageId != null
    val isEffectiveHidden = isAncestorHidden || !block.isVisible
    val isDragged = draggedBlockId == block.id
    val isHovered = hoveredBlockId == block.id
    val canConvertOrReplace = state.activeContainerId == null &&
        block.parent == null &&
        block.targetPageId.isNullOrBlank()

    var rowCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val contentAlpha = when {
        isDragged -> 0.3f
        isEffectiveHidden -> 0.4f
        else -> 1.0f
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().onGloballyPositioned { containerCoords = it }) {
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
                                    val localPos = event.changes.firstOrNull()?.position ?: Offset.Zero
                                    val boxC = containerCoords
                                    val rowC = rowCoordinates
                                    menuAnchorOffset = if (boxC != null && boxC.isAttached && rowC != null && rowC.isAttached) {
                                        boxC.localPositionOf(rowC, localPos)
                                    } else {
                                        localPos
                                    }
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
                        // 统一显示组件类型图标，确保 IMAGE 与 LOADER 等类型在图层树中一目了然
                        Icon(
                            imageVector = block.type.getIcon(),
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = contentAlpha),
                            modifier = Modifier.size(16.dp)
                        )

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
                            onClick = {
                                val boxC = containerCoords
                                val btnC = moreBtnCoords
                                menuAnchorOffset = if (boxC != null && boxC.isAttached && btnC != null && btnC.isAttached) {
                                    boxC.localPositionOf(btnC, Offset(0f, btnC.size.height.toFloat()))
                                } else {
                                    Offset.Zero
                                }
                                showContextMenu = true
                            },
                            modifier = Modifier
                                .size(20.dp)
                                .onGloballyPositioned { moreBtnCoords = it }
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
            CursorMenuAnchor(anchorOffset = menuAnchorOffset) {
                AppMenu(
                    expanded = showContextMenu,
                    onDismissRequest = {
                        showContextMenu = false
                    },
                    tier = AppMenuTier.COMPACT,
                    offset = DpOffset(0.dp, 0.dp)
                ) {
                    AppMenuItemRow(
                        title = "上移一层",
                        icon = Icons.Default.KeyboardArrowUp,
                        onClick = {
                            viewModel.canvasEditor.moveBlockUp(block.id, templateRepo)
                            showContextMenu = false
                        }
                    )
                    AppMenuItemRow(
                        title = "下移一层",
                        icon = Icons.Default.KeyboardArrowDown,
                        onClick = {
                            viewModel.canvasEditor.moveBlockDown(block.id, templateRepo)
                            showContextMenu = false
                        }
                    )
                    AppMenuItemRow(
                        title = "置于顶层",
                        icon = Icons.Default.VerticalAlignTop,
                        onClick = {
                            viewModel.canvasEditor.bringBlockToFront(block.id, templateRepo)
                            showContextMenu = false
                        }
                    )
                    AppMenuItemRow(
                        title = "置于底层",
                        icon = Icons.Default.VerticalAlignBottom,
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
                    AppMenuItemRow(
                        title = if (block.isLocked) "解除锁定" else "锁定组件",
                        icon = if (block.isLocked) Icons.Default.LockOpen else Icons.Default.Lock,
                        onClick = {
                            viewModel.canvasEditor.toggleBlockLock(block.id, templateRepo)
                            showContextMenu = false
                        }
                    )

                    // 转换成组件（封装为独立 panel 子组件）
                    if (canConvertOrReplace) {
                        AppMenuItemRow(
                            title = stringResource(Res.string.hierarchy_menu_convert_to_component),
                            icon = Icons.Default.Widgets,
                            onClick = {
                                viewModel.canvasEditor.convertBlockToComponent(block.id, templateRepo)
                                showContextMenu = false
                            }
                        )
                    }

                    // 替换菜单项（点击打开「替换」搜索选择弹窗，支持工程页面、素材库切片与内置模块）
                    AppMenuItemRow(
                        title = stringResource(Res.string.hierarchy_menu_replace_with_page),
                        icon = Icons.Default.SwapHoriz,
                        onClick = {
                            showContextMenu = false
                            showReplaceDialog = true
                        }
                    )

                    // 容器或列表操作：绑定了独立页面或有效子项单页时允许打开对应视图
                    val listDefaultItem = if (block.type == UIBlockType.LIST) {
                        (block.properties as? BlockProperties.ListProperties)?.defaultItem?.takeIf { it.isNotBlank() }
                    } else null
                    val openablePageId = block.targetPageId?.takeIf { it.isNotBlank() } ?: listDefaultItem
                    if (openablePageId != null && state.project?.studioPages?.any { it.id == openablePageId } == true) {
                        AppMenuItemRow(
                            title = if (block.type == UIBlockType.LIST) "打开子项单页 ($openablePageId)" else "打开独立页面视图",
                            icon = Icons.Default.Layers,
                            onClick = {
                                viewModel.pageManager.openContainerTab(block.id)
                                showContextMenu = false
                            }
                        )
                    }

                    if (isContainer && block.targetPageId.isNullOrBlank()) {
                        AppMenuItemRow(
                            title = "解散父容器",
                            icon = Icons.Default.LayersClear,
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
                        AppMenuItemRow(
                            title = "复制资源哈希 (Hash)",
                            icon = Icons.Default.ContentCopy,
                            onClick = {
                                copy(shortHash, "已复制资源哈希: $shortHash")
                                showContextMenu = false
                            }
                        )
                    }

                    AppMenuItemRow(
                        title = "复制图元 ID",
                        icon = Icons.Default.ContentCopy,
                        onClick = {
                            copy(block.id, "已复制图元 ID: ${block.id}")
                            showContextMenu = false
                        }
                    )

                    AppMenuItemRow(
                        title = "重命名",
                        icon = Icons.Default.Edit,
                        onClick = {
                            viewModel.canvasEditor.startRenameBlock(block.id)
                            showContextMenu = false
                        }
                    )

                    AppMenuItemRow(
                        title = "删除组件",
                        icon = Icons.Default.DeleteOutline,
                        iconTint = MaterialTheme.colorScheme.error,
                        textColor = MaterialTheme.colorScheme.error,
                        onClick = {
                            viewModel.canvasEditor.requestDeleteBlock(block.id, templateRepo)
                            showContextMenu = false
                        }
                    )
                }
            }
        }
    }

    if (showReplaceDialog) {
        ReplaceBlockDialog(
            block = block,
            pages = state.project?.studioPages.orEmpty(),
            currentViewId = state.currentViewId,
            assets = state.assetLibrary.items,
            onSelectPage = { targetPage ->
                viewModel.canvasEditor.replaceBlockWithPage(block.id, targetPage.id, templateRepo)
                showReplaceDialog = false
            },
            onSelectAsset = { asset ->
                viewModel.canvasEditor.replaceBlockWithAsset(block.id, asset.hash, templateRepo)
                showReplaceDialog = false
            },
            onSelectBuiltInType = { targetType ->
                viewModel.canvasEditor.replaceBlockWithBuiltInType(block.id, targetType, templateRepo)
                showReplaceDialog = false
            },
            onDismiss = { showReplaceDialog = false }
        )
    }
}
