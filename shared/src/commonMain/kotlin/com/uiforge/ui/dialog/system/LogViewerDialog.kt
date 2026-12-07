package com.uiforge.ui.dialog.system

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uiforge.ui.common.ScrollEdgeNavConfig
import com.uiforge.ui.common.VerticalScrollbarAdapter
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppIconButtonVariant
import com.uiforge.ui.component.dialog.AppDraggableDialog
import com.uiforge.ui.component.dialog.draggableDialogHandle
import com.uiforge.ui.component.dialog.rememberDraggableDialogState
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import kotlinx.coroutines.launch
import com.uiforge.utils.getPlatformLogDirectory
import com.uiforge.utils.streamLocalFileLines
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.action_close
import uiforge.composeapp.generated.resources.log_viewer_empty
import uiforge.composeapp.generated.resources.log_viewer_load_failed
import uiforge.composeapp.generated.resources.log_viewer_loading
import uiforge.composeapp.generated.resources.log_viewer_refresh
import uiforge.composeapp.generated.resources.log_viewer_title
import uiforge.composeapp.generated.resources.traffic_sort_time_asc
import uiforge.composeapp.generated.resources.traffic_sort_time_desc

/**
 * 系统日志查看器对话框
 * 用于展示应用运行期间产生的本地日志文件，支持实时刷新、分级过滤、正序/倒序切换和智能滚动
 *
 * @param onDismiss 关闭对话框的回调
 */
@Composable
fun LogViewerDialog(
    onDismiss: () -> Unit
) {
    // 当前选中的日志级别过滤条件 (ALL, INFO, ERROR)
    var selectedLevel by remember { mutableStateOf("ALL") }
    // 默认倒序显示（最新日志在最顶部），支持一键切换正序/倒序
    var isDescending by remember { mutableStateOf(true) }
    // 缓存原始按时间正序聚合的日志条目（每条包含首行及紧随的堆栈续行，倒序时不打散堆栈顺序）
    val rawEntries = remember { mutableStateListOf<List<String>>() }
    // 标识是否正在读取日志文件
    var isLoading by remember { mutableStateOf(false) }
    // 加载日志过程中的错误信息，为 null 表示正常
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val coroutineScope = rememberCoroutineScope()
    // 管理日志列表的滚动状态
    val listState = rememberLazyListState()

    // 根据排序方向实时派生展示行列表（切换正序/倒序无需重新读盘）
    val displayLines by remember(isDescending) {
        derivedStateOf {
            if (isDescending) {
                rawEntries.asReversed().flatten()
            } else {
                rawEntries.flatten()
            }
        }
    }

    // 智能锁定逻辑：
    // - 倒序模式：处于顶部附近（firstVisibleItemIndex <= 1）视为锁定最新日志；
    // - 正序模式：处于底部附近（lastVisibleItem.index >= totalItems - 2）视为锁定最新日志。
    val isAtLatestEdge by remember(isDescending) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems == 0) {
                true
            } else if (isDescending) {
                listState.firstVisibleItemIndex <= 1
            } else {
                val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
                lastVisibleItem != null && lastVisibleItem.index >= totalItems - 2
            }
        }
    }

    // 核心自动滚动触发器：当展示行数变化且用户位于最新端时，保持在最新日志处
    LaunchedEffect(displayLines.size, isDescending) {
        if (isAtLatestEdge && displayLines.isNotEmpty()) {
            val targetIndex = if (isDescending) 0 else displayLines.size - 1
            listState.scrollToItem(targetIndex)
        }
    }

    // 切换排序方向时主动跳转至对应最新一端（倒序跳顶部，正序跳底部）
    LaunchedEffect(isDescending) {
        if (displayLines.isNotEmpty()) {
            val targetIndex = if (isDescending) 0 else displayLines.size - 1
            listState.scrollToItem(targetIndex)
        }
    }

    /**
     * 流式加载日志
     * 根据当前选定的级别读取对应的本地日志文件，按日志头时间戳聚合成条目并写入 rawEntries
     */
    fun loadLogs() {
        coroutineScope.launch {
            rawEntries.clear()
            errorMessage = null
            isLoading = true
            try {
                val logDir = getPlatformLogDirectory()
                val fileName = when (selectedLevel) {
                    "ERROR" -> "app_error.log"
                    "INFO" -> "app_info.log"
                    "COMMAND" -> "app_command.log"
                    else -> "app_debug.log"
                }

                // 使用封装的流式读取工具，避免一次性加载超大日志文件导致内存溢出
                val currentEntry = mutableListOf<String>()
                var isCurrentEntryMatched = false
                fun flushEntry() {
                    if (currentEntry.isNotEmpty() && isCurrentEntryMatched) {
                        rawEntries.add(currentEntry.toList())
                    }
                    currentEntry.clear()
                    isCurrentEntryMatched = false
                }

                streamLocalFileLines("$logDir/$fileName") { chunk ->
                    chunk.forEach { line ->
                        // 新日志条目以 `[`（如 `[2026-...]`）或分隔线 `---` 开头；堆栈续行紧跟所属条目
                        val isNewEntryStart = line.startsWith("[") || line.startsWith("---")
                        if (isNewEntryStart) {
                            flushEntry()
                            isCurrentEntryMatched = selectedLevel == "ALL" ||
                                line.contains("[$selectedLevel]") ||
                                line.startsWith("---")
                            currentEntry.add(line)
                        } else {
                            if (currentEntry.isEmpty()) {
                                isCurrentEntryMatched = selectedLevel == "ALL" || line.contains("[$selectedLevel]")
                            }
                            currentEntry.add(line)
                        }
                    }
                }
                flushEntry()

                if (rawEntries.isEmpty()) {
                    errorMessage = getString(Res.string.log_viewer_empty)
                }
            } catch (e: Exception) {
                errorMessage = getString(Res.string.log_viewer_load_failed, e.message ?: "")
            } finally {
                isLoading = false
            }
        }
    }

    // 当日志级别切换时，重新加载日志
    LaunchedEffect(selectedLevel) {
        loadLogs()
    }

    val spacing = LocalAppSpacing.current
    val draggableState = rememberDraggableDialogState()

    AppDraggableDialog(onDismissRequest = onDismiss, state = draggableState) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.8f).fillMaxHeight(0.8f),
            shape = AppShapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = spacing.small
        ) {
            Column(Modifier.fillMaxSize().padding(spacing.medium)) {
                // 顶部标题与控制操作栏
                Row(
                    modifier = Modifier.fillMaxWidth().draggableDialogHandle(draggableState),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                        Text(stringResource(Res.string.log_viewer_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(stringResource(Res.string.log_viewer_loading), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                    ) {
                        val refreshText = stringResource(Res.string.log_viewer_refresh)
                        val closeText = stringResource(Res.string.action_close)
                        AppIconButton(
                            onClick = { loadLogs() },
                            imageVector = Icons.Default.Refresh,
                            contentDescription = refreshText,
                            tooltip = refreshText,
                            tier = AppIconButtonTier.STANDARD,
                            variant = AppIconButtonVariant.GHOST
                        )
                        AppIconButton(
                            onClick = onDismiss,
                            imageVector = Icons.Default.Close,
                            contentDescription = closeText,
                            tooltip = closeText,
                            tier = AppIconButtonTier.STANDARD,
                            variant = AppIconButtonVariant.GHOST
                        )
                    }
                }

                Spacer(Modifier.height(spacing.small))

                // 过滤器与排序切换栏：左侧级别过滤 Chip，右侧正序/倒序切换按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                        listOf("ALL", "INFO", "ERROR", "COMMAND").forEach { level ->
                            FilterChip(
                                selected = selectedLevel == level,
                                onClick = { selectedLevel = level },
                                label = { Text(level) }
                            )
                        }
                    }

                    AppButton(
                        text = stringResource(if (isDescending) Res.string.traffic_sort_time_desc else Res.string.traffic_sort_time_asc),
                        onClick = { isDescending = !isDescending },
                        tier = AppButtonTier.COMPACT,
                        variant = AppButtonVariant.OUTLINED,
                        icon = if (isDescending) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                        tooltip = stringResource(if (isDescending) Res.string.traffic_sort_time_asc else Res.string.traffic_sort_time_desc)
                    )
                }

                Spacer(Modifier.height(spacing.medium))

                // 日志核心显示区域 (深色背景，代码风格)
                Box(Modifier.weight(1f).fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLowest, AppShapes.medium)) {
                    if (errorMessage != null) {
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(spacing.medium).align(Alignment.Center))
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // 主列表：包含 SelectionContainer 以允许用户选中文本复制
                            SelectionContainer(Modifier.fillMaxSize()) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize().padding(spacing.small).padding(end = spacing.medium)
                                ) {
                                    items(displayLines.size) { index ->
                                        val line = displayLines[index]
                                        // 根据日志标签着色增强可读性 (100% 走 M3 颜色系统)
                                        val color = when {
                                            line.contains("[ERROR]") -> MaterialTheme.colorScheme.error
                                            line.contains("[INFO]") -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Text(
                                            text = line,
                                            color = color,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            modifier = Modifier.padding(vertical = 1.dp)
                                        )
                                    }
                                }
                            }

                            // 垂直滚动条适配器，关联当前 listState，并开启一键直达首尾胶囊
                            VerticalScrollbarAdapter(
                                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = spacing.extraSmall, top = spacing.extraSmall, bottom = spacing.extraSmall),
                                scrollState = listState,
                                edgeNav = ScrollEdgeNavConfig(
                                    alignment = Alignment.BottomEnd,
                                    modifier = Modifier.padding(end = spacing.medium, bottom = spacing.medium)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
