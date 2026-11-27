package com.uiforge.ui.uistudio.dialog.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.ui.common.VerticalScrollbarAdapter
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.warning
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*

/**
 * 游戏工程激活流水线进度与流式终端日志控制台组件。
 *
 * 支持实时展示构建步骤、线性进度条、一键复制全部终端日志以及全屏/常规高度切换。
 */
@Composable
fun ActivationLogConsole(
    isActivating: Boolean,
    currentStep: Int,
    totalSteps: Int,
    statusMessage: String,
    logs: List<String>,
    isConsoleFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onCopyLogs: (String, String) -> Unit,
    logListState: LazyListState,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current

    AnimatedVisibility(
        visible = isActivating || logs.isNotEmpty(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isActivating) {
                            stringResource(Res.string.game_activation_console_progress, currentStep, totalSteps)
                        } else {
                            stringResource(Res.string.game_activation_console_done)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                ) {
                    if (logs.isNotEmpty()) {
                        val copySuccessMsg = stringResource(Res.string.game_activation_console_copy_success)
                        AppIconButton(
                            imageVector = Icons.Default.ContentCopy,
                            onClick = {
                                val allLogs = logs.joinToString("\n")
                                onCopyLogs(allLogs, copySuccessMsg)
                            },
                            tier = AppIconButtonTier.COMPACT,
                            tooltip = stringResource(Res.string.game_activation_console_copy_all)
                        )
                    }
                    AppIconButton(
                        imageVector = if (isConsoleFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        onClick = onToggleFullscreen,
                        tier = AppIconButtonTier.COMPACT,
                        tooltip = if (isConsoleFullscreen) {
                            stringResource(Res.string.game_activation_console_exit_fullscreen)
                        } else {
                            stringResource(Res.string.game_activation_console_fullscreen)
                        }
                    )
                }
            }

            if (isActivating) {
                LinearProgressIndicator(
                    progress = { (currentStep.toFloat() / totalSteps.toFloat()).coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(spacing.inspectorRowSpacing)
                        .clip(RoundedCornerShape(spacing.extraSmall))
                )
            }

            val consoleHeight = if (isConsoleFullscreen) spacing.dialogConfigWidth else spacing.dialogListMaxHeight
            val consoleShape = RoundedCornerShape(spacing.codeBlockCornerRadius)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(consoleHeight)
                    .clip(consoleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, consoleShape)
            ) {
                SelectionContainer(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = logListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = spacing.small, vertical = spacing.inspectorRowSpacing)
                            .padding(end = spacing.medium),
                        verticalArrangement = Arrangement.spacedBy(spacing.inspectorFieldPaddingVertical)
                    ) {
                        items(logs) { logLine ->
                            Text(
                                text = logLine,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = when {
                                    logLine.contains("ERR") || logLine.contains("失败") -> MaterialTheme.colorScheme.error
                                    logLine.contains("WARN") -> MaterialTheme.colorScheme.warning
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }

                VerticalScrollbarAdapter(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(),
                    scrollState = logListState
                )
            }
        }
    }
}
