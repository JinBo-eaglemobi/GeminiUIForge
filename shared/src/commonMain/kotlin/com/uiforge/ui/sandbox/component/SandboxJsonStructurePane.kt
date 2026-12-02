package com.uiforge.ui.sandbox.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.extend.rememberClipboardAction
import com.uiforge.model.sandbox.SandboxDocumentTab
import com.uiforge.model.sandbox.SandboxJsonKind
import com.uiforge.model.sandbox.SandboxJsonNode
import com.uiforge.ui.common.VerticalScrollbarAdapter
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppSearchField
import com.uiforge.ui.component.VerticalSplitter
import com.uiforge.ui.component.markdown.AppMarkdownCodeBlock
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.cardBackground
import com.uiforge.ui.theme.sandboxJsonColor
import com.uiforge.ui.theme.selectedBackground
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.sandbox_json_collapse_all
import uiforge.composeapp.generated.resources.sandbox_json_copied
import uiforge.composeapp.generated.resources.sandbox_json_copy_value
import uiforge.composeapp.generated.resources.sandbox_json_expand_all
import uiforge.composeapp.generated.resources.sandbox_json_tree_search
import uiforge.composeapp.generated.resources.sandbox_json_tree_title

/**
 * 沙盒完整 JSON 结构双栏渲染面板。
 *
 * 左侧为可搜索、可逐层折叠/展开的交互式 JSON DOM 结构树；
 * 右侧复用 [AppMarkdownCodeBlock] 渲染带行号与作用域折叠的完整格式化 JSON 源码。
 */
@Composable
fun SandboxJsonStructurePane(
    tab: SandboxDocumentTab,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val copy = rememberClipboardAction()
    val copiedToast = stringResource(Res.string.sandbox_json_copied)

    var treeWidthDp by remember { mutableFloatStateOf(spacing.sandboxJsonTreeWidthDefault.value) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedNodeId by remember(tab.tabId) { mutableStateOf<String?>(null) }

    // 默认展开根节点与第 1 层子节点
    var expandedIds by remember(tab.tabId, tab.jsonTree) {
        val initial = mutableSetOf<String>()
        tab.jsonTree?.let { root ->
            initial += root.id
            root.children.forEach { child ->
                if (child.children.isNotEmpty()) initial += child.id
            }
        }
        mutableStateOf(initial.toSet())
    }

    val allExpandableIds = remember(tab.jsonTree) {
        val out = mutableSetOf<String>()
        fun collect(node: SandboxJsonNode) {
            if (node.children.isNotEmpty()) {
                out += node.id
                node.children.forEach { collect(it) }
            }
        }
        tab.jsonTree?.let { collect(it) }
        out.toSet()
    }

    val visibleRows = remember(tab.jsonTree, expandedIds, searchQuery) {
        val root = tab.jsonTree ?: return@remember emptyList()
        val q = searchQuery.trim()
        val out = mutableListOf<FlattenedJsonRow>()

        if (q.isEmpty()) {
            fun walk(node: SandboxJsonNode, depth: Int) {
                out += FlattenedJsonRow(node, depth)
                if (node.id in expandedIds) {
                    node.children.forEach { walk(it, depth + 1) }
                }
            }
            walk(root, 0)
        } else {
            fun walkFiltered(node: SandboxJsonNode, depth: Int) {
                val matchesSelf = node.key.contains(q, ignoreCase = true) ||
                    node.previewValue.contains(q, ignoreCase = true)
                val hasMatchingDescendant = hasJsonMatch(node, q)
                if (matchesSelf || hasMatchingDescendant) {
                    out += FlattenedJsonRow(node, depth)
                    node.children.forEach { walkFiltered(it, depth + 1) }
                }
            }
            walkFiltered(root, 0)
        }
        out
    }

    val listState = rememberLazyListState()

    Row(modifier = modifier.fillMaxSize()) {
        // 左侧：JSON 结构树浏览器
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .width(treeWidthDp.dp)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(spacing.small)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(Res.string.sandbox_json_tree_title),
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
                        onClick = {
                            expandedIds = tab.jsonTree?.id?.let { setOf(it) } ?: emptySet()
                        },
                        imageVector = Icons.Default.UnfoldLess,
                        tooltip = stringResource(Res.string.sandbox_json_collapse_all),
                        tier = AppIconButtonTier.COMPACT
                    )
                }

                Spacer(modifier = Modifier.height(spacing.extraSmall))
                AppSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = stringResource(Res.string.sandbox_json_tree_search),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(spacing.extraSmall))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(end = spacing.sandboxTreeScrollbarClearance),
                        verticalArrangement = Arrangement.spacedBy(spacing.sandboxTreeRowSpacing),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(visibleRows, key = { it.node.id }) { row ->
                            val node = row.node
                            val isExpandable = node.children.isNotEmpty()
                            val isExpanded = node.id in expandedIds || searchQuery.isNotBlank()
                            val isSelected = node.id == selectedNodeId

                            val typeColor = MaterialTheme.colorScheme.sandboxJsonColor(node.valueKind.name)
                            val typeTag = when (node.valueKind) {
                                SandboxJsonKind.OBJECT -> "{}"
                                SandboxJsonKind.ARRAY -> "[]"
                                SandboxJsonKind.STRING -> "Aa"
                                SandboxJsonKind.NUMBER -> "#"
                                SandboxJsonKind.BOOLEAN -> "T/F"
                                SandboxJsonKind.NULL -> "∅"
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AppShapes.extraSmall)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.selectedBackground
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        selectedNodeId = node.id
                                        if (isExpandable && searchQuery.isBlank()) {
                                            expandedIds = if (node.id in expandedIds) {
                                                expandedIds - node.id
                                            } else {
                                                expandedIds + node.id
                                            }
                                        }
                                    }
                                    .padding(
                                        start = spacing.extraSmall + spacing.sandboxTreeIndentStep * row.depth.coerceAtMost(8),
                                        end = spacing.extraSmall,
                                        top = spacing.sandboxBadgeCornerRadius,
                                        bottom = spacing.sandboxBadgeCornerRadius
                                    )
                            ) {
                                if (isExpandable) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(spacing.sandboxTreeArrowSpacerWidth)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.width(spacing.sandboxTreeArrowSpacerWidth))
                                }

                                Surface(
                                    color = typeColor.copy(alpha = 0.16f),
                                    shape = AppShapes.extraSmall,
                                    modifier = Modifier.padding(horizontal = spacing.extraSmall)
                                ) {
                                    Text(
                                        text = typeTag,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = typeColor,
                                        modifier = Modifier.padding(
                                            horizontal = spacing.sandboxTreePillPaddingH,
                                            vertical = spacing.sandboxTreePillPaddingV
                                        )
                                    )
                                }

                                Text(
                                    text = node.key,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ": ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = node.previewValue,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = typeColor.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                if (isSelected) {
                                    AppIconButton(
                                        onClick = {
                                            copy(node.rawCopyValue, copiedToast)
                                        },
                                        imageVector = Icons.Default.ContentCopy,
                                        tooltip = stringResource(Res.string.sandbox_json_copy_value),
                                        tier = AppIconButtonTier.MICRO
                                    )
                                }
                            }
                        }
                    }

                    VerticalScrollbarAdapter(
                        scrollState = listState,
                        modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                    )
                }

                // 底部选中节点 JSONPath 摘要条
                selectedNodeId?.let { path ->
                    Spacer(modifier = Modifier.height(spacing.extraSmall))
                    Surface(
                        color = MaterialTheme.colorScheme.cardBackground,
                        border = BorderStroke(spacing.sandboxHairlineBorderWidth, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        shape = AppShapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tip(path)
                    ) {
                        Text(
                            text = path,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(spacing.sandboxHeaderTagSpacing)
                        )
                    }
                }
            }
        }

        VerticalSplitter(
            onDrag = { deltaDp ->
                treeWidthDp = (treeWidthDp + deltaDp).coerceIn(
                    spacing.sandboxJsonTreeWidthMin.value,
                    spacing.sandboxJsonTreeWidthMax.value
                )
            }
        )

        // 右侧：完整格式化 JSON 代码块渲染（100% 垂直铺满视口，自带滚动条、行号与作用域折叠）
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
                .padding(spacing.small)
        ) {
            AppMarkdownCodeBlock(
                code = tab.formattedJson.ifBlank { tab.rawText },
                language = "json",
                fillAvailableHeight = true,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

private fun hasJsonMatch(node: SandboxJsonNode, q: String): Boolean {
    return node.children.any { child ->
        child.key.contains(q, ignoreCase = true) ||
            child.previewValue.contains(q, ignoreCase = true) ||
            hasJsonMatch(child, q)
    }
}
