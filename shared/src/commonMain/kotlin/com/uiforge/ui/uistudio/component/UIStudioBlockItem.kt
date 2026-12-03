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
import com.uiforge.ui.component.parseVerticalAlignment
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
        // 渲染切片图片本体（纯容器不渲染底图，保持透明；使用 FillBounds 严格贴合组件边界）
        val bmp = imageBitmap
        if (bmp != null && !isPureContainer) {
            Image(
                bitmap = bmp,
                contentDescription = displayName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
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
            val textProps = (block.properties as? BlockProperties.TextProperties)?.takeIf { it.text.isNotEmpty() }
            val inputProps = (block.properties as? BlockProperties.InputProperties)?.takeIf { it.hintText.isNotEmpty() }

            if (block.type == UIBlockType.TEXT && textProps != null) {
                // 文本组件专属渲染：真实样式文字、颜色、描边与排版对齐
                // 在 autoSize == both 下，组件 bounds 严格精确等于文字实际渲染尺寸，紧密无缝贴合！
                val alignMode = if (textProps.autoSize.equals("both", ignoreCase = true)) {
                    Alignment.TopStart
                } else {
                    com.uiforge.ui.component.parseTextAlignment(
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
            } else if (block.type == UIBlockType.INPUT && inputProps != null) {
                // 输入框组件专属渲染：占位提示文案
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                    contentAlignment = com.uiforge.ui.component.parseTextAlignment(
                        horizontal = inputProps.horizontalAlign,
                        vertical = inputProps.verticalAlign
                    )
                ) {
                    RenderStyledText(
                        textProperties = inputProps,
                        baseScale = 1f,
                        alpha = 0.6f
                    )
                }
            } else {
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
