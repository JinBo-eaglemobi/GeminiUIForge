package com.uiforge.ui.dialog.mcp.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.format.FormatStringsInDatetimeFormats
import kotlinx.datetime.format.byUnicodePattern
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import com.uiforge.extend.copyOnClick

import com.uiforge.service.mcp.McpCommandDictionary
import com.uiforge.service.mcp.McpTrafficDirection
import com.uiforge.service.mcp.McpTrafficRecord
import com.uiforge.ui.component.markdown.AppMarkdownCodeBlock
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.inboundBadge
import com.uiforge.ui.theme.outboundBadge
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import com.uiforge.utils.looseJson
import com.uiforge.utils.unwrapJsonStringsForDisplay
import kotlin.time.Instant

/**
 * 单条通信报文项组件 (含【指令用途释义】与【Pretty Print 格式化美化 JSON】)
 * 遵循一文件一 Composable 规范。
 */
@OptIn(FormatStringsInDatetimeFormats::class)
@Composable
fun TrafficRecordItem(
    record: McpTrafficRecord,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isInbound = record.direction == McpTrafficDirection.INBOUND
    val dirColor = if (isInbound) MaterialTheme.colorScheme.inboundBadge else MaterialTheme.colorScheme.outboundBadge

    val timeStr = remember(record.timestamp) {
        Instant.fromEpochMilliseconds(record.timestamp)
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .format(LocalDateTime.Format {
                byUnicodePattern("HH:mm:ss.SSS")
            })
    }

    val commandDesc = remember(record.methodOrTool) {
        McpCommandDictionary.getCommandDescription(record.methodOrTool)
    }

    // 格式化 Pretty Print JSON (2 空格缩进，递归展开嵌套的 JSON 字符串供 UI 呈现)
    val prettyJson = remember(record.payloadJson) {
        try {
            if (record.payloadJson.isBlank() || record.payloadJson == "{}") {
                "{}"
            } else {
                val parsed = looseJson.parseToJsonElement(record.payloadJson)
                val displayElement = unwrapJsonStringsForDisplay(parsed)
                val prettyPrinter = Json {
                    prettyPrint = true
                    isLenient = true
                    ignoreUnknownKeys = true
                }
                prettyPrinter.encodeToString(JsonElement.serializer(), displayElement)
            }
        } catch (_: Exception) {
            record.payloadJson
        }
    }

    val lines = remember(prettyJson) {
        prettyJson.lines()
    }

    val lineCount = lines.size
    val lineNumWidth = remember(lineCount) {
        val digits = lineCount.toString().length
        // 至少 2 位字符宽度，每增加一位多 7.dp
        maxOf(24.dp, (digits * 7 + 10).dp)
    }

    val lineNumbersText = remember(lineCount) {
        (1..lineCount).joinToString("\n")
    }

    Card(
        shape = AppShapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (record.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = 0.4f
                ),
                shape = AppShapes.medium
            )
            .clip(AppShapes.medium)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 顶栏 Header 区域：仅此区域承担折叠与展开点击手势，与下方 JSON 区域彻底解耦
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AppShapes.medium)
                    .clickable { onToggle() }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        // 方向徽章
                        Surface(
                            shape = AppShapes.small,
                            color = dirColor.copy(alpha = 0.15f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isInbound) Icons.AutoMirrored.Filled.ArrowForward else Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = null,
                                    tint = dirColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isInbound) "INBOUND" else "OUTBOUND",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = dirColor,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        Spacer(Modifier.width(10.dp))

                        Text(
                            text = record.methodOrTool,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            // 点击即复制指令名（复用项目剪贴板规范扩展；内层 clickable 优先消费点击，不冒泡触发 Header 折叠）
                            modifier = Modifier
                                .copyOnClick(record.methodOrTool, "已复制指令名: ${record.methodOrTool}")
                                .tip("点击复制指令名")
                        )

                        if (record.clientName != null) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = AppShapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = record.clientName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    fontSize = 10.sp
                                )
                            }
                        }

                        if (record.durationMs != null) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = AppShapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Text(
                                    text = "${record.durationMs}ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = timeStr,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = record.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (record.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (isExpanded) 10 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    Spacer(Modifier.height(8.dp))

                    // 【指令用途解释卡片】
                    Surface(
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.selectedBackground,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "【指令用途】: $commandDesc",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // 统一接入 AppMarkdownCodeBlock（自带行号、JSON 节点作用域折叠、一键折叠全部节点与复制按钮）
                    AppMarkdownCodeBlock(
                        code = prettyJson,
                        language = "json",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
