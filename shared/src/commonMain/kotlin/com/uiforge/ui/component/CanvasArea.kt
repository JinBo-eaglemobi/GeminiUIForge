package com.uiforge.ui.component

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isAltPressed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.key.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import com.uiforge.utils.UiGeometryHelper
import com.uiforge.ui.dialog.ai.component.FormattedCodeViewer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.action_exit
import uiforge.composeapp.generated.resources.group_editing_indicator_prefix
import com.uiforge.ResizeHorizontalIcon
import com.uiforge.ResizeVerticalIcon
import com.uiforge.model.app.ReferenceDisplayMode
import com.uiforge.state.ProjectWorkspaceState
import com.uiforge.viewmodel.ProjectWorkspaceViewModel
import com.uiforge.model.ui.UIBlock
import com.uiforge.utils.geometry.RectTransformHelper
import com.uiforge.utils.geometry.TransformHandle
import com.uiforge.ui.theme.canvasBackground
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.utils.*
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.min

/**
 * 画布区域组件：负责渲染基础 Slots 模板及已绑定的图片。
 * 支持缩放、平移、模块选中、拖拽以及参考图对比等核心交互功能。
 *
 * @param state 项目工作区状态
 * @param viewModel 项目工作区视图模型
 * @param modifier 外部修饰符
 */
@Composable
fun CanvasArea(
    state: ProjectWorkspaceState,
    viewModel: ProjectWorkspaceViewModel,
    modifier: Modifier = Modifier
) {
    val pageWidth = state.currentPage?.width ?: 1080f
    val pageHeight = state.currentPage?.height ?: 1920f
    val blocks = state.currentPage?.blocks ?: emptyList()
    val editingGroupId = state.editingGroupId
    val referenceMode = state.referenceMode
    val referenceUri = state.referenceImageUri?.getAbsolutePath()
    val referenceOpacity = state.referenceOpacity
    val isVisualMode = state.isVisualMode
    val isHideOutlines = state.isHideOutlines
    val stageBackgroundColor = state.stageBackgroundColor
    val isReadOnly = false

    var zoom by remember { mutableStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var isSpacePressed by remember { mutableStateOf(false) }
    var isHandToolActive by remember { mutableStateOf(false) }
    var isHKeyHeld by remember { mutableStateOf(false) }
    var isSpaceDragging by remember { mutableStateOf(false) }
    var isRightButtonDragging by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    // 非文本焦点协调器、持焦令牌与窗口聚焦感知状态，确保空格抓手与 H 抓手切换跨按键/触控板双击稳定生效
    val focusCoordinator = LocalAppFocusCoordinator.current
    val focusOwnerToken = remember { Any() }
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current

    // 窗口失焦或文本框激活输入时重置空格与拖拽锁定状态，防止切窗/输入卡键
    LaunchedEffect(windowInfo.isWindowFocused, focusCoordinator?.isTextInputActive) {
        if (!windowInfo.isWindowFocused || (focusCoordinator?.isTextInputActive == true)) {
            isSpacePressed = false
            isHKeyHeld = false
            isSpaceDragging = false
        }
    }

    // 抓手快捷键状态回调：支持按住 Spacebar 临时平移、单按 H 切换抓手模式、Esc/V 退出抓手模式
    val handleSpacebarKey: (KeyEvent) -> Boolean = remember(focusCoordinator) {
        handler@{ keyEvent ->
            val isSafeContext = focusCoordinator?.isSafeForSpacebarPan ?: true
            val hasModifiers = keyEvent.isCtrlPressed || keyEvent.isMetaPressed || keyEvent.isAltPressed || keyEvent.isShiftPressed
            when (keyEvent.key) {
                Key.Spacebar -> {
                    when (keyEvent.type) {
                        KeyEventType.KeyDown -> {
                            if (!isSafeContext) return@handler false
                            if (!isSpacePressed) {
                                AppLogger.d("SpacePan", "[CanvasArea] Spacebar 激活临时抓手")
                            }
                            isSpacePressed = true
                            true
                        }
                        KeyEventType.KeyUp -> {
                            val shouldConsume = isSpacePressed || isSafeContext
                            if (isSpacePressed) {
                                AppLogger.d("SpacePan", "[CanvasArea] Spacebar 释放临时抓手")
                            }
                            isSpacePressed = false
                            shouldConsume
                        }
                        else -> false
                    }
                }
                Key.H -> {
                    if (!isSafeContext || hasModifiers) return@handler false
                    when (keyEvent.type) {
                        KeyEventType.KeyDown -> {
                            if (!isHKeyHeld) {
                                isHKeyHeld = true
                                isHandToolActive = !isHandToolActive
                                AppLogger.d("SpacePan", "[CanvasArea] H 键切换抓手模式: isHandToolActive=$isHandToolActive")
                            }
                            true
                        }
                        KeyEventType.KeyUp -> {
                            isHKeyHeld = false
                            true
                        }
                        else -> false
                    }
                }
                Key.Escape, Key.V -> {
                    if (!isSafeContext || hasModifiers || !isHandToolActive) return@handler false
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        isHandToolActive = false
                        AppLogger.d("SpacePan", "[CanvasArea] ${keyEvent.key} 退出抓手模式")
                        true
                    } else false
                }
                else -> false
            }
        }
    }

    // 挂载与清理全局空格转发处理器及非文本焦点令牌
    DisposableEffect(focusCoordinator, handleSpacebarKey) {
        focusCoordinator?.spacebarHandler = handleSpacebarKey
        onDispose {
            if (focusCoordinator?.spacebarHandler === handleSpacebarKey) {
                focusCoordinator.spacebarHandler = null
            }
            if (focusCoordinator?.activeNonTextFocusOwner === focusOwnerToken) {
                focusCoordinator.activeNonTextFocusOwner = null
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val defaultStageColor = MaterialTheme.colorScheme.canvasBackground
    val stageColor = remember(stageBackgroundColor, defaultStageColor) {
        try {
            val colorStr = stageBackgroundColor.removePrefix("#")
            val colorLong = colorStr.toLong(16)
            if (colorStr.length <= 6) Color(colorLong or 0xFF000000L) else Color(colorLong)
        } catch (_: Exception) {
            defaultStageColor
        }
    }

    fun updateZoom(newZoom: Float, centroid: Offset) {
        val oldZoom = zoom
        val nextZoom = newZoom.coerceIn(0.1f, 10f)
        if (oldZoom == nextZoom) return
        val zoomFactor = nextZoom / oldZoom
        pan = Offset(
            x = centroid.x - (centroid.x - pan.x) * zoomFactor,
            y = centroid.y - (centroid.y - pan.y) * zoomFactor
        )
        zoom = nextZoom
    }

    // 当分屏/参考模式切换时，自动重置缩放和偏移，保证立刻刷新居中
    LaunchedEffect(referenceMode) {
        zoom = 1f
        pan = Offset.Zero
    }

    val refBitmapState = produceState<ImageBitmap?>(null, referenceUri) {
        value = referenceUri?.decodeBase64ToBitmap()
    }
    val refBitmap = refBitmapState.value
    var splitWeight by remember { mutableStateOf(0.5f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .focusRequester(focusRequester)
            .focusable()
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    focusCoordinator?.activeNonTextFocusOwner = focusOwnerToken
                } else if (focusCoordinator?.activeNonTextFocusOwner === focusOwnerToken) {
                    focusCoordinator.activeNonTextFocusOwner = null
                }
            }
            .onPreviewKeyEvent { keyEvent ->
                handleSpacebarKey(keyEvent)
            }
    ) {
        val totalHeightPx = with(density) { maxHeight.toPx() }
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }

        Column(modifier = Modifier.fillMaxSize()) {
            if (referenceMode == ReferenceDisplayMode.SPLIT && refBitmap != null) {
                Surface(
                    modifier = Modifier.weight(splitWeight).fillMaxWidth().padding(8.dp),
                    color = MaterialTheme.colorScheme.canvasBackground,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Image(
                        bitmap = refBitmap,
                        contentDescription = "Ref",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
                Box(
                    modifier = Modifier.fillMaxWidth().height(4.dp).background(MaterialTheme.colorScheme.outlineVariant)
                        .pointerHoverIcon(ResizeVerticalIcon)
                        .draggable(orientation = Orientation.Vertical, state = rememberDraggableState { delta ->
                            val deltaWeight = delta / totalHeightPx
                            splitWeight = (splitWeight + deltaWeight).coerceIn(0.1f, 0.9f)
                        })
                )
            }

            val canvasWeight =
                if (referenceMode == ReferenceDisplayMode.SPLIT && refBitmap != null) (1f - splitWeight) else 1f
            Box(modifier = Modifier.weight(canvasWeight).fillMaxWidth().clipToBounds()) {
                if (state.workspaceViewMode == com.uiforge.state.WorkspaceViewMode.JSON_CODE) {
                    val pageJson = remember(state.currentPage) {
                        state.currentPage?.let { page ->
                            try {
                                val json = kotlinx.serialization.json.Json { prettyPrint = true; prettyPrintIndent = "  " }
                                json.encodeToString(com.uiforge.model.ui.UIPage.serializer(), page)
                            } catch (_: Exception) {
                                "{}"
                            }
                        } ?: "{}"
                    }
                    val targetHighlight = remember(state.selectedBlockId) {
                        state.selectedBlockId?.let { "\"id\": \"$it\"" }
                    }
                    FormattedCodeViewer(
                        code = pageJson,
                        highlightKeyword = targetHighlight,
                        title = "页面 Pretty JSON 源码 (点击左侧图层树联动高亮定位)",
                        titleContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxSize().padding(12.dp)
                    )
                } else {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                            UiGeometryHelper.updateViewport(
                                canvasBoundsInWindow = coordinates.boundsInWindow()
                            )
                        }
                    ) {
                        val maxBlockRight = blocks.maxOfOrNull { it.bounds.right } ?: 0f
                        val maxBlockBottom = blocks.maxOfOrNull { it.bounds.bottom } ?: 0f
                        val effectiveWidth = maxOf(pageWidth, maxBlockRight)
                        val effectiveHeight = maxOf(pageHeight, maxBlockBottom)

                        val baseScale = min(maxWidth.value / effectiveWidth, maxHeight.value / effectiveHeight) * 0.9f
                        val offsetX =
                            (maxWidth.value - (effectiveWidth * baseScale)) / 2 + (effectiveWidth - pageWidth) / 2 * baseScale
                        val offsetY =
                            (maxHeight.value - (effectiveHeight * baseScale)) / 2 + (effectiveHeight - pageHeight) / 2 * baseScale

                        SideEffect {
                            UiGeometryHelper.updateViewport(
                                pageWidth = pageWidth,
                                pageHeight = pageHeight,
                                baseScale = baseScale,
                                offsetX = offsetX,
                                offsetY = offsetY,
                                zoom = zoom,
                                pan = pan,
                                density = density.density
                            )
                        }

                        var isInteractingWithBlock by remember { mutableStateOf(false) }

                    Box(
                        modifier = Modifier.fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { centroid, panChange, zoomChange, _ ->
                                    if (isInteractingWithBlock) return@detectTransformGestures
                                    val finalZoomChange = if (abs(zoomChange - 1.0f) < 0.005f) 1.0f else zoomChange
                                    updateZoom(zoom * finalZoomChange, centroid)
                                    pan += panChange
                                }
                            }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.type == PointerEventType.Scroll) {
                                            val change = event.changes.firstOrNull() ?: continue
                                            val delta = change.scrollDelta.y
                                            if (delta != 0f) {
                                                val multiplier = if (delta > 0) 0.9f else 1.1f
                                                updateZoom(zoom * multiplier, change.position)
                                            }
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                }
                            }
                            .graphicsLayer {
                                scaleX = zoom; scaleY = zoom; translationX = pan.x; translationY =
                                pan.y; transformOrigin = TransformOrigin(0f, 0f)
                            }
                    ) {
                        Box(
                            modifier = Modifier.offset(x = offsetX.dp, y = offsetY.dp)
                                .size(width = (pageWidth * baseScale).dp, height = (pageHeight * baseScale).dp)
                                .background(stageColor).border(
                                    BorderStroke(
                                        (1.dp / zoom) / baseScale,
                                        MaterialTheme.colorScheme.outlineVariant
                                    )
                                )
                        )

                        if (referenceMode == ReferenceDisplayMode.OVERLAY && refBitmap != null) {
                            Image(
                                bitmap = refBitmap,
                                contentDescription = null,
                                alpha = referenceOpacity,
                                modifier = Modifier.offset(x = offsetX.dp, y = offsetY.dp)
                                    .size(width = (pageWidth * baseScale).dp, height = (pageHeight * baseScale).dp),
                                contentScale = ContentScale.FillBounds
                            )
                        }

                        var isMultiSelectActive by remember { mutableStateOf(false) }
                        var isAltPressed by remember { mutableStateOf(false) }
                        var currentCursorIcon by remember { mutableStateOf(PointerIcon.Default) }
                        var activeResizeHandle by remember { mutableStateOf<TransformHandle?>(null) }
                        var resizingBlockId by remember { mutableStateOf<String?>(null) }

                        // ★ 手势参数动态快照：手势协程一律 pointerInput(Unit) 保持长效保活，
                        // 运行期通过 State 读取最新值，绝不把 blocks 作为 key，彻底杜绝坐标更新导致手势中断卡死！
                        val currentBlocksState by rememberUpdatedState(blocks)
                        val currentEditingGroupState by rememberUpdatedState(editingGroupId)
                        val currentOffsetXState by rememberUpdatedState(offsetX)
                        val currentOffsetYState by rememberUpdatedState(offsetY)
                        val currentBaseScaleState by rememberUpdatedState(baseScale)
                        val currentIsReadOnlyState by rememberUpdatedState(isReadOnly)
                        val currentIsSpacePressedState by rememberUpdatedState(isSpacePressed)
                        val currentIsHandToolActiveState by rememberUpdatedState(isHandToolActive)
                        val isPanMode = isSpacePressed || isHandToolActive
                        val currentIsPanModeState by rememberUpdatedState(isPanMode)
                        val currentDensityState by rememberUpdatedState(density)
                        val currentSelectedBlockIdsState by rememberUpdatedState(state.selectedBlockIds)
                        val currentZoomState by rememberUpdatedState(zoom)

                        Box(
                            modifier = Modifier.fillMaxSize()
                                .pointerHoverIcon(if (isPanMode || isSpaceDragging || isRightButtonDragging) PointerIcon.Hand else currentCursorIcon)
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            isMultiSelectActive = event.keyboardModifiers.isShiftPressed ||
                                                    event.keyboardModifiers.isCtrlPressed ||
                                                    event.keyboardModifiers.isMetaPressed
                                            isAltPressed = event.keyboardModifiers.isAltPressed

                                            // ★ 画布任意按键（左键/右键/中键/触控板点击）按下时均登记非文本持焦并获取焦点
                                            if (event.type == PointerEventType.Press) {
                                                focusCoordinator?.activeNonTextFocusOwner = focusOwnerToken
                                                runCatching { focusRequester.requestFocus() }
                                            }

                                            // ★ 悬停光标感知与 8 向拉伸手柄检测
                                            if (event.type == PointerEventType.Move) {
                                                val change = event.changes.firstOrNull()
                                                if (change != null) {
                                                    if (currentIsPanModeState || isSpaceDragging || isRightButtonDragging) {
                                                        currentCursorIcon = PointerIcon.Hand
                                                    } else if (activeResizeHandle != null) {
                                                        currentCursorIcon = when (activeResizeHandle) {
                                                            TransformHandle.TOP_CENTER, TransformHandle.BOTTOM_CENTER -> ResizeVerticalIcon
                                                            TransformHandle.CENTER_LEFT, TransformHandle.CENTER_RIGHT -> ResizeHorizontalIcon
                                                            TransformHandle.TOP_LEFT, TransformHandle.BOTTOM_RIGHT -> ResizeHorizontalIcon
                                                            TransformHandle.TOP_RIGHT, TransformHandle.BOTTOM_LEFT -> ResizeVerticalIcon
                                                            null -> PointerIcon.Default
                                                        }
                                                    } else if (currentIsReadOnlyState) {
                                                        currentCursorIcon = PointerIcon.Default
                                                    } else {
                                                        val curDensity = currentDensityState
                                                        val lx = (change.position.x / curDensity.density - currentOffsetXState) / currentBaseScaleState
                                                        val ly = (change.position.y / curDensity.density - currentOffsetYState) / currentBaseScaleState
                                                        val singleSelectedId = if (currentSelectedBlockIdsState.size == 1) currentSelectedBlockIdsState.first() else null
                                                        val selectedAbsBounds = singleSelectedId?.let { currentBlocksState.calculateBlockAbsoluteBounds(it) }

                                                        if (selectedAbsBounds != null) {
                                                            val handleSlopLogical = (16f / currentZoomState) / currentBaseScaleState
                                                            val hoveredHandle = RectTransformHelper.hitTestHandle(selectedAbsBounds, lx, ly, handleSlopLogical)
                                                            currentCursorIcon = when (hoveredHandle) {
                                                                TransformHandle.TOP_CENTER, TransformHandle.BOTTOM_CENTER -> ResizeVerticalIcon
                                                                TransformHandle.CENTER_LEFT, TransformHandle.CENTER_RIGHT -> ResizeHorizontalIcon
                                                                TransformHandle.TOP_LEFT, TransformHandle.BOTTOM_RIGHT -> ResizeHorizontalIcon
                                                                TransformHandle.TOP_RIGHT, TransformHandle.BOTTOM_LEFT -> ResizeVerticalIcon
                                                                null -> PointerIcon.Default
                                                            }
                                                        } else {
                                                            currentCursorIcon = PointerIcon.Default
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                // ★ 专用右键/中键与「空格 / 抓手模式 + 左键/触控板双击拖动」平移画布手势（PointerEventPass.Initial 原生帧事件流即时响应）
                                .pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val firstChange = event.changes.firstOrNull()
                                            val hasPressedPointer = event.changes.any { it.pressed }
                                            val isPrimaryOrTouchActive = event.buttons.isPrimaryPressed || hasPressedPointer
                                            val isRightOrMiddlePan = event.buttons.isSecondaryPressed || event.buttons.isTertiaryPressed
                                            val isSpacePanStart = currentIsPanModeState && isPrimaryOrTouchActive
                                            val isSpacePanActive = isSpaceDragging || isSpacePanStart

                                            if (isSpacePanActive || isRightOrMiddlePan) {
                                                isRightButtonDragging = isRightOrMiddlePan
                                                if (isSpacePanStart && (event.type == PointerEventType.Press || event.type == PointerEventType.Move)) {
                                                    if (!isSpaceDragging) {
                                                        AppLogger.d("SpacePan", "[CanvasArea] 抓手平移开始 (space=$currentIsSpacePressedState, handTool=$currentIsHandToolActiveState)")
                                                    }
                                                    isSpaceDragging = true
                                                }

                                                when (event.type) {
                                                    PointerEventType.Press -> {
                                                        if (isSpacePanActive) {
                                                            event.changes.forEach { it.consume() }
                                                        }
                                                    }
                                                    PointerEventType.Move -> {
                                                        val change = event.changes.firstOrNull { it.pressed } ?: firstChange
                                                        if (change != null) {
                                                            val delta = change.position - change.previousPosition
                                                            if (delta.x != 0f || delta.y != 0f) {
                                                                pan += delta
                                                            }
                                                            change.consume()
                                                        }
                                                    }
                                                    PointerEventType.Release -> {
                                                        if (isSpaceDragging || isSpacePanStart) {
                                                            event.changes.forEach { it.consume() }
                                                        }
                                                        if (!hasPressedPointer && !event.buttons.isPrimaryPressed) {
                                                            isSpaceDragging = false
                                                        }
                                                        if (!isRightOrMiddlePan) {
                                                            isRightButtonDragging = false
                                                        }
                                                    }
                                                    else -> {
                                                        if (!isPrimaryOrTouchActive && isSpaceDragging) {
                                                            isSpaceDragging = false
                                                        }
                                                    }
                                                }
                                            } else {
                                                if (isSpaceDragging && !isPrimaryOrTouchActive) {
                                                    isSpaceDragging = false
                                                }
                                                if (isRightButtonDragging) {
                                                    isRightButtonDragging = false
                                                }
                                            }
                                        }
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = { offset ->
                                            if (currentIsPanModeState || isSpaceDragging || isRightButtonDragging) return@detectTapGestures
                                            val curDensity = currentDensityState
                                            val lx = (offset.x / curDensity.density - currentOffsetXState) / currentBaseScaleState
                                            val ly = (offset.y / curDensity.density - currentOffsetYState) / currentBaseScaleState
                                            val hitBlock =
                                                currentBlocksState.findHitBlock(lx, ly, currentEditingGroupState)
                                            if (hitBlock != null) viewModel.onBlockDoubleClicked(hitBlock.id) else if (currentEditingGroupState != null) viewModel.exitGroupEdit() else viewModel.onBlockClicked(
                                                null,
                                                false
                                            )
                                        },
                                        onTap = { offset ->
                                            if (currentIsPanModeState || isSpaceDragging || isRightButtonDragging) return@detectTapGestures
                                            val curDensity = currentDensityState
                                            val lx = (offset.x / curDensity.density - currentOffsetXState) / currentBaseScaleState
                                            val ly = (offset.y / curDensity.density - currentOffsetYState) / currentBaseScaleState
                                            val hitBlock =
                                                currentBlocksState.findHitBlock(lx, ly, currentEditingGroupState)
                                            viewModel.onBlockClicked(hitBlock?.id, isMultiSelectActive)
                                        }
                                    )
                                }
                                .pointerInput(Unit) {
                                    var dragTargetId: String? = null
                                    var isPanningStage = false
                                    detectDragGestures(
                                        onDragStart = { offset ->
                                            runCatching { focusRequester.requestFocus() }
                                            if (currentIsReadOnlyState || isRightButtonDragging) return@detectDragGestures
                                            if (currentIsPanModeState) {
                                                dragTargetId = null
                                                resizingBlockId = null
                                                activeResizeHandle = null
                                                isPanningStage = true
                                                isInteractingWithBlock = false
                                            } else {
                                                val curDensity = currentDensityState
                                                val lx = (offset.x / curDensity.density - currentOffsetXState) / currentBaseScaleState
                                                val ly = (offset.y / curDensity.density - currentOffsetYState) / currentBaseScaleState

                                                // ★ 1. 优先判定是否命中了单选模块的 8 向尺寸调整手柄
                                                val singleSelectedId = if (currentSelectedBlockIdsState.size == 1) currentSelectedBlockIdsState.first() else null
                                                val selectedAbsBounds = singleSelectedId?.let { currentBlocksState.calculateBlockAbsoluteBounds(it) }
                                                val handleSlopLogical = (16f / currentZoomState) / currentBaseScaleState
                                                val hitHandle = if (selectedAbsBounds != null) {
                                                    RectTransformHelper.hitTestHandle(selectedAbsBounds, lx, ly, handleSlopLogical)
                                                } else null

                                                if (hitHandle != null && singleSelectedId != null) {
                                                    resizingBlockId = singleSelectedId
                                                    activeResizeHandle = hitHandle
                                                    dragTargetId = null
                                                    isPanningStage = false
                                                    isInteractingWithBlock = true
                                                    viewModel.historyManager.saveSnapshot("调整模块尺寸")
                                                    return@detectDragGestures
                                                } else {
                                                    resizingBlockId = null
                                                    activeResizeHandle = null
                                                }

                                                // ★ 2. 优先判断当前已选中的模块是否包含点击点，防止在已选中模块上拖拽时因微弱重叠穿透到背景或其它模块
                                                val selectedHit = currentSelectedBlockIdsState.firstOrNull { selId ->
                                                    val bounds = currentBlocksState.calculateBlockAbsoluteBounds(selId)
                                                    bounds != null && lx in bounds.left..bounds.right && ly in bounds.top..bounds.bottom
                                                }
                                                val hitBlock = if (selectedHit != null) {
                                                    currentBlocksState.findBlockById(selectedHit)
                                                } else {
                                                    currentBlocksState.findHitBlock(lx, ly, currentEditingGroupState)
                                                }

                                                if (hitBlock != null) {
                                                    dragTargetId = hitBlock.id
                                                    isPanningStage = false
                                                    isInteractingWithBlock = true
                                                    viewModel.historyManager.saveSnapshot("拖动模块位置")
                                                } else {
                                                    dragTargetId = null
                                                    isPanningStage = true
                                                    isInteractingWithBlock = false
                                                }
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (currentIsReadOnlyState || isRightButtonDragging) return@detectDragGestures
                                            change.consume()
                                            if (isPanningStage || currentIsPanModeState) {
                                                pan += dragAmount
                                            } else if (activeResizeHandle != null && resizingBlockId != null) {
                                                val handle = activeResizeHandle ?: return@detectDragGestures
                                                val targetId = resizingBlockId ?: return@detectDragGestures
                                                // ★ 工业级光标绝对锚定铁律 (Direct Cursor Pinning)：手柄直接锚定在当前鼠标反投影的逻辑绝对坐标上，彻底杜绝增量累加导致的严重失步滞后！
                                                val curDensity = currentDensityState
                                                val curLx = (change.position.x / curDensity.density - currentOffsetXState) / currentBaseScaleState
                                                val curLy = (change.position.y / curDensity.density - currentOffsetYState) / currentBaseScaleState
                                                val curBlock = currentBlocksState.findBlockById(targetId)
                                                val curAbsBounds = currentBlocksState.calculateBlockAbsoluteBounds(targetId)

                                                if (curBlock != null && curAbsBounds != null) {
                                                    val newAbsRect = RectTransformHelper.resizeRectDirectPin(
                                                        current = curAbsBounds,
                                                        handle = handle,
                                                        cursorPos = Offset(curLx, curLy),
                                                        isAltCenterResize = isAltPressed,
                                                        maxW = pageWidth,
                                                        maxH = pageHeight,
                                                        minSize = 16f
                                                    )
                                                    viewModel.resizeBlock(curBlock.id, newAbsRect)
                                                }
                                            } else if (dragTargetId != null) {
                                                val curDensity = currentDensityState
                                                val logicalDx = dragAmount.x / curDensity.density / currentBaseScaleState
                                                val logicalDy = dragAmount.y / curDensity.density / currentBaseScaleState
                                                if (currentSelectedBlockIdsState.contains(dragTargetId)) {
                                                    viewModel.layoutEditor.moveBlocksBy(currentSelectedBlockIdsState, logicalDx, logicalDy)
                                                } else {
                                                    viewModel.layoutEditor.moveBlockBy(dragTargetId!!, logicalDx, logicalDy)
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            dragTargetId = null
                                            resizingBlockId = null
                                            activeResizeHandle = null
                                            isPanningStage = false
                                            isInteractingWithBlock = false
                                        },
                                        onDragCancel = {
                                            dragTargetId = null
                                            resizingBlockId = null
                                            activeResizeHandle = null
                                            isPanningStage = false
                                            isInteractingWithBlock = false
                                        }
                                    )
                                }
                        ) {
                            val (backgroundBlocks, topBlocks) = remember(blocks, editingGroupId) {
                                if (editingGroupId == null) {
                                    blocks to emptyList()
                                } else {
                                    blocks.partition { block ->
                                        block.id != editingGroupId && !block.containsBlock(editingGroupId)
                                    }
                                }
                            }

                            // 1. 先绘制底层未激活根模块
                            backgroundBlocks.forEach { block ->
                                RenderBlock(
                                    block = block,
                                    parentRenderX = offsetX,
                                    parentRenderY = offsetY,
                                    parentLogicX = 0f,
                                    parentLogicY = 0f,
                                    baseScale = baseScale,
                                    zoom = zoom,
                                    state = state,
                                    refBitmap = refBitmap,
                                    pageWidth = pageWidth,
                                    pageHeight = pageHeight
                                )
                            }

                            // 2. 后绘制当前进入编辑的模块组链路，并通过 Modifier.zIndex(100f) 实施绝对置顶
                            topBlocks.forEach { block ->
                                Box(modifier = Modifier.zIndex(100f)) {
                                    RenderBlock(
                                        block = block,
                                        parentRenderX = offsetX,
                                        parentRenderY = offsetY,
                                        parentLogicX = 0f,
                                        parentLogicY = 0f,
                                        baseScale = baseScale,
                                        zoom = zoom,
                                        state = state,
                                        refBitmap = refBitmap,
                                        pageWidth = pageWidth,
                                        pageHeight = pageHeight
                                    )
                                }
                            }

                            // 3. 顶层独立高亮选框与尺寸手柄浮层（绝对置顶 zIndex 1000f，零手势拦截，杜绝子图元与同级兄弟图层遮挡）
                            BlockSelectionOverlay(
                                blocks = blocks,
                                selectedBlockIds = state.selectedBlockIds,
                                selectedBlock = state.selectedBlock,
                                parentRenderX = offsetX,
                                parentRenderY = offsetY,
                                baseScale = baseScale,
                                zoom = zoom,
                                pageWidth = pageWidth,
                                pageHeight = pageHeight
                            )
                        }
                    }
                }
            }
        }
        }

        if (editingGroupId != null) {
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 68.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.selectedBackground,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder),
                shadowElevation = 4.dp
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Layers,
                        null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(Res.string.group_editing_indicator_prefix)} $editingGroupId",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = { viewModel.layoutEditor.normalizeGroupBoundsAndZeroOffset(editingGroupId) },
                        modifier = Modifier.size(26.dp).tip("将父容器与子组件原点贴合，并将内部最左与最顶子组件相对坐标归零 (代数守恒)")
                    ) {
                        Icon(
                            Icons.Default.CropFree,
                            null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    VerticalDivider(
                        modifier = Modifier.height(16.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.action_exit),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.clickable { viewModel.exitGroupEdit() }.padding(4.dp)
                    )
                }
            }
        }

        val currentCanvasWeight = if (referenceMode == ReferenceDisplayMode.SPLIT && refBitmap != null) (1f - splitWeight) else 1f
        CanvasFloatingControlBar(
            zoom = zoom,
            updateZoom = ::updateZoom,
            onResetZoom = { zoom = 1f; pan = Offset.Zero },
            centerOffset = Offset(containerWidthPx / 2f, (containerHeightPx * currentCanvasWeight) / 2f),
            state = state,
            viewModel = viewModel,
            isHandToolActive = isHandToolActive,
            onToggleHandTool = {
                isHandToolActive = !isHandToolActive
                AppLogger.d("SpacePan", "[CanvasArea] 工具栏切换抓手模式: isHandToolActive=$isHandToolActive")
            },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}
