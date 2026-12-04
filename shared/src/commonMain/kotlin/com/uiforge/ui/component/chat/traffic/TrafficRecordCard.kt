package com.uiforge.ui.component.chat.traffic

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uiforge.extend.rememberClipboardAction
import com.uiforge.formatTimestamp
import com.uiforge.model.chat.TrafficDirection
import com.uiforge.model.chat.TrafficRecord
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.markdown.AppMarkdownCodeBlock
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.badgeBackground
import com.uiforge.ui.theme.badgeContent
import com.uiforge.ui.theme.success
import com.uiforge.utils.unwrapJsonStringsForDisplay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*

private val prettyJsonParser = Json {
    prettyPrint = true
    prettyPrintIndent = "  "
    ignoreUnknownKeys = true
    isLenient = true
}

private fun formatJsonPretty(raw: String): String {
    val trimmed = raw.trim()
    if (!((trimmed.startsWith("{") && trimmed.endsWith("}")) || (trimmed.startsWith("[") && trimmed.endsWith("]")))) {
        return raw
    }
    return try {
        val element = prettyJsonParser.parseToJsonElement(trimmed)
        val unwrapped = unwrapJsonStringsForDisplay(element)
        prettyJsonParser.encodeToString(JsonElement.serializer(), unwrapped)
    } catch (_: Throwable) {
        raw
    }
}

/**
 * 单遍正则扫描提取 Base64 / Signature 并替换生成预览折叠文本
 */
private fun buildBase64FoldedText(
    prettyBody: String,
    foldedSigTipBuilder: (Int) -> String,
    foldedImgTipBuilder: (Int) -> String
): Pair<List<Pair<String, String>>, String> {
    val list = mutableListOf<Pair<String, String>>()
    val regex = Regex(""""(data|bytesBase64Encoded|signature|thought_signature)"\s*:\s*"([A-Za-z0-9+/=]{128,})"""")
    val text = regex.replace(prettyBody) { match ->
        val field = match.groupValues[1]
        val b64 = match.groupValues[2]
        list.add(field to b64)
        val sizeKb = (b64.length * 3 / 4) / 1024
        val isSig = field.equals("signature", ignoreCase = true) || field.equals("thought_signature", ignoreCase = true)
        val tip = if (isSig) foldedSigTipBuilder(sizeKb) else foldedImgTipBuilder(sizeKb)
        """"$field": "$tip""""
    }
    return list to text
}

/**
 * 单条原始通信档案卡片组件
 *
 * 核心性能保障：折叠状态下零 JSON 解析与零正则扫描，展开后按需渐进渲染。
 */
@Composable
fun TrafficRecordCard(
    record: TrafficRecord,
    defaultExpanded: Boolean = false,
    expandToggleVersion: Int = 0,
    onCopyRaw: () -> Unit,
    onInspectPayload: (payload: String, isSignature: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val copy = rememberClipboardAction()
    var isExpanded by remember { mutableStateOf(defaultExpanded) }

    LaunchedEffect(expandToggleVersion) {
        if (expandToggleVersion > 0) {
            isExpanded = defaultExpanded
        }
    }

    val isReq = record.direction == TrafficDirection.REQ
    val dirColor = if (isReq) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.success
    val dirText = stringResource(if (isReq) Res.string.traffic_dir_req else Res.string.traffic_dir_resp)

    // 报文体近似大小徽章（基于字符长度，零额外解析成本）
    val sizeLabel = remember(record.body) {
        val bytes = record.body.length
        if (bytes >= 1024 * 1024) {
            "~${bytes / 1024 / 1024}MB"
        } else {
            "~${(bytes / 1024).coerceAtLeast(1)}KB"
        }
    }

    Card(
        shape = AppShapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), AppShapes.medium)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(spacing.medium)) {
            // 卡片头部元数据行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AppShapes.small)
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    // 通信时间戳 (精确到毫秒)
                    val timeStr = remember(record.timestamp) {
                        formatTimestamp(record.timestamp, "HH:mm:ss.SSS")
                    }
                    Surface(
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                        modifier = Modifier.padding(end = spacing.small)
                    ) {
                        Text(
                            text = timeStr,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = spacing.extraSmall / 2)
                        )
                    }

                    // 轮次胶囊（若 roundIndex > 0）
                    if (record.roundIndex > 0) {
                        Surface(
                            shape = AppShapes.small,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = stringResource(Res.string.traffic_round_label, record.roundIndex),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall / 2)
                            )
                        }
                        Spacer(Modifier.width(spacing.extraSmall))
                    }

                    // 方向标识胶囊
                    Surface(
                        shape = AppShapes.small,
                        color = dirColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${record.seq.toString().padStart(4, '0')} $dirText",
                            style = MaterialTheme.typography.labelSmall,
                            color = dirColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall / 2)
                        )
                    }

                    // 大小徽章
                    Spacer(Modifier.width(spacing.extraSmall))
                    Surface(
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = sizeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = spacing.extraSmall / 2)
                        )
                    }

                    // 图像载荷徽章
                    val hasImagePayload = remember(record.body) {
                        record.body.contains("\"data\"") || record.body.contains("\"bytesBase64Encoded\"")
                    }
                    if (hasImagePayload) {
                        Spacer(Modifier.width(spacing.extraSmall))
                        Surface(
                            shape = AppShapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = spacing.extraSmall / 2)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    modifier = Modifier.size(spacing.iconMicroSize),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(Modifier.width(spacing.extraSmall / 2))
                                Text(
                                    text = stringResource(Res.string.traffic_badge_image),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // 思维签名徽章
                    val hasSignaturePayload = remember(record.body) {
                        record.body.contains("\"signature\"") || record.body.contains("\"thought_signature\"")
                    }
                    if (hasSignaturePayload) {
                        Spacer(Modifier.width(spacing.extraSmall))
                        Surface(
                            shape = AppShapes.small,
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = spacing.extraSmall / 2)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Psychology,
                                    contentDescription = null,
                                    modifier = Modifier.size(spacing.iconMicroSize),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Spacer(Modifier.width(spacing.extraSmall / 2))
                                Text(
                                    text = stringResource(Res.string.traffic_badge_signature),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }

                    if (record.model.isNotBlank()) {
                        Spacer(Modifier.width(spacing.small))
                        Text(
                            text = record.model,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
                ) {
                    AppIconButton(
                        onClick = onCopyRaw,
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(Res.string.traffic_copy_raw_tip),
                        tooltip = stringResource(Res.string.traffic_copy_raw_tip),
                        tier = AppIconButtonTier.COMPACT
                    )
                    AppIconButton(
                        onClick = { isExpanded = !isExpanded },
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(
                            if (isExpanded) Res.string.traffic_collapse_record_tip else Res.string.traffic_expand_record_tip
                        ),
                        tooltip = stringResource(
                            if (isExpanded) Res.string.traffic_collapse_record_tip else Res.string.traffic_expand_record_tip
                        ),
                        tier = AppIconButtonTier.COMPACT
                    )
                }
            }

            // 展开状态下第二排显示完整的请求地址行 (支持划选且不截断)
            if (isExpanded && record.url.isNotBlank()) {
                val copyUrlDoneMsg = stringResource(Res.string.traffic_copy_url_done)
                Spacer(Modifier.height(spacing.extraSmall))
                Surface(
                    shape = AppShapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.extraSmall / 2)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Link,
                            contentDescription = stringResource(Res.string.traffic_url_cd),
                            modifier = Modifier.size(spacing.iconCompactSize),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(spacing.small))
                        SelectionContainer(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.url,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.width(spacing.small))
                        AppIconButton(
                            onClick = { copy(record.url, copyUrlDoneMsg) },
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = stringResource(Res.string.traffic_copy_url_tip),
                            tooltip = stringResource(Res.string.traffic_copy_url_tip),
                            tier = AppIconButtonTier.MICRO,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 阶段业务标识胶囊
            if (record.stageTag.isNotBlank()) {
                Spacer(Modifier.height(spacing.extraSmall))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.extraSmall / 2)
                ) {
                    Surface(
                        shape = AppShapes.small,
                        color = MaterialTheme.colorScheme.badgeBackground
                    ) {
                        Text(
                            text = record.stageTag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.badgeContent,
                            modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = 1.dp)
                        )
                    }
                }
            }

            // 报文展开内容（仅在 isExpanded == true 时执行重计算与渲染）
            if (isExpanded) {
                Spacer(Modifier.height(spacing.small))

                val foldedSigTemplate = stringResource(Res.string.traffic_folded_sig_tip, 0).replace("0", "{SIZE}")
                val foldedImgTemplate = stringResource(Res.string.traffic_folded_img_tip, 0).replace("0", "{SIZE}")

                // 1. JSON 格式化与 Base64/Signature 折叠处理（惰性执行）
                val (foldedPayloadList, displayBodyText) = remember(record.body, foldedSigTemplate, foldedImgTemplate) {
                    val pretty = formatJsonPretty(record.body)
                    buildBase64FoldedText(
                        prettyBody = pretty,
                        foldedSigTipBuilder = { kb -> foldedSigTemplate.replace("{SIZE}", kb.toString()) },
                        foldedImgTipBuilder = { kb -> foldedImgTemplate.replace("{SIZE}", kb.toString()) }
                    )
                }

                // 2. 若包含折叠的 Base64 图像或思维签名，提供上下双向快捷点击按钮条
                val previewButtonsRow: @Composable (isBottomLocation: Boolean) -> Unit = { isBottomLocation ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(
                            top = if (isBottomLocation) spacing.small else 0.dp,
                            bottom = if (isBottomLocation) 0.dp else spacing.small
                        ),
                        horizontalArrangement = Arrangement.spacedBy(spacing.small),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        foldedPayloadList.forEachIndexed { idx, (field, payload) ->
                            val sizeKb = (payload.length * 3 / 4) / 1024
                            val isSig = field.equals("signature", ignoreCase = true) || field.equals("thought_signature", ignoreCase = true)
                            val icon = if (isSig) Icons.Default.Psychology else Icons.Default.Image
                            val label = if (isSig) {
                                stringResource(Res.string.traffic_btn_view_sig, idx + 1, sizeKb)
                            } else {
                                stringResource(Res.string.traffic_btn_preview_img, idx + 1, sizeKb)
                            }
                            val tooltip = stringResource(
                                when {
                                    isBottomLocation && isSig -> Res.string.traffic_tip_view_sig_bottom
                                    isBottomLocation -> Res.string.traffic_tip_preview_img_bottom
                                    isSig -> Res.string.traffic_tip_view_sig
                                    else -> Res.string.traffic_tip_preview_img
                                }
                            )
                            AppButton(
                                onClick = { onInspectPayload(payload, isSig) },
                                text = label,
                                icon = icon,
                                tier = AppButtonTier.COMPACT,
                                variant = AppButtonVariant.TONAL,
                                tooltip = tooltip,
                                shape = AppShapes.small
                            )
                        }
                    }
                }

                if (foldedPayloadList.isNotEmpty()) {
                    previewButtonsRow(false)
                }

                // 3. 统一接入高性能 AppMarkdownCodeBlock（提供行号、JSON 节点作用域折叠与一键复制）
                AppMarkdownCodeBlock(
                    code = displayBodyText,
                    language = "json",
                    modifier = Modifier.fillMaxWidth()
                )

                // 底部快捷预览按钮条（解决长报文向下滚动后顶部按钮脱出视口的体验死角）
                if (foldedPayloadList.isNotEmpty()) {
                    HorizontalDivider(
                        modifier = Modifier.padding(top = spacing.small),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    )
                    previewButtonsRow(true)
                }
            }
        }
    }
}
