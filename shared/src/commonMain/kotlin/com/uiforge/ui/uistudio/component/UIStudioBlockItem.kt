package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.uistudio_asset_missing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.uiforge.model.ui.SerialRect
import com.uiforge.model.ui.UIBlockType
import com.uiforge.model.ui.UIStudioBlock
import com.uiforge.model.ui.BlockProperties
import com.uiforge.ui.component.RenderStyledText
import com.uiforge.ui.component.parseTextAlignment
import com.uiforge.utils.readLocalFileBytes
import com.uiforge.utils.toImageBitmap

/**
 * UI Studio 独立图元项渲染组件
 *
 * 负责在画布逻辑坐标系下渲染单个已切片/已入库的图元实体，展示真实的切片图像与工程级边界药丸。
 * 支持鼠标左键点击选中与左键拖拽平移。
 * 图片寻址遵循哈希引用体系：图元仅持有 assetHash，实际路径由外部解析器从素材库「当前路径账本」实时换算，
 * 因此素材在库内移动/改名后图元渲染自动跟随，路径彻底解耦。
 * 若哈希对应的素材条目或物理文件已丢失，渲染专属「资源丢失」占位框。
 * 遵循一文件一 Composable 铁律。
 */
@Composable
fun UIStudioBlockItem(
    block: UIStudioBlock,
    isSelected: Boolean,
    isBordersVisible: Boolean = false,
    isSpacePressed: Boolean = false,
    absBounds: SerialRect = block.toAbsoluteBounds(),
    inheritedOpacity: Float = 1.0f,
    scale: Float = 1.0f,
    onClick: () -> Unit,
    onDoubleTap: () -> Unit = {},
    onDragDelta: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    onDragEnd: () -> Unit = {},
    assetPathResolver: (String?) -> String? = { null },
    assetUpdatedAtResolver: (String?) -> Long? = { null },
    modifier: Modifier = Modifier
) {
    // 通过哈希解析出的素材当前物理路径（素材库账本实时换算，路径变化自动跟随）
    val resolvedPath = assetPathResolver(block.assetHash)
    val assetUpdatedAt = assetUpdatedAtResolver(block.assetHash)
    var imageBitmap by remember(block.id, block.assetHash, resolvedPath, assetUpdatedAt) { mutableStateOf<ImageBitmap?>(null) }
    // 资源丢失判定：图元持有哈希但物理文件读取失败（素材条目被删或外部文件丢失）
    var isAssetMissing by remember(block.id, block.assetHash, resolvedPath, assetUpdatedAt) { mutableStateOf(false) }

    LaunchedEffect(block.id, block.assetHash, resolvedPath, assetUpdatedAt) {
        withContext(Dispatchers.Default) {
            isAssetMissing = false
            if (resolvedPath.isNullOrBlank()) {
                // 纯容器或未绑定素材的图元：无图可加载，不算丢失
                if (block.assetHash != null) isAssetMissing = true
                return@withContext
            }
            val bytes = readLocalFileBytes(resolvedPath)
            if (bytes != null && bytes.isNotEmpty()) {
                try {
                    imageBitmap = bytes.toImageBitmap()
                } catch (_: Exception) {
                    imageBitmap = null
                }
            } else {
                imageBitmap = null
                // 持有哈希但读取不到物理文件 → 资源丢失
                if (block.assetHash != null) isAssetMissing = true
            }
        }
    }

    val b = absBounds
    val width = (b.right - b.left).coerceAtLeast(1f)
    val height = (b.bottom - b.top).coerceAtLeast(1f)
    val displayName = block.id
    val isPureContainer = block.targetPageId != null || (block.assetHash == null && (block.type == UIBlockType.COMPONENT || block.type == UIBlockType.LIST || block.children.isNotEmpty()))

    val typeColor = when (block.type) {
        UIBlockType.BUTTON -> Color(0xFFF59E0B) // 琥珀金橙
        UIBlockType.TEXT -> Color(0xFF10B981) // 清爽薄荷绿
        UIBlockType.LIST -> Color(0xFF8B5CF6) // 紫罗兰列表
        UIBlockType.SPINE -> Color(0xFFEC4899) // 灵动品红骨骼动画
        else -> Color(0xFF06B6D4) // 科技青蓝
    }

    val missingColor = Color(0xFFEF4444) // 资源丢失警示红

    val borderColor = when {
        isSelected -> Color(0xFFFF9100) // 鲜明工程金橙色
        block.isLocked -> Color.Gray.copy(alpha = 0.45f)
        isPureContainer -> Color(0xFF8B5CF6).copy(alpha = 0.55f) // 柔和紫罗兰纯容器
        isAssetMissing -> missingColor.copy(alpha = 0.85f) // 资源丢失警示红边框
        imageBitmap != null -> typeColor.copy(alpha = 0.35f) // 已绑定素材时细微优雅边框，不遮挡素材
        else -> typeColor.copy(alpha = 0.65f)
    }

    val currentDensity = LocalDensity.current.density.coerceAtLeast(0.1f)
    val currentIsSpacePressed by rememberUpdatedState(isSpacePressed)
    val currentIsLocked by rememberUpdatedState(block.isLocked)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentOnDragDelta by rememberUpdatedState(onDragDelta)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentDensityState by rememberUpdatedState(currentDensity)
    // 边框显隐铁律：当全局一键隐藏边框开启时，仅隐藏常规边框；
    // 选中态（isSelected）以及资源缺失占位（isAssetMissing）的警示红边框绝对不能过滤，确保异常与焦点的强能见度！
    val shouldDrawBorder = isBordersVisible || isSelected || isAssetMissing

    Box(
        modifier = modifier
            .offset(x = b.left.dp, y = b.top.dp)
            .size(width = width.dp, height = height.dp)
            .graphicsLayer {
                scaleX = block.effectiveScaleX
                scaleY = block.effectiveScaleY
                alpha = (block.effectiveOpacity * inheritedOpacity).coerceIn(0.0f, 1.0f)
            }
            .then(
                if (shouldDrawBorder) {
                    Modifier.border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(2.dp)
                    )
                } else Modifier
            )
            // 统一使用长效 pointerInput(Unit) + rememberUpdatedState 实时感知锁定与空格抓手状态，
            // 当锁定或空格激活时直接放行不消费事件，杜绝协程重建导致的触控板双击拖动中断
            .pointerInput(Unit) {
                var lastTapTime = 0L
                var lastTapPos = Offset.Zero
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (currentIsLocked || currentIsSpacePressed) return@awaitEachGesture
                    val up = waitForUpOrCancellation()
                    if (up != null && !currentIsLocked && !currentIsSpacePressed) {
                        up.consume()
                        val now = up.uptimeMillis
                        val dt = now - lastTapTime
                        val dist = (up.position - lastTapPos).getDistance()
                        if (dt in viewConfiguration.doubleTapMinTimeMillis..viewConfiguration.doubleTapTimeoutMillis &&
                            dist <= viewConfiguration.touchSlop * 2f
                        ) {
                            lastTapTime = 0L
                            currentOnDoubleTap()
                        } else {
                            lastTapTime = now
                            lastTapPos = up.position
                            currentOnClick()
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (currentIsLocked || currentIsSpacePressed) {
                        return@awaitEachGesture
                    }
                    var started = false
                    val dragStart = awaitTouchSlopOrCancellation(down.id) { change, _ ->
                        if (!currentIsLocked && !currentIsSpacePressed) {
                            change.consume()
                            started = true
                        }
                    }
                    if (dragStart != null && started) {
                        currentOnClick()
                        drag(dragStart.id) { change ->
                            if (currentIsLocked || currentIsSpacePressed) return@drag
                            val dragAmount = change.positionChange()
                            change.consume()
                            if (dragAmount.x != 0f || dragAmount.y != 0f) {
                                currentOnDragDelta(
                                    dragAmount.x / currentDensityState,
                                    dragAmount.y / currentDensityState
                                )
                            }
                        }
                        currentOnDragEnd()
                    }
                }
            }
    ) {
        // 渲染组件内容：按组件类型差异化实时预览（切换类型时即时呈现目标组件效果）
        val bmp = imageBitmap
        val isImageVisualType = block.type == UIBlockType.IMAGE ||
            block.type == UIBlockType.LOADER ||
            block.type == UIBlockType.BUTTON ||
            block.type == UIBlockType.SPINE ||
            block.type == UIBlockType.COMBO_BOX ||
            block.type == UIBlockType.POPUP_MENU ||
            block.type == UIBlockType.SCROLL_BAR

        if (block.type == UIBlockType.TEXT && !isPureContainer) {
            val textProps = block.properties as? BlockProperties.TextProperties ?: BlockProperties.TextProperties()
            if (textProps.text.isNotEmpty()) {
                val alignMode = if (textProps.autoSize.equals("both", ignoreCase = true)) {
                    Alignment.TopStart
                } else {
                    parseTextAlignment(
                        horizontal = textProps.horizontalAlign,
                        vertical = textProps.verticalAlign
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = alignMode
                ) {
                    RenderStyledText(
                        textProperties = textProps,
                        baseScale = 1f
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(typeColor.copy(alpha = 0.08f))
                        .border(1.dp, typeColor.copy(alpha = 0.45f), RoundedCornerShape(2.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                }
            }
        } else if (block.type == UIBlockType.INPUT && !isPureContainer) {
            val inputProps = block.properties as? BlockProperties.InputProperties ?: BlockProperties.InputProperties()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(typeColor.copy(alpha = 0.10f), RoundedCornerShape(4.dp))
                    .border(1.dp, typeColor.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 4.dp),
                contentAlignment = parseTextAlignment(
                    horizontal = inputProps.horizontalAlign,
                    vertical = inputProps.verticalAlign
                )
            ) {
                if (inputProps.hintText.isNotEmpty()) {
                    RenderStyledText(
                        textProperties = inputProps,
                        baseScale = 1f,
                        alpha = 0.7f
                    )
                } else {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1
                    )
                }
            }
        } else if ((block.type == UIBlockType.PROGRESS_BAR || block.type == UIBlockType.SLIDER) && !isPureContainer) {
            val ratio = when (val props = block.properties) {
                is BlockProperties.ProgressBarProperties -> (props.value / props.max.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                is BlockProperties.SliderProperties -> ((props.value - props.min) / (props.max - props.min).coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                else -> 0.5f
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(typeColor.copy(alpha = 0.10f), RoundedCornerShape(4.dp))
                    .border(1.dp, typeColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(ratio)
                        .background(typeColor.copy(alpha = 0.38f), RoundedCornerShape(4.dp))
                )
                Text(
                    text = "$displayName (${(ratio * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        } else if (bmp != null && !isPureContainer && isImageVisualType) {
            val loaderProps = if (block.type == UIBlockType.LOADER) {
                block.properties as? BlockProperties.LoaderProperties
            } else {
                null
            }
            val contentScale = when (loaderProps?.fill?.lowercase()) {
                "none" -> ContentScale.None
                "scale" -> ContentScale.Fit
                "scalefree" -> ContentScale.FillBounds
                "scalenoborder" -> ContentScale.Crop
                "scalematchwidth" -> ContentScale.FillWidth
                "scalematchheight" -> ContentScale.FillHeight
                null -> ContentScale.FillBounds
                else -> ContentScale.Fit
            }
            val imageAlignment = if (loaderProps != null) {
                parseTextAlignment(
                    horizontal = loaderProps.align,
                    vertical = loaderProps.verticalAlign
                )
            } else {
                Alignment.Center
            }
            val imageModifier = if (loaderProps?.clip == true) {
                Modifier.fillMaxSize().clipToBounds()
            } else {
                Modifier.fillMaxSize()
            }
            Image(
                bitmap = bmp,
                contentDescription = displayName,
                modifier = imageModifier,
                alignment = imageAlignment,
                contentScale = contentScale
            )
        } else if (isAssetMissing && !isPureContainer) {
            // 「资源丢失」专属占位框：红调警示 + 破图图标 + 双行文案
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(missingColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.BrokenImage,
                        contentDescription = stringResource(Res.string.uistudio_asset_missing),
                        tint = missingColor,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(Res.string.uistudio_asset_missing),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = missingColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        } else if (!isPureContainer) {
            // 无图普通组件占位（遵循多维语义化配色）
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(typeColor.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
        }

        // 选中高亮状态下的工程角标与名称微标签
        if (isSelected) {
            // 四角 6x6dp 金橙色控制手柄指示
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(6.dp)
                    .background(Color(0xFFFF9100))
                    .border(0.5.dp, Color.White)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(6.dp)
                    .background(Color(0xFFFF9100))
                    .border(0.5.dp, Color.White)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(6.dp)
                    .background(Color(0xFFFF9100))
                    .border(0.5.dp, Color.White)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(6.dp)
                    .background(Color(0xFFFF9100))
                    .border(0.5.dp, Color.White)
            )
        }
    }
}
