package com.uiforge.ui.uistudio.dialog.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uiforge.model.export.AtlasMetadataFormat
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.cardBackground
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*

/**
 * 导出配置弹窗中的图集打包设置区块组件 (AtlasExportConfigSection)。
 *
 * 采用 Unity 3D / Figma 工业中性深炭灰风格，提供：
 * 1. 「合并导出为图集」总开关（默认关闭，向后兼容散图导出）；
 * 2. 展开后的高级参数：图集上限 (1024 / 2048 / 4096 px，超出自动分页)、切片间距 (0 / 2 / 4 px)、
 *    「启用 NPOT」开关（开启为紧凑 NPOT 尺寸，关闭为对齐 2 的幂次方 POT）、以及描述文件格式 (JSON / libGDX .atlas)。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AtlasExportConfigSection(
    packAtlas: Boolean,
    onPackAtlasChange: (Boolean) -> Unit,
    atlasMaxSize: Int,
    onAtlasMaxSizeChange: (Int) -> Unit,
    atlasPadding: Int,
    onAtlasPaddingChange: (Int) -> Unit,
    atlasPowerOfTwo: Boolean,
    onAtlasPowerOfTwoChange: (Boolean) -> Unit,
    atlasMetadataFormat: AtlasMetadataFormat,
    onAtlasMetadataFormatChange: (AtlasMetadataFormat) -> Unit,
    atlasSingleMetadata: Boolean,
    onAtlasSingleMetadataChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val theme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val cardShape = RoundedCornerShape(spacing.small)
    val chipShape = RoundedCornerShape(spacing.extraSmall)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(theme.cardBackground)
            .border(1.dp, theme.outlineVariant.copy(alpha = 0.35f), cardShape)
            .padding(spacing.medium),
        verticalArrangement = Arrangement.spacedBy(spacing.small)
    ) {
        // 顶部总开关行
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
                    imageVector = Icons.Default.GridView,
                    contentDescription = null,
                    tint = theme.onSurface,
                    modifier = Modifier.size(spacing.iconStandardSize)
                )
                Column(verticalArrangement = Arrangement.spacedBy(spacing.inspectorFieldPaddingVertical)) {
                    Text(
                        text = stringResource(Res.string.export_atlas_toggle_label),
                        style = typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.export_atlas_toggle_desc),
                        style = typography.bodySmall,
                        color = theme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = packAtlas,
                onCheckedChange = onPackAtlasChange
            )
        }

        // 展开后的精细图集参数区
        AnimatedVisibility(visible = packAtlas) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.extraSmall),
                verticalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                HorizontalDivider(color = theme.outlineVariant.copy(alpha = 0.25f))

                // 第一行：图集上限 + 切片间距
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 图集上限选项
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap)
                    ) {
                        Text(
                            text = stringResource(Res.string.export_atlas_max_size_label),
                            style = typography.labelMedium,
                            color = theme.onSurfaceVariant,
                            modifier = Modifier.width(spacing.inspectorLabelWidth)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap),
                            verticalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap)
                        ) {
                            listOf(1024, 2048, 4096).forEach { sizeOption ->
                                val selected = atlasMaxSize == sizeOption
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = spacing.inspectorChipHeight)
                                        .clip(chipShape)
                                        .background(if (selected) theme.selectedBackground else theme.surfaceVariant.copy(alpha = 0.4f))
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) theme.selectedBorder else theme.outlineVariant.copy(alpha = 0.3f),
                                            shape = chipShape
                                        )
                                        .clickable { onAtlasMaxSizeChange(sizeOption) }
                                        .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${sizeOption}px",
                                        style = typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) theme.onSurface else theme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 切片间距选项
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap)
                    ) {
                        Text(
                            text = stringResource(Res.string.export_atlas_padding_label),
                            style = typography.labelMedium,
                            color = theme.onSurfaceVariant,
                            modifier = Modifier.width(spacing.inspectorLabelWidth)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap),
                            verticalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap)
                        ) {
                            listOf(0, 2, 4).forEach { padOption ->
                                val selected = atlasPadding == padOption
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = spacing.inspectorChipHeight)
                                        .clip(chipShape)
                                        .background(if (selected) theme.selectedBackground else theme.surfaceVariant.copy(alpha = 0.4f))
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) theme.selectedBorder else theme.outlineVariant.copy(alpha = 0.3f),
                                            shape = chipShape
                                        )
                                        .clickable { onAtlasPaddingChange(padOption) }
                                        .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${padOption}px",
                                        style = typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) theme.onSurface else theme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 第二行：描述格式 + 启用 NPOT 开关
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.medium),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 描述格式选择
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap)
                    ) {
                        Text(
                            text = stringResource(Res.string.export_atlas_meta_format_label),
                            style = typography.labelMedium,
                            color = theme.onSurfaceVariant,
                            modifier = Modifier.width(spacing.inspectorLabelWidth)
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap),
                            verticalArrangement = Arrangement.spacedBy(spacing.inspectorControlGap)
                        ) {
                            listOf(
                                AtlasMetadataFormat.JSON to stringResource(Res.string.export_atlas_meta_json),
                                AtlasMetadataFormat.LIBGDX_ATLAS to stringResource(Res.string.export_atlas_meta_libgdx)
                            ).forEach { (fmt, label) ->
                                val selected = atlasMetadataFormat == fmt
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = spacing.inspectorChipHeight)
                                        .clip(chipShape)
                                        .background(if (selected) theme.selectedBackground else theme.surfaceVariant.copy(alpha = 0.4f))
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) theme.selectedBorder else theme.outlineVariant.copy(alpha = 0.3f),
                                            shape = chipShape
                                        )
                                        .clickable { onAtlasMetadataFormatChange(fmt) }
                                        .padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) theme.onSurface else theme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 启用 NPOT 开关（作用于图集打包：开启=紧凑 NPOT，关闭=对齐 POT）
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.export_atlas_npot_label),
                                style = typography.labelMedium,
                                color = theme.onSurface
                            )
                            Text(
                                text = stringResource(Res.string.export_atlas_npot_desc),
                                style = typography.labelSmall,
                                color = theme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = !atlasPowerOfTwo,
                            onCheckedChange = { useNpot -> onAtlasPowerOfTwoChange(!useNpot) }
                        )
                    }
                }

                // 第三行：共用坐标配置开关（默认开启：1 个坐标文件 + 多张图集图片；关闭：每张图集图片 1 个坐标文件）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.export_atlas_single_meta_label),
                            style = typography.labelMedium,
                            color = theme.onSurface
                        )
                        Text(
                            text = stringResource(Res.string.export_atlas_single_meta_desc),
                            style = typography.labelSmall,
                            color = theme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = atlasSingleMetadata,
                        onCheckedChange = onAtlasSingleMetadataChange
                    )
                }
            }
        }
    }
}
