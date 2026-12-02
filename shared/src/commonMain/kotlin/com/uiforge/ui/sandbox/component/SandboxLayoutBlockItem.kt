package com.uiforge.ui.sandbox.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.model.sandbox.SandboxLayoutNode
import com.uiforge.service.sandbox.ExternalSandboxManager
import com.uiforge.ui.component.RenderStyledText
import com.uiforge.ui.component.parseHexColor
import com.uiforge.ui.component.parseTextAlignment
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.sandboxFrameColor
import com.uiforge.ui.theme.sandboxMissingAsset
import com.uiforge.ui.theme.sandboxNodeSelected
import com.uiforge.ui.theme.sandboxRelationBadge
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.sandbox_src_badge
import uiforge.composeapp.generated.resources.uistudio_asset_missing

/**
 * 沙盒画布单图元渲染组件。
 *
 * 严格遵循程序渲染规范（`UIStudioBlockItem.kt` / `RenderBlock.kt`）：
 * 1. 找到对应外部切片/图集子图时，直接采用 `ContentScale.FillBounds` 严格按节点宽高贴合渲染；
 * 2. 找不到资源或解码失败（且非纯容器）时，渲染程序标准的警示红「资源丢失」占位框；
 * 3. 纯文本/输入框使用 [RenderStyledText] 与 [parseTextAlignment]；
 * 4. 选中态呈现亮橙色外框，含 `src` 外部引用的模块支持双击直接在新页签打开目标页面。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SandboxLayoutBlockItem(
    node: SandboxLayoutNode,
    isSelected: Boolean,
    showBounds: Boolean,
    sandboxManager: ExternalSandboxManager,
    onSelect: () -> Unit,
    onDoubleClick: () -> Unit = {},
    isPreviewVisible: Boolean = node.isVisible,
    modifier: Modifier = Modifier
) {
    if (!isPreviewVisible) return
    val spacing = LocalAppSpacing.current

    val resolution = node.assetResolution
    val resolvedPath = resolution?.resolvedPath
    val atlasRegion = resolution?.atlasRegion
    var loadedBitmap by remember(node.id, resolvedPath, atlasRegion) { mutableStateOf<ImageBitmap?>(null) }
    var decodeFailed by remember(node.id, resolvedPath, atlasRegion) { mutableStateOf(false) }

    LaunchedEffect(resolvedPath, atlasRegion) {
        if (resolvedPath != null) {
            val bmp = sandboxManager.loadBitmapForAsset(resolvedPath, atlasRegion)
            loadedBitmap = bmp
            decodeFailed = (bmp == null)
        } else {
            loadedBitmap = null
            decodeFailed = false
        }
    }

    val abs = node.absBounds
    val isMissingAsset = node.isAssetMissing || (resolvedPath != null && decodeFailed)
    val missingColor = MaterialTheme.colorScheme.sandboxMissingAsset
    val selectedColor = MaterialTheme.colorScheme.sandboxNodeSelected
    val typeAccent = MaterialTheme.colorScheme.sandboxFrameColor(node.nodeType)

    val bgFillColor = node.backgroundColorHex?.let { parseHexColor(it, Color.Transparent) }

    Box(
        modifier = modifier
            .offset(x = abs.left.dp, y = abs.top.dp)
            .size(width = abs.width.coerceAtLeast(2f).dp, height = abs.height.coerceAtLeast(2f).dp)
            .graphicsLayer { alpha = node.alpha.coerceIn(0f, 1f) }
            .then(
                if (bgFillColor != null && bgFillColor.alpha > 0f && loadedBitmap == null) {
                    Modifier.background(bgFillColor)
                } else Modifier
            )
            .combinedClickable(
                onClick = onSelect,
                onDoubleClick = {
                    if (!node.externalSrc.isNullOrBlank() || !node.targetPageId.isNullOrBlank()) {
                        onDoubleClick()
                    }
                }
            )
    ) {
        // 1. 切片或图集子图渲染（找到资产则严格按程序 FillBounds 规则走）
        if (loadedBitmap != null) {
            Image(
                bitmap = loadedBitmap!!,
                contentDescription = node.name,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        } else if (isMissingAsset && !node.isPureContainer) {
            // 2. 找不到资源则严格按程序「资源丢失」红框规则渲染
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(missingColor.copy(alpha = 0.12f))
                    .border(width = spacing.sandboxOverlayStrokeWidth, color = missingColor.copy(alpha = 0.85f))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(spacing.sandboxTreeRowSpacing),
                    modifier = Modifier.padding(spacing.extraSmall)
                ) {
                    Icon(
                        imageVector = Icons.Default.BrokenImage,
                        contentDescription = null,
                        tint = missingColor,
                        modifier = Modifier.size(spacing.sandboxMissingAssetIconSize)
                    )
                    Text(
                        text = stringResource(Res.string.uistudio_asset_missing),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = missingColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (abs.height >= 44f) {
                        Text(
                            text = node.assetUrl ?: node.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3. 文本内容渲染（当节点含 textProperties 且未加载纯图片替代时）
        node.textProperties?.let { textProps ->
            if (textProps.text.isNotEmpty()) {
                val alignment = parseTextAlignment(textProps.horizontalAlign, textProps.verticalAlign)
                Box(
                    contentAlignment = alignment,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = spacing.extraSmall, vertical = spacing.sandboxTreeRowSpacing)
                ) {
                    RenderStyledText(
                        textProperties = textProps,
                        baseScale = 1f
                    )
                }
            }
        }

        // 4. 进度条 / 滑块 / 列表等交互控件的轻量线框语义角标（当未找到贴图且非纯容器时）
        if (loadedBitmap == null && !isMissingAsset && !node.isPureContainer && node.badgeLabel != null) {
            Text(
                text = node.badgeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(spacing.sandboxBadgePaddingV)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f), AppShapes.extraSmall)
                    .padding(horizontal = spacing.extraSmall, vertical = spacing.sandboxThinBorderWidth)
            )
        }

        // 5. 含外部 src/targetPageId 引用的模块角标（提示可双击打开新 Page）
        if ((!node.externalSrc.isNullOrBlank() || !node.targetPageId.isNullOrBlank()) && (showBounds || isSelected)) {
            val relColor = MaterialTheme.colorScheme.sandboxRelationBadge
            Text(
                text = stringResource(Res.string.sandbox_src_badge),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = relColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(spacing.sandboxBadgePaddingV)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), AppShapes.extraSmall)
                    .padding(horizontal = spacing.extraSmall, vertical = spacing.sandboxThinBorderWidth)
            )
        }

        // 6. 辅助线框与选中高亮边框
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(spacing.sandboxSelectedBorderWidth, selectedColor)
            )
        } else if (showBounds && !isMissingAsset) {
            val borderAlpha = if (node.isPureContainer) 0.35f else 0.6f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(spacing.sandboxHairlineBorderWidth, typeAccent.copy(alpha = borderAlpha))
            )
        }
    }
}
