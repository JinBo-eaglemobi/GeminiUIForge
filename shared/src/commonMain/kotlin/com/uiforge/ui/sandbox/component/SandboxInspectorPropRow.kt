package com.uiforge.ui.sandbox.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.sandbox_json_copy_value

/**
 * 沙盒检查器规范化单行键值对（对齐 InspectorPropRow 工业流线栅格）。
 */
@Composable
fun SandboxInspectorPropRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    monospace: Boolean = false,
    onCopy: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val spacing = LocalAppSpacing.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(spacing.sandboxPropLabelWidth)
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f),
            border = BorderStroke(
                spacing.sandboxThinBorderWidth,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            shape = AppShapes.extraSmall,
            modifier = Modifier
                .weight(1f)
                .let { base -> if (onClick != null) base.clickable(onClick = onClick) else base }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    horizontal = spacing.sandboxBadgePaddingH,
                    vertical = spacing.sandboxBadgePaddingV
                )
            ) {
                Text(
                    text = value,
                    style = if (monospace) {
                        MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace)
                    } else {
                        MaterialTheme.typography.bodySmall
                    },
                    fontWeight = if (onClick != null) FontWeight.Medium else FontWeight.Normal,
                    color = valueColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (onCopy != null) {
                    AppIconButton(
                        onClick = onCopy,
                        imageVector = Icons.Default.ContentCopy,
                        tooltip = stringResource(Res.string.sandbox_json_copy_value),
                        tier = AppIconButtonTier.MICRO
                    )
                }
            }
        }
    }
}
