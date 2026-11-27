package com.uiforge.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing

/**
 * 全局统一级联二级子菜单组件 (AppSubMenu)。
 * 严格对齐 [AppMenu] 的视觉表面骨架与 [AppMenuTier] 视口自适应宽高守卫：
 * - 非抢焦弹出（`focusable = false`），不打断一级菜单的悬停交互；
 * - 使用 `widthIn(min = tier.minWidth, max = effectiveMax)` 结合 `IntrinsicSize.Max`，
 *   长文本自动向右弹性撑开（上限为视口 85%），彻底杜绝固定宽度导致的文字截断。
 *
 * @param expanded 是否展示二级菜单
 * @param offsetPx 相对触发锚点的像素偏移
 * @param tier 菜单尺寸档位，默认 [AppMenuTier.COMPACT]
 * @param alignment 弹出对齐基准，默认 [Alignment.TopStart]
 * @param content 二级菜单内容（内部建议使用 [AppMenuSectionHeader] 与 [AppMenuItemRow]）
 */
@Composable
fun AppSubMenu(
    expanded: Boolean,
    offsetPx: IntOffset,
    tier: AppMenuTier = AppMenuTier.COMPACT,
    alignment: Alignment = Alignment.TopStart,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return

    val spacing = LocalAppSpacing.current
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current

    val windowWidthDp = with(density) { windowInfo.containerSize.width.toDp() }
    val windowHeightDp = with(density) { windowInfo.containerSize.height.toDp() }
    val safeViewportWidth = if (windowWidthDp > 0.dp) windowWidthDp else 800.dp
    val safeViewportHeight = if (windowHeightDp > 0.dp) windowHeightDp else 720.dp

    val tierMax = tier.maxWidth ?: (safeViewportWidth * 0.85f)
    val candidateMaxList = listOfNotNull(tierMax, tier.hardClamp)
    val effectiveMax = minOf(
        if (candidateMaxList.isNotEmpty()) candidateMaxList.min() else safeViewportWidth,
        safeViewportWidth
    )
    val effectiveMin = tier.minWidth.coerceAtMost(effectiveMax)
    val maxAllowedHeight = safeViewportHeight * 0.75f

    Popup(
        alignment = alignment,
        offset = offsetPx,
        properties = PopupProperties(focusable = false)
    ) {
        Surface(
            shape = AppShapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            ),
            shadowElevation = spacing.small,
            modifier = Modifier.widthIn(min = effectiveMin, max = effectiveMax)
        ) {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .width(IntrinsicSize.Max)
                    .heightIn(max = maxAllowedHeight)
                    .verticalScroll(scrollState)
                    .padding(spacing.small),
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                content()
            }
        }
    }
}
