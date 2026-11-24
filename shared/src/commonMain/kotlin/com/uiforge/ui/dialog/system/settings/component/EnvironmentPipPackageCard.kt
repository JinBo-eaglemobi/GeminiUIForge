package com.uiforge.ui.dialog.system.settings.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uiforge.model.app.PipPackageInfo
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppIconButtonVariant
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing

/**
 * 本地已安装 Pip 包行项卡片 (EnvironmentPipPackageCard)。
 */
@Composable
fun EnvironmentPipPackageCard(
    pkg: PipPackageInfo,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onOpenHome: () -> Unit,
    onUpdate: () -> Unit,
    isActionInProgress: Boolean,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onToggleSelect() },
        shape = AppShapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggleSelect() }
            )
            Spacer(Modifier.width(spacing.small))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SelectionContainer {
                        Text(
                            text = pkg.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (pkg.isOutdated) {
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
                }
                Text(
                    text = "版本: ${pkg.version}${if (pkg.isOutdated) " ➜ ${pkg.latestVersion}" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }

            AppIconButton(
                imageVector = Icons.Default.Info,
                onClick = onOpenHome,
                tier = AppIconButtonTier.COMPACT,
                variant = AppIconButtonVariant.GHOST,
                tooltip = "在浏览器中查看 PyPI 主页"
            )

            if (pkg.isOutdated) {
                Spacer(Modifier.width(spacing.extraSmall))
                AppButton(
                    text = "更新",
                    tier = AppButtonTier.COMPACT,
                    variant = AppButtonVariant.PRIMARY,
                    enabled = !isActionInProgress,
                    onClick = onUpdate
                )
            }
        }
    }
}
