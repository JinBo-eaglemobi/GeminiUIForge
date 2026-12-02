package com.uiforge.ui.sandbox.component

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uiforge.model.sandbox.MarkdownHeadingItem
import com.uiforge.model.sandbox.SandboxDocumentTab
import com.uiforge.ui.common.ScrollEdgeNavConfig
import com.uiforge.ui.common.VerticalScrollbarAdapter
import com.uiforge.ui.component.AppSearchField
import com.uiforge.ui.component.VerticalSplitter
import com.uiforge.ui.component.markdown.AppMarkdown
import com.uiforge.ui.theme.LocalAppSpacing
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.sandbox_md_outline_empty
import uiforge.composeapp.generated.resources.sandbox_md_outline_search
import uiforge.composeapp.generated.resources.sandbox_md_outline_title

/**
 * 沙盒 Markdown 双栏渲染与标题导航面板。
 *
 * 左侧复用全局 [AppMarkdown] 渲染完整文档（带滚动条与首尾直达）；
 * 右侧展示层级化标题大纲列表，支持搜索过滤、点击平滑跳转以及滚动同步高亮当前章节。
 */
@Composable
fun SandboxMarkdownPane(
    tab: SandboxDocumentTab,
    onSelectHeading: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val scope = rememberCoroutineScope()
    val docScrollState = rememberScrollState()
    val outlineListState = rememberLazyListState()

    var outlineWidthDp by remember { mutableFloatStateOf(290f) }
    var searchQuery by remember { mutableStateOf("") }

    val headings = tab.markdownHeadings
    val filteredHeadings = remember(headings, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) headings
        else headings.filter { it.title.contains(q, ignoreCase = true) }
    }

    // 滚动正文时自动追踪当前所处章节标题
    LaunchedEffect(docScrollState.value, docScrollState.maxValue, headings) {
        if (headings.isEmpty() || docScrollState.maxValue <= 0) return@LaunchedEffect
        val currentRatio = docScrollState.value.toFloat() / docScrollState.maxValue.toFloat()
        val matched = headings.lastOrNull { it.scrollRatio <= currentRatio + 0.03f } ?: headings.firstOrNull()
        if (matched != null && matched.id != tab.activeHeadingId) {
            onSelectHeading(matched.id)
        }
    }

    Row(modifier = modifier.fillMaxSize()) {
        // 左侧：Markdown 完整文档正文视图
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(docScrollState)
                    .padding(horizontal = spacing.large, vertical = spacing.medium)
                    .padding(end = 12.dp)
            ) {
                SelectionContainer {
                    AppMarkdown(
                        content = tab.rawText,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            VerticalScrollbarAdapter(
                scrollState = docScrollState,
                edgeNav = ScrollEdgeNavConfig.DEFAULT,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(vertical = spacing.extraSmall)
            )
        }

        // 垂直调宽分割条
        VerticalSplitter(
            onDrag = { deltaDp ->
                outlineWidthDp = (outlineWidthDp - deltaDp).coerceIn(220f, 460f)
            }
        )

        // 右侧：标题大纲列表
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .width(outlineWidthDp.dp)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(spacing.small)) {
                Text(
                    text = stringResource(Res.string.sandbox_md_outline_title, headings.size),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(spacing.extraSmall))

                AppSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = stringResource(Res.string.sandbox_md_outline_search),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(spacing.extraSmall))

                if (filteredHeadings.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(Res.string.sandbox_md_outline_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        LazyColumn(
                            state = outlineListState,
                            contentPadding = PaddingValues(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredHeadings, key = { it.id }) { heading: MarkdownHeadingItem ->
                                val isActive = heading.id == tab.activeHeadingId
                                MarkdownOutlineItemRow(
                                    heading = heading,
                                    isActive = isActive,
                                    onClick = {
                                        onSelectHeading(heading.id)
                                        scope.launch {
                                            val maxScroll = docScrollState.maxValue
                                            if (maxScroll > 0) {
                                                val targetPx = (maxScroll * heading.scrollRatio)
                                                    .toInt()
                                                    .coerceIn(0, maxScroll)
                                                docScrollState.animateScrollTo(targetPx)
                                            }
                                        }
                                    }
                                )
                            }
                        }

                        VerticalScrollbarAdapter(
                            scrollState = outlineListState,
                            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}
