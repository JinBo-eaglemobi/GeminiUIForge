package com.uiforge.ui.component

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.app_menu_empty_default
import uiforge.composeapp.generated.resources.app_menu_item_count
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import org.jetbrains.compose.resources.stringResource

/**
 * AppMenu 几何档位——浮层菜单几何规范的物化载体。
 * 全项目菜单宽度数值唯一来源；修改此处即全局生效，业务方永远不写宽度常量。
 *
 * @param minWidth 档位最小宽度下限
 * @param maxWidth 档位最大宽度上限；null 表示无固定上限，动态取视口宽（黄金比例 85%）
 * @param hardClamp 可选额外物理安全钳制；默认 null 不生效。生效时最终宽度恒 ≤ 该值（与 maxWidth 取小）
 */
enum class AppMenuTier(
    val minWidth: Dp,
    val maxWidth: Dp?,
    val hardClamp: Dp? = null
) {
    /** Tier 2 单列枚举/紧凑调节（思考等级、协议切换、比例、步数等）：min 280，max 动态视口黄金比例 */
    COMPACT(minWidth = 280.dp, maxWidth = null),

    /** Tier 1 复杂宽屏/多分组面板（模型选择、技能选择、素材面板等）：min 320，max 动态视口 85% */
    WIDE(minWidth = 320.dp, maxWidth = null)
}

/**
 * 槽位化全项目统一浮层菜单组件。【红线】业务代码严禁再裸用 DropdownMenu。
 *
 * 内置自动合规（业务方零感知，永不偏离）：
 * 1. 视口自适应：内部 BoxWithConstraints 感知父容器宽度，无固定上限档（maxWidth = null）的 Tier 上限 = 容器宽 * 0.85f；
 * 2. Tier 几何守卫：effectiveMax 与 tier.maxWidth、tier.hardClamp 自动取小，并根据 anchorWidth / desiredContentWidth 锚定；
 * 3. 标准视觉骨架：surface 底 + 1dp outlineVariant(0.6f) 边框 + AppShapes.medium 圆角 + 贴合选框边缘默认展开(0, 0)；
 * 4. 标准结构骨架：标题栏(标题 + 计数徽章) → 分割线 → 头部插槽 → 内容滚动区 → 底部插槽。
 */
@Composable
fun AppMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    tier: AppMenuTier = AppMenuTier.COMPACT,
    anchorWidth: Dp? = null,
    desiredContentWidth: Dp? = null,
    title: String? = null,
    totalCount: Int? = null,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    isUpwardExplicit: Boolean? = null,
    headerContent: (@Composable ColumnScope.() -> Unit)? = null,
    footerContent: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = LocalAppSpacing.current
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current

    // 捕获触发锚点在窗口中的绝对物理几何坐标
    var anchorTopInWindowDp by remember { mutableStateOf<Dp?>(null) }
    var anchorBottomInWindowDp by remember { mutableStateOf<Dp?>(null) }

    val measureModifier = modifier.onGloballyPositioned { coords ->
        val pos = coords.positionInWindow()
        anchorTopInWindowDp = with(density) { pos.y.toDp() }
        anchorBottomInWindowDp = with(density) { (pos.y + coords.size.height).toDp() }
    }

    BoxWithConstraints(modifier = measureModifier) {
        val windowWidthDp = with(density) { windowInfo.containerSize.width.toDp() }
        val windowHeightDp = with(density) { windowInfo.containerSize.height.toDp() }

        val safeViewportWidth = if (windowWidthDp > 0.dp) windowWidthDp else (if (maxWidth.isSpecified && maxWidth < 10000.dp) maxWidth else 800.dp)
        val safeViewportHeight = if (windowHeightDp > 0.dp) windowHeightDp else 720.dp

        // 1. 宽度几何守卫（完全由 AppMenuTier 与视口比例接管）
        val tierMax = tier.maxWidth ?: (safeViewportWidth * 0.85f)
        val candidateMaxList = listOfNotNull(tierMax, tier.hardClamp)
        val effectiveMax = minOf(
            if (candidateMaxList.isNotEmpty()) candidateMaxList.min() else safeViewportWidth,
            safeViewportWidth
        )
        val effectiveMin = maxOf(anchorWidth ?: 0.dp, desiredContentWidth ?: tier.minWidth).coerceAtMost(effectiveMax)

        // 确保 offset.y >= 0.dp，贴合选框边缘展开，无论向下还是向上均不遮挡选框本体
        val safeOffset = if (offset.y < 0.dp) offset.copy(y = 0.dp) else offset

        // 2. 高度几何算法：完全基于当前屏幕/窗口物理高度动态计算，绝不写死任何固定高度
        val safetyMargin = 16.dp
        val upwardSpace = ((anchorTopInWindowDp?.let { it - safeOffset.y } ?: (safeViewportHeight - 64.dp)) - safetyMargin).coerceAtLeast(100.dp)
        val downwardSpace = (safeViewportHeight - (anchorBottomInWindowDp?.let { it + safeOffset.y } ?: 48.dp) - safetyMargin).coerceAtLeast(100.dp)

        // 当未显式指定方向且上方剩余空间不足（如触发按钮位于顶部栏），Compose Popup 会自动向下翻转，故自适应取较大可用方向空间
        val directionalAvailableHeight = when (isUpwardExplicit) {
            true -> upwardSpace
            false -> downwardSpace
            null -> maxOf(upwardSpace, downwardSpace)
        }

        // 动态最大允许高度：以当前窗口视口 75% 与弹出方向真实剩余空间取小，绝不撑满，仅作为防超屏上限
        val maxAllowedHeight = minOf(
            safeViewportHeight * 0.75f,
            directionalAvailableHeight
        )

        val expandedState = remember { MutableTransitionState(false) }
        expandedState.targetState = expanded

        if (expandedState.currentState || expandedState.targetState) {
            var transformOrigin by remember { mutableStateOf(TransformOrigin(0f, 0f)) }

            val transition = rememberTransition(expandedState, label = "AppMenuTransition")
            val scale by transition.animateFloat(
                transitionSpec = {
                    if (false isTransitioningTo true) {
                        tween(durationMillis = 120, easing = LinearOutSlowInEasing)
                    } else {
                        tween(durationMillis = 75, easing = FastOutLinearInEasing)
                    }
                },
                label = "AppMenuScale"
            ) { isVisible -> if (isVisible) 1f else 0.8f }

            val alpha by transition.animateFloat(
                transitionSpec = {
                    if (false isTransitioningTo true) {
                        tween(durationMillis = 120)
                    } else {
                        tween(durationMillis = 75)
                    }
                },
                label = "AppMenuAlpha"
            ) { isVisible -> if (isVisible) 1f else 0f }

            val positionProvider = remember(safeOffset, density, isUpwardExplicit) {
                AppMenuPositionProvider(
                    contentOffset = safeOffset,
                    density = density,
                    isUpwardExplicit = isUpwardExplicit,
                    onPositionCalculated = { expandedLeft, expandedUpward ->
                        transformOrigin = TransformOrigin(
                            pivotFractionX = if (expandedLeft) 1f else 0f,
                            pivotFractionY = if (expandedUpward) 1f else 0f
                        )
                    }
                )
            }

            Popup(
                popupPositionProvider = positionProvider,
                onDismissRequest = onDismissRequest,
                properties = PopupProperties(focusable = true)
            ) {
                Surface(
                    shape = AppShapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                            this.transformOrigin = transformOrigin
                        }
                        .width(IntrinsicSize.Max)
                        .widthIn(min = effectiveMin, max = effectiveMax)
                ) {
                    DisableSelection {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.small),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 1. 标题栏
                            if (!title.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (totalCount != null) {
                                        Surface(
                                            shape = AppShapes.extraSmall,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.app_menu_item_count, totalCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                )
                            }

                            // 2. 头部扩展插槽（如搜索框、操作按钮行）
                            headerContent?.invoke(this)

                            // 3. 候选条目列表区（纯自适应，内容多大就多大，绝不强行撑满；仅在超屏时按最大可用高度滚动）
                            // 彻底移除 Box 与 VerticalScrollbarAdapter：内部采用 Modifier.width(IntrinsicSize.Max)，
                            // 任何子级挂载的垂直滚动条在固有宽度测量阶段都会向 Skia 索取 Int.MAX_VALUE 导致 Size(7 x 2147483647) 崩溃！
                            // 纯 Column + verticalScroll 具备天然原生鼠标滚轮平滑滚动能力，零渲染负担，零测量崩溃！
                            val menuScrollState = rememberScrollState()

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = maxAllowedHeight)
                                    .verticalScroll(menuScrollState),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                content()
                            }

                            // 4. 底部扩展插槽（如新建等常驻操作）
                            footerContent?.invoke(this)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 统一弹窗几何定位提供器：基于真实像素级 [anchorBounds] 与 [popupContentSize] 精确计算位置。
 * - Y 轴：严格从触发器顶边或底边起算，绝不遮挡触发器本体；
 * - X 轴：向右展开时左对齐触发器左边沿；向左展开时右对齐触发器右边沿，消除事前宽度估算误差。
 */
private class AppMenuPositionProvider(
    private val contentOffset: DpOffset,
    private val density: Density,
    private val isUpwardExplicit: Boolean?,
    private val onPositionCalculated: (expandedLeft: Boolean, expandedUpward: Boolean) -> Unit
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val marginPx = with(density) { 8.dp.roundToPx() }
        val offsetXPx = with(density) { contentOffset.x.roundToPx() }
        val offsetYPx = with(density) { contentOffset.y.roundToPx() }
        val defaultGapPx = if (anchorBounds.height > 0) with(density) { 2.dp.roundToPx() } else 0
        val effectiveGapY = maxOf(offsetYPx, defaultGapPx)

        // 1. X 轴精确左右判定与边缘对齐
        val spaceRight = (windowSize.width - anchorBounds.left - marginPx).coerceAtLeast(0)
        val spaceLeft = (anchorBounds.right - marginPx).coerceAtLeast(0)
        val expandLeft = popupContentSize.width > spaceRight && (spaceLeft >= popupContentSize.width || spaceLeft > spaceRight)

        val rawX = if (expandLeft) {
            anchorBounds.right - popupContentSize.width - offsetXPx
        } else {
            anchorBounds.left + offsetXPx
        }
        val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
        val finalX = rawX.coerceIn(marginPx, maxX)

        // 2. Y 轴精确上下判定与贴边展开（绝不遮挡触发器）
        val spaceBelow = (windowSize.height - anchorBounds.bottom - marginPx).coerceAtLeast(0)
        val spaceAbove = (anchorBounds.top - marginPx).coerceAtLeast(0)
        val expandUpward = when (isUpwardExplicit) {
            true -> true
            false -> false
            null -> spaceBelow < popupContentSize.height && spaceAbove > spaceBelow
        }

        val rawY = if (expandUpward) {
            anchorBounds.top - popupContentSize.height - effectiveGapY
        } else {
            anchorBounds.bottom + effectiveGapY
        }
        val maxY = (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
        val finalY = rawY.coerceIn(marginPx, maxY)

        onPositionCalculated(expandLeft, expandUpward)
        return IntOffset(finalX, finalY)
    }
}

/**
 * 数据驱动型 AppMenu 重载版本：自动处理 List<T> 的平铺、分组、空态与选择。
 */
@Composable
fun <T> AppMenu(
    expanded: Boolean,
    items: List<T>,
    onDismissRequest: () -> Unit,
    onItemSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    tier: AppMenuTier = AppMenuTier.COMPACT,
    anchorWidth: Dp? = null,
    desiredContentWidth: Dp? = null,
    title: String? = null,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    isUpwardExplicit: Boolean? = null,
    itemTitle: ((T) -> String)? = null,
    itemSubtitle: ((T) -> String)? = null,
    itemIcon: ((T) -> ImageVector)? = null,
    itemTrailing: ((T) -> String)? = null,
    isSelected: ((T) -> Boolean)? = null,
    itemEnabled: ((T) -> Boolean)? = null,
    grouped: ((T) -> Enum<*>)? = null,
    sectionTitle: ((Enum<*>) -> String)? = null,
    itemContent: (@Composable ColumnScope.(T) -> Unit)? = null,
    headerContent: (@Composable ColumnScope.() -> Unit)? = null,
    footerContent: (@Composable ColumnScope.() -> Unit)? = null,
    emptyContent: (@Composable ColumnScope.() -> Unit)? = null,
    emptyText: String? = null
) {
    val spacing = LocalAppSpacing.current

    AppMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        tier = tier,
        anchorWidth = anchorWidth,
        desiredContentWidth = desiredContentWidth,
        title = title,
        totalCount = items.size,
        offset = offset,
        isUpwardExplicit = isUpwardExplicit,
        headerContent = headerContent,
        footerContent = footerContent
    ) {
        if (items.isEmpty()) {
            if (emptyContent != null) {
                emptyContent()
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = spacing.medium),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = emptyText ?: stringResource(Res.string.app_menu_empty_default),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (grouped != null) {
            // 分组渲染
            val groupedItems = items.groupBy(grouped)
            groupedItems.forEach { (groupKey, groupItemList) ->
                val groupTitleText = sectionTitle?.invoke(groupKey) ?: groupKey.name
                AppMenuSectionHeader(title = groupTitleText)
                groupItemList.forEach { item ->
                    if (itemContent != null) {
                        itemContent(item)
                    } else {
                        val rowTitle = itemTitle?.invoke(item) ?: item.toString()
                        val rowSubtitle = itemSubtitle?.invoke(item)
                        val rowIcon = itemIcon?.invoke(item)
                        val rowTrailing = itemTrailing?.invoke(item)
                        val selected = isSelected?.invoke(item) ?: false
                        val enabled = itemEnabled?.invoke(item) ?: true
                        AppMenuItemRow(
                            title = rowTitle,
                            subtitle = rowSubtitle,
                            icon = rowIcon,
                            trailingBadge = rowTrailing,
                            isSelected = selected,
                            isEnabled = enabled,
                            onClick = {
                                onItemSelected(item)
                                onDismissRequest()
                            }
                        )
                    }
                }
            }
        } else {
            // 平铺渲染
            items.forEach { item ->
                if (itemContent != null) {
                    itemContent(item)
                } else {
                    val rowTitle = itemTitle?.invoke(item) ?: item.toString()
                    val rowSubtitle = itemSubtitle?.invoke(item)
                    val rowIcon = itemIcon?.invoke(item)
                    val rowTrailing = itemTrailing?.invoke(item)
                    val selected = isSelected?.invoke(item) ?: false
                    val enabled = itemEnabled?.invoke(item) ?: true
                    AppMenuItemRow(
                        title = rowTitle,
                        subtitle = rowSubtitle,
                        icon = rowIcon,
                        trailingBadge = rowTrailing,
                        isSelected = selected,
                        isEnabled = enabled,
                        onClick = {
                            onItemSelected(item)
                            onDismissRequest()
                        }
                    )
                }
            }
        }
    }
}
