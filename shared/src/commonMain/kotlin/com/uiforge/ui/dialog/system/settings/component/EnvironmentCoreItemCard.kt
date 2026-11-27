package com.uiforge.ui.dialog.system.settings.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import uiforge.composeapp.generated.resources.*
import com.uiforge.model.app.EnvironmentItemStatus
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.success
import org.jetbrains.compose.resources.stringResource

/**
 * 环境核心依赖项卡片组件 (EnvironmentCoreItemCard)。
 */
@Composable
fun EnvironmentCoreItemCard(
    item: EnvironmentItemStatus,
    isLogCollapsed: Boolean,
    onToggleLog: () -> Unit,
    onInstall: () -> Unit,
    onUninstall: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val hasOutputPanel = item.isInstalling || item.installLogs.isNotEmpty() || item.lastError != null
    val isUninstallFlow = item.isUninstallAction || item.installLogs.firstOrNull()?.startsWith("开始卸载") == true

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val headerRowModifier = if (hasOutputPanel) {
                Modifier
                    .fillMaxWidth()
                    .clip(AppShapes.small)
                    .tip(
                        stringResource(
                            if (isLogCollapsed) Res.string.env_log_expand_tip else Res.string.env_log_collapse_tip
                        )
                    )
                    .clickable { onToggleLog() }
                    .padding(horizontal = spacing.medium, vertical = spacing.small)
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.medium, vertical = spacing.small)
            }

            Row(modifier = headerRowModifier, verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (item.isInstalled) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (item.isInstalled) MaterialTheme.colorScheme.success else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(spacing.medium))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(item.labelRes),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (item.isOutdated) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.15f),
                                shape = AppShapes.small,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = "有更新",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (hasOutputPanel) {
                            Spacer(Modifier.width(spacing.small))
                            Icon(
                                imageVector = if (isLogCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isLogCollapsed) {
                                Spacer(Modifier.width(spacing.extraSmall))
                                val statusText = when {
                                    item.isInstalling && isUninstallFlow -> stringResource(Res.string.env_status_uninstalling)
                                    item.isInstalling -> stringResource(Res.string.env_status_installing)
                                    item.isSuccess == true -> stringResource(Res.string.env_status_install_success)
                                    item.isSuccess == false && isUninstallFlow -> stringResource(Res.string.env_status_uninstall_failed)
                                    item.isSuccess == false -> stringResource(Res.string.env_status_install_failed)
                                    else -> stringResource(Res.string.env_log_title)
                                }
                                val statusColor = when {
                                    item.isInstalling -> MaterialTheme.colorScheme.primary
                                    item.isSuccess == true -> MaterialTheme.colorScheme.success
                                    item.isSuccess == false -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Text(
                                    text = "($statusText)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor
                                )
                            }
                        }
                    }
                    val verStr = if (item.isInstalled) {
                        "${stringResource(Res.string.env_status_installed)}: ${item.version ?: "Unknown"}"
                    } else {
                        stringResource(Res.string.env_status_missing)
                    }
                    Text(
                        text = verStr + if (item.isOutdated) " ➜ ${item.latestVersion}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isInstalled) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f) else MaterialTheme.colorScheme.error
                    )
                }

                if (item.isOutdated && !item.isInstalling) {
                    AppButton(
                        text = "更新",
                        tier = AppButtonTier.COMPACT,
                        variant = AppButtonVariant.PRIMARY,
                        onClick = onInstall,
                        modifier = Modifier.padding(end = spacing.small)
                    )
                }

                if (!item.isInstalled) {
                    AppButton(
                        text = stringResource(Res.string.env_action_install),
                        tier = AppButtonTier.COMPACT,
                        variant = AppButtonVariant.PRIMARY,
                        isLoading = item.isInstalling,
                        onClick = onInstall
                    )
                } else {
                    AppButton(
                        text = stringResource(Res.string.env_action_uninstall),
                        tier = AppButtonTier.COMPACT,
                        variant = AppButtonVariant.DESTRUCTIVE_OUTLINED,
                        isLoading = item.isInstalling,
                        onClick = onUninstall
                    )
                }
            }

            AnimatedVisibility(visible = hasOutputPanel && !isLogCollapsed) {
                Box(modifier = Modifier.padding(horizontal = spacing.medium).padding(bottom = spacing.small)) {
                    EnvironmentItemLogPanel(
                        item = item,
                        onClearLogs = onClearLogs
                    )
                }
            }
        }
    }
}
