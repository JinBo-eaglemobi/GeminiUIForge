package com.uiforge.ui.component.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*
import com.uiforge.formatTimestamp
import com.uiforge.model.ai.AiModelGroup
import com.uiforge.model.ai.AiModelInfo
import com.uiforge.model.ai.AiModelMeta
import com.uiforge.model.ai.AiModelResolver
import com.uiforge.service.ai.AiModelRegistry
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppIconButtonVariant
import com.uiforge.ui.component.AppMenu
import com.uiforge.ui.component.AppMenuTier
import com.uiforge.ui.component.ToastType
import com.uiforge.ui.component.tip
import com.uiforge.utils.Toast
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.badgeBackground
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder

/**
 * 通用 AI 对话模型选择下拉菜单（对齐公用旗舰卡片化 DropdownMenu 架构与响应式自适应布局）
 *
 * @param expanded 菜单是否展开
 * @param selectedModel 当前选中的 AI 模型
 * @param onModelSelected 选择模型后的回调
 * @param onDismissRequest 关闭菜单回调
 * @param anchorWidth 触发锚点按钮宽度（用于菜单最小宽度对齐）
 * @param offset 弹出位置偏移
 * @param modifier 修饰符
 */
@Composable
fun CommonModelSelectionMenu(
    expanded: Boolean,
    selectedModel: AiModelInfo,
    onModelSelected: (AiModelInfo) -> Unit,
    onDismissRequest: () -> Unit,
    anchorWidth: Dp? = null,
    offset: DpOffset = DpOffset(0.dp, (-8).dp),
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val scope = rememberCoroutineScope()
    val allModels by AiModelRegistry.modelsFlow.collectAsState()
    val updatedAtEpochMs by AiModelRegistry.updatedAtEpochMsFlow.collectAsState()
    val isRefreshing by AiModelRegistry.isRefreshingFlow.collectAsState()
    val studioModels = remember(allModels) { AiModelResolver.resolveModels(allModels) }
    val statusText = if (updatedAtEpochMs > 0L) {
        stringResource(Res.string.ai_models_menu_status_updated, studioModels.size, formatTimestamp(updatedAtEpochMs))
    } else {
        stringResource(Res.string.ai_models_menu_status_bundled, studioModels.size)
    }

    AppMenu(
        expanded = expanded,
        items = studioModels,
        onDismissRequest = onDismissRequest,
        onItemSelected = { meta -> onModelSelected(meta.model) },
        tier = AppMenuTier.WIDE,
        anchorWidth = anchorWidth,
        title = stringResource(Res.string.ai_models_menu_title),
        offset = offset,
        modifier = modifier,
        grouped = { it.group },
        sectionTitle = { (it as? AiModelGroup)?.title ?: it.name },
        headerContent = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium, vertical = spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                AppIconButton(
                    imageVector = Icons.Default.Refresh,
                    onClick = {
                        scope.launch {
                            val result = AiModelRegistry.refreshFromRemote()
                            result.fold(
                                onSuccess = { models ->
                                    Toast.show(
                                        getString(Res.string.ai_models_refresh_success, models.size),
                                        ToastType.SUCCESS
                                    )
                                },
                                onFailure = { error ->
                                    Toast.show(
                                        getString(Res.string.ai_models_refresh_failed, error.message ?: "Unknown error"),
                                        ToastType.ERROR
                                    )
                                }
                            )
                        }
                    },
                    tier = AppIconButtonTier.COMPACT,
                    variant = AppIconButtonVariant.GHOST,
                    isLoading = isRefreshing,
                    tooltip = stringResource(Res.string.ai_models_menu_refresh_tip)
                )
            }
        },
        itemContent = { meta ->
            val isSelected = meta.model.modelName.equals(selectedModel.modelName, ignoreCase = true)
            CommonModelItemCard(
                meta = meta,
                isSelected = isSelected,
                onClick = {
                    onModelSelected(meta.model)
                    onDismissRequest()
                }
            )
        }
    )
}

/**
 * 组内单模型条目卡片
 */
@Composable
private fun CommonModelItemCard(
    meta: AiModelMeta,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val spacing = LocalAppSpacing.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AppShapes.small)
            .clickable(onClick = onClick)
            .tip("切换至 ${meta.model.displayName}"),
        color = if (isSelected) {
            MaterialTheme.colorScheme.selectedBackground
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
        },
        shape = AppShapes.small,
        border = if (isSelected) {
            androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder)
        } else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // 第一行：品牌微图标 + 模型名称 + 特性胶囊徽标 + 选中对勾
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = meta.group.resolveBrandColor().copy(alpha = 0.15f),
                        modifier = Modifier.size(20.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = meta.group.icon,
                                contentDescription = null,
                                tint = meta.group.resolveBrandColor(),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(Modifier.width(spacing.small))

                    Text(
                        text = meta.model.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(Modifier.width(spacing.small))

                    Surface(
                        shape = AppShapes.small,
                        color = if (isSelected) MaterialTheme.colorScheme.badgeBackground
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ) {
                        Text(
                            text = meta.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(3.dp))

            // 第二行：模型特长能力标签行（生图、思考推理等）
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (meta.model.supportsThinking) {
                    Surface(
                        shape = AppShapes.extraSmall,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                modifier = Modifier.size(10.dp),
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "深度思考",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }

                Surface(
                    shape = AppShapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(10.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "多模态视觉",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "• ${meta.summaryZh}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}
