package com.uiforge.ui.uistudio.dialog.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.model.export.PreviewUrlParam
import com.uiforge.model.export.UIExportConfig
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.SelectAllOutlinedTextField
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.cardBackground
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*

/**
 * 项目配置弹窗中的「运行预览 URL 参数」配置区块 (PreviewParamsConfigSection)。
 * 支持启用/停用、添加、删除与重置自定义 URL 查询参数，并随项目配置持久化缓存。
 */
@Composable
fun PreviewParamsConfigSection(
    params: List<PreviewUrlParam>,
    onParamsChange: (List<PreviewUrlParam>) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val theme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val cardShape = RoundedCornerShape(spacing.small)
    val previewShape = RoundedCornerShape(spacing.extraSmall)

    val queryPreview = remember(params) {
        UIExportConfig(previewParams = params).buildPreviewQueryString()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(theme.cardBackground)
            .border(1.dp, theme.outlineVariant.copy(alpha = 0.35f), cardShape)
            .padding(spacing.medium),
        verticalArrangement = Arrangement.spacedBy(spacing.small)
    ) {
        // 顶部标题与操作按钮行
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                Icon(
                    imageVector = Icons.Default.Link,
                    contentDescription = null,
                    tint = theme.onSurface,
                    modifier = Modifier.size(spacing.iconStandardSize)
                )
                Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                    Text(
                        text = stringResource(Res.string.project_config_preview_params_title),
                        style = typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.project_config_preview_params_desc),
                        style = typography.bodySmall,
                        color = theme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                AppButton(
                    onClick = { onParamsChange(UIExportConfig.defaultPreviewParams()) },
                    text = stringResource(Res.string.project_config_preview_params_reset),
                    icon = Icons.Default.RestartAlt,
                    tier = AppButtonTier.COMPACT,
                    variant = AppButtonVariant.GHOST,
                    tooltip = stringResource(Res.string.project_config_preview_params_reset_tip)
                )
                AppButton(
                    onClick = { onParamsChange(params + PreviewUrlParam(key = "", value = "", enabled = true)) },
                    text = stringResource(Res.string.project_config_preview_params_add),
                    icon = Icons.Default.Add,
                    tier = AppButtonTier.COMPACT,
                    variant = AppButtonVariant.OUTLINED,
                    tooltip = stringResource(Res.string.project_config_preview_params_add_tip)
                )
            }
        }

        if (params.isEmpty()) {
            Text(
                text = stringResource(Res.string.project_config_preview_params_empty),
                style = typography.bodySmall,
                color = theme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = spacing.extraSmall)
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                params.forEachIndexed { index, param ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.small)
                    ) {
                        Checkbox(
                            checked = param.enabled,
                            onCheckedChange = { checked ->
                                val next = params.toMutableList()
                                next[index] = param.copy(enabled = checked)
                                onParamsChange(next)
                            },
                            modifier = Modifier.tip(stringResource(Res.string.project_config_preview_params_enable_tip))
                        )

                        SelectAllOutlinedTextField(
                            value = param.key,
                            onValueChange = { newKey ->
                                val next = params.toMutableList()
                                next[index] = param.copy(key = newKey)
                                onParamsChange(next)
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(Res.string.project_config_preview_params_key_hint),
                                    style = typography.bodySmall
                                )
                            },
                            singleLine = true,
                            textStyle = typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.weight(1f)
                        )

                        Text(
                            text = "=",
                            style = typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            color = theme.onSurfaceVariant
                        )

                        SelectAllOutlinedTextField(
                            value = param.value,
                            onValueChange = { newVal ->
                                val next = params.toMutableList()
                                next[index] = param.copy(value = newVal)
                                onParamsChange(next)
                            },
                            placeholder = {
                                Text(
                                    text = stringResource(Res.string.project_config_preview_params_value_hint),
                                    style = typography.bodySmall
                                )
                            },
                            singleLine = true,
                            textStyle = typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.weight(1f)
                        )

                        AppIconButton(
                            imageVector = Icons.Default.DeleteOutline,
                            onClick = {
                                val next = params.toMutableList()
                                next.removeAt(index)
                                onParamsChange(next)
                            },
                            tier = AppIconButtonTier.COMPACT,
                            tint = theme.error,
                            tooltip = stringResource(Res.string.project_config_preview_params_delete_tip)
                        )
                    }
                }
            }
        }

        // 实时查询后缀预览条
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(previewShape)
                .background(theme.surface.copy(alpha = 0.7f))
                .border(1.dp, theme.outlineVariant.copy(alpha = 0.25f), previewShape)
                .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.project_config_preview_params_preview_label),
                style = typography.labelSmall,
                color = theme.onSurfaceVariant
            )
            Text(
                text = if (queryPreview.isNotEmpty()) "?$queryPreview" else stringResource(Res.string.project_config_preview_params_preview_none),
                style = typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = if (queryPreview.isNotEmpty()) theme.primary else theme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
