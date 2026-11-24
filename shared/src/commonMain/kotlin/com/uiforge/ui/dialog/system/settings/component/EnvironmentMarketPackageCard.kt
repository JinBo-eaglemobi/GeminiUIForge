package com.uiforge.ui.dialog.system.settings.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.uiforge.ui.theme.success

/**
 * 云端扩展市场 Bento 网格包卡片 (EnvironmentMarketPackageCard)。
 */
@Composable
fun EnvironmentMarketPackageCard(
    pkg: PipPackageInfo,
    isSelected: Boolean,
    isAlreadyInstalled: Boolean,
    isActionInProgress: Boolean,
    onToggleSelect: () -> Unit,
    onOpenHome: () -> Unit,
    onInstallSingle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !isAlreadyInstalled) { onToggleSelect() },
        shape = AppShapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(spacing.small)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isAlreadyInstalled) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.success,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelect() }
                    )
                }
                Spacer(Modifier.width(spacing.extraSmall))
                SelectionContainer(Modifier.weight(1f)) {
                    Text(
                        text = pkg.name,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AppIconButton(
                    imageVector = Icons.Default.Info,
                    onClick = onOpenHome,
                    tier = AppIconButtonTier.COMPACT,
                    variant = AppIconButtonVariant.GHOST,
                    tooltip = "查看 PyPI 详情"
                )
            }

            Spacer(Modifier.height(4.dp))

            Text(
                text = pkg.description,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.heightIn(min = 28.dp)
            )

            Spacer(Modifier.height(spacing.small))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isAlreadyInstalled) {
                    Text(
                        text = "已安装",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.success,
                        fontWeight = FontWeight.Medium
                    )
                } else {
                    AppButton(
                        text = "安装",
                        tier = AppButtonTier.COMPACT,
                        variant = AppButtonVariant.PRIMARY,
                        enabled = !isActionInProgress,
                        onClick = onInstallSingle
                    )
                }
            }
        }
    }
}
