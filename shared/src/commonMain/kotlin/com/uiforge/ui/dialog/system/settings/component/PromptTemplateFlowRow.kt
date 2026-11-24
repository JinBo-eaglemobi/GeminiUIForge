package com.uiforge.ui.dialog.system.settings.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uiforge.manager.PromptMeta
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing

/**
 * 提示词模板横向流式选择群组组件 (PromptTemplateFlowRow)。
 *
 * 紧凑展示系统内置全量 13 个功能模板标签，对已自定义与当前选中模板做工业流线微边框与高光区分。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PromptTemplateFlowRow(
    metas: List<PromptMeta>,
    selectedMeta: PromptMeta,
    customizedMap: Map<String, Boolean>,
    onSelect: (PromptMeta) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        verticalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        modifier = modifier.fillMaxWidth()
    ) {
        metas.forEach { meta ->
            val isSelected = selectedMeta.id == meta.id
            val isCustomized = customizedMap[meta.id] == true

            Surface(
                modifier = Modifier
                    .clip(AppShapes.small)
                    .clickable { onSelect(meta) },
                shape = AppShapes.small,
                color = when {
                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    isCustomized -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                },
                border = BorderStroke(
                    width = if (isSelected) 1.dp else 0.8.dp,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isCustomized -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isCustomized) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(11.dp),
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                        )
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        text = meta.displayNameZh,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isCustomized -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}
