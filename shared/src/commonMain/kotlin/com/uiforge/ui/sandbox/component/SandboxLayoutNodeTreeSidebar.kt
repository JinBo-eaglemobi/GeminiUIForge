package com.uiforge.ui.sandbox.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.uiforge.model.sandbox.SandboxLayoutNode
import com.uiforge.model.sandbox.SandboxLayoutPage
import com.uiforge.ui.common.VerticalScrollbarAdapter
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppSearchField
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.cardBackground
import com.uiforge.ui.theme.sandboxControllerBadge
import com.uiforge.ui.theme.sandboxFrameColor
import com.uiforge.ui.theme.sandboxMissingAsset
import com.uiforge.ui.theme.sandboxRelationBadge
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.ui.theme.success
import com.uiforge.ui.theme.successContainer
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.sandbox_json_collapse_all
import uiforge.composeapp.generated.resources.sandbox_json_expand_all
import uiforge.composeapp.generated.resources.sandbox_layout_all_assets_ok
import uiforge.composeapp.generated.resources.sandbox_layout_missing_assets_title
import uiforge.composeapp.generated.resources.sandbox_layout_nodes_count
import uiforge.composeapp.generated.resources.sandbox_layout_search_nodes
import uiforge.composeapp.generated.resources.sandbox_layers_hide_all
import uiforge.composeapp.generated.resources.sandbox_layers_show_all
import uiforge.composeapp.generated.resources.sandbox_layers_title
import uiforge.composeapp.generated.resources.sandbox_layers_toggle_vis
import uiforge.composeapp.generated.resources.sandbox_src_double_click_tip

/**
 * 沙盒预览模式左侧图层结构树面板。
 *
 * 严格对齐主程序常规图层面板 (`UIStudioHierarchyPanel`) 交互规范：
 * 1. 顶部内置常规图层工具栏：搜索过滤、全部展开/折叠、一键显隐全部图层；
 * 2. 图层树行项支持展开/折叠、单行眼睛显隐联动（祖先隐藏向子孙级联变暗）、缺失资源与控制器徽标；
 * 3. 双击带有 `src` / `targetPageId` 外部引用的节点直接在新沙盒 Page 页签中打开对应界面。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SandboxLayoutNodeTreeSidebar(
    tabId: String,
    page: SandboxLayoutPage,
    allFlatNodes: List<FlattenedLayoutNode>,
    missingNodes: List<SandboxLayoutNode>,
    hiddenNodeIds: Set<String>,
    selectedNodeId: String?,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectNode: (String?) -> Unit,
    onToggleNodeVisibility: (String) -> Unit,
    onSetAllNodesVisibility: (Boolean) -> Unit,
    onOpenExternalSrc: (SandboxLayoutNode) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val listState = rememberLazyListState()
    val missingColor = MaterialTheme.colorScheme.sandboxMissingAsset
    val controllerColor = MaterialTheme.colorScheme.sandboxControllerBadge
    val relationColor = MaterialTheme.colorScheme.sandboxRelationBadge

    // 默认展开前两层容器节点
    var expandedIds by remember(tabId, page.pageId) {
        val initial = mutableSetOf<String>()
        fun collectDefault(nodes: List<SandboxLayoutNode>, depth: Int) {
            nodes.forEach { n ->
                if (n.children.isNotEmpty() && depth <= 1) {
                    initial += n.id
                    collectDefault(n.children, depth + 1)
                }
            }
        }
        collectDefault(page.rootNodes, 0)
        mutableStateOf(initial.toSet())
    }

    val allExpandableIds = remember(page.rootNodes) {
        allFlatNodes.filter { it.node.children.isNotEmpty() }.map { it.node.id }.toSet()
    }

    val areAllVisible = remember(allFlatNodes, hiddenNodeIds) {
        allFlatNodes.none { it.node.id in hiddenNodeIds || !it.node.isVisible }
    }

    val visibleTreeRows = remember(page.rootNodes, expandedIds, hiddenNodeIds, searchQuery) {
        val q = searchQuery.trim()
        val out = mutableListOf<Triple<SandboxLayoutNode, Int, Boolean>>()

        fun hasMatchingDescendant(node: SandboxLayoutNode): Boolean {
            if (node.name.contains(q, ignoreCase = true) ||
                node.nodeType.contains(q, ignoreCase = true) ||
                (node.assetUrl?.contains(q, ignoreCase = true) == true) ||
                (node.externalSrc?.contains(q, ignoreCase = true) == true)
            ) return true
            return node.children.any { hasMatchingDescendant(it) }
        }

        fun walk(nodes: List<SandboxLayoutNode>, depth: Int, ancestorHidden: Boolean) {
            nodes.forEach { node ->
                val selfHidden = !node.isVisible || (node.id in hiddenNodeIds)
                val nextAncestorHidden = ancestorHidden || selfHidden
                if (q.isEmpty()) {
                    out += Triple(node, depth, ancestorHidden)
                    if (node.children.isNotEmpty() && node.id in expandedIds) {
                        walk(node.children, depth + 1, nextAncestorHidden)
                    }
                } else if (hasMatchingDescendant(node)) {
                    out += Triple(node, depth, ancestorHidden)
                    if (node.children.isNotEmpty()) {
                        walk(node.children, depth + 1, nextAncestorHidden)
                    }
                }
            }
        }

        walk(page.rootNodes, 0, false)
        out
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(spacing.small)) {
            // 标题 + 常规图层微按钮工具栏
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(Res.string.sandbox_layers_title, allFlatNodes.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                AppIconButton(
                    onClick = { expandedIds = allExpandableIds },
                    imageVector = Icons.Default.UnfoldMore,
                    tooltip = stringResource(Res.string.sandbox_json_expand_all),
                    tier = AppIconButtonTier.COMPACT
                )
                AppIconButton(
                    onClick = { expandedIds = emptySet() },
                    imageVector = Icons.Default.UnfoldLess,
                    tooltip = stringResource(Res.string.sandbox_json_collapse_all),
                    tier = AppIconButtonTier.COMPACT
                )
                AppIconButton(
                    onClick = { onSetAllNodesVisibility(!areAllVisible) },
                    imageVector = if (areAllVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    tooltip = if (areAllVisible) {
                        stringResource(Res.string.sandbox_layers_hide_all)
                    } else {
                        stringResource(Res.string.sandbox_layers_show_all)
                    },
                    tier = AppIconButtonTier.COMPACT,
                    tint = if (areAllVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(spacing.extraSmall))

            // 常规搜索过滤栏
            AppSearchField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = stringResource(Res.string.sandbox_layout_search_nodes),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(spacing.extraSmall))

            // 页面统计概览胶囊卡
            Surface(
                color = MaterialTheme.colorScheme.cardBackground,
                border = BorderStroke(
                    spacing.sandboxThinBorderWidth,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                shape = AppShapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.sandboxBadgePaddingV)
                ) {
                    Text(
                        text = stringResource(Res.string.sandbox_layout_nodes_count, allFlatNodes.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (missingNodes.isNotEmpty()) {
                        Surface(
                            color = missingColor.copy(alpha = 0.14f),
                            shape = AppShapes.extraSmall
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sandboxTreeRowSpacing),
                                modifier = Modifier.padding(
                                    horizontal = spacing.sandboxBadgePaddingH,
                                    vertical = spacing.sandboxBadgePaddingV
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BrokenImage,
                                    contentDescription = null,
                                    tint = missingColor,
                                    modifier = Modifier.size(spacing.iconMicroSize)
                                )
                                Text(
                                    text = stringResource(Res.string.sandbox_layout_missing_assets_title, missingNodes.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = missingColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.successContainer,
                            shape = AppShapes.extraSmall
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.sandboxTreeRowSpacing),
                                modifier = Modifier.padding(
                                    horizontal = spacing.sandboxBadgePaddingH,
                                    vertical = spacing.sandboxBadgePaddingV
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.success,
                                    modifier = Modifier.size(spacing.iconMicroSize)
                                )
                                Text(
                                    text = stringResource(Res.string.sandbox_layout_all_assets_ok),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.success
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.extraSmall))

            // 树形图层列表
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(end = spacing.sandboxTreeScrollbarClearance),
                    verticalArrangement = Arrangement.spacedBy(spacing.sandboxTreeRowSpacing),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(visibleTreeRows, key = { it.first.id }) { (node, depth, ancestorHidden) ->
                        val isSelected = node.id == selectedNodeId
                        val isSelfHidden = !node.isVisible || (node.id in hiddenNodeIds)
                        val isEffectiveHidden = ancestorHidden || isSelfHidden
                        val isMissing = node.isAssetMissing
                        val hasExternalSrc = !node.externalSrc.isNullOrBlank() || !node.targetPageId.isNullOrBlank()
                        val hasControllerLink = node.controllerBindings.isNotEmpty() || !node.relatedController.isNullOrBlank()
                        val hasChildren = node.children.isNotEmpty()
                        val isExpanded = node.id in expandedIds || searchQuery.isNotBlank()
                        val rowShape = AppShapes.extraSmall

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(rowShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.selectedBackground else Color.Transparent
                                )
                                .border(
                                    width = if (isSelected) spacing.sandboxThinBorderWidth else spacing.sandboxThinBorderWidth * 0f,
                                    color = if (isSelected) MaterialTheme.colorScheme.selectedBorder.copy(alpha = 0.65f) else Color.Transparent,
                                    shape = rowShape
                                )
                                .combinedClickable(
                                    onClick = { onSelectNode(node.id) },
                                    onDoubleClick = {
                                        onSelectNode(node.id)
                                        if (hasExternalSrc) {
                                            onOpenExternalSrc(node)
                                        } else if (hasChildren && searchQuery.isBlank()) {
                                            expandedIds = if (node.id in expandedIds) expandedIds - node.id else expandedIds + node.id
                                        }
                                    }
                                )
                                .let { mod ->
                                    if (hasExternalSrc) {
                                        mod.tip(
                                            stringResource(
                                                Res.string.sandbox_src_double_click_tip,
                                                node.externalSrc ?: node.targetPageId.orEmpty()
                                            )
                                        )
                                    } else mod
                                }
                                .padding(
                                    start = spacing.extraSmall + spacing.sandboxTreeIndentStep * depth.coerceAtMost(6),
                                    end = spacing.extraSmall,
                                    top = spacing.sandboxBadgePaddingV,
                                    bottom = spacing.sandboxBadgePaddingV
                                )
                        ) {
                            if (hasChildren) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(spacing.iconButtonMicroSize)
                                        .clip(rowShape)
                                        .combinedClickable(
                                            onClick = {
                                                expandedIds = if (node.id in expandedIds) {
                                                    expandedIds - node.id
                                                } else {
                                                    expandedIds + node.id
                                                }
                                            }
                                        )
                                ) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(spacing.iconMicroSize)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(spacing.iconButtonMicroSize))
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (isEffectiveHidden) 0.4f else 1f)
                            ) {
                                Text(
                                    text = node.nodeType.uppercase().take(4),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    color = if (isMissing) {
                                        missingColor
                                    } else {
                                        MaterialTheme.colorScheme.sandboxFrameColor(node.nodeType)
                                    },
                                    modifier = Modifier.width(spacing.sandboxNodeTypeTagWidth)
                                )
                                Text(
                                    text = node.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isMissing) missingColor else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (hasExternalSrc) {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = null,
                                    tint = relationColor,
                                    modifier = Modifier
                                        .padding(end = spacing.extraSmall)
                                        .size(spacing.iconMicroSize)
                                )
                            }
                            if (hasControllerLink) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = controllerColor,
                                    modifier = Modifier
                                        .padding(end = spacing.extraSmall)
                                        .size(spacing.iconMicroSize)
                                )
                            }
                            if (isMissing) {
                                Icon(
                                    imageVector = Icons.Default.BrokenImage,
                                    contentDescription = null,
                                    tint = missingColor,
                                    modifier = Modifier
                                        .padding(end = spacing.extraSmall)
                                        .size(spacing.iconMicroSize)
                                )
                            }

                            // 单行眼睛显隐切换（常规图层工具按钮）
                            AppIconButton(
                                onClick = { onToggleNodeVisibility(node.id) },
                                imageVector = if (isSelfHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                tooltip = stringResource(Res.string.sandbox_layers_toggle_vis),
                                tier = AppIconButtonTier.MICRO,
                                tint = if (isSelfHidden) {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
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
