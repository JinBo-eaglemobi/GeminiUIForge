package com.uiforge.ui.sandbox.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.model.sandbox.MarkdownHeadingItem
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder

/**
 * 沙盒 Markdown 右侧大纲单条标题行组件。
 */
@Composable
fun MarkdownOutlineItemRow(
    heading: MarkdownHeadingItem,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val indentDp = ((heading.level - 1).coerceIn(0, 5) * 12 + 6).dp
    val shape = AppShapes.small

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isActive) MaterialTheme.colorScheme.selectedBackground else Color.Transparent)
            .border(
                width = if (isActive) 1.dp else 0.dp,
                color = if (isActive) MaterialTheme.colorScheme.selectedBorder.copy(alpha = 0.55f) else Color.Transparent,
                shape = shape
            )
            .clickable(onClick = onClick)
            .tip("H${heading.level} · ${heading.title}")
            .padding(start = indentDp, end = 6.dp, top = 5.dp, bottom = 5.dp)
    ) {
        Surface(
            color = if (isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            },
            border = BorderStroke(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            shape = AppShapes.extraSmall
        ) {
            Text(
                text = "H${heading.level}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = spacing.extraSmall, vertical = 1.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = heading.title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = when {
                isActive -> FontWeight.SemiBold
                heading.level == 1 -> FontWeight.SemiBold
                heading.level == 2 -> FontWeight.Medium
                else -> FontWeight.Normal
            },
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
