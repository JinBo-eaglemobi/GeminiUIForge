package com.uiforge.ui.sandbox.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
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
import com.uiforge.model.sandbox.SandboxContentType
import com.uiforge.model.sandbox.SandboxDocumentTab
import com.uiforge.ui.common.HorizontalScrollbarAdapter
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.sandbox_close_all
import uiforge.composeapp.generated.resources.sandbox_close_tab_tip

/**
 * 外部沙盒多文件标签栏。
 *
 * 支持多个拖入文件的并存切换、单个关闭与一键清空退出沙盒。
 */
@Composable
fun SandboxTabBar(
    tabs: List<SandboxDocumentTab>,
    activeTabId: String?,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onCloseAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val scrollState = rememberScrollState()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(spacing.sidebarTabBarHeight)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = spacing.extraSmall)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(scrollState)
                        .padding(vertical = 3.dp)
                ) {
                    tabs.forEach { tab ->
                        val isActive = tab.tabId == activeTabId
                        val icon = when {
                            tab.contentType == SandboxContentType.ERROR -> Icons.Default.ErrorOutline
                            tab.contentType == SandboxContentType.MARKDOWN -> Icons.Default.Description
                            tab.isLayoutDetected -> Icons.Default.Widgets
                            else -> Icons.Default.DataObject
                        }
                        val iconTint = when {
                            tab.contentType == SandboxContentType.ERROR -> MaterialTheme.colorScheme.error
                            isActive -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        val tabShape = AppShapes.small
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(min = 120.dp, max = 260.dp)
                                .clip(tabShape)
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.surfaceContainerHigh
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isActive) 1.dp else 0.dp,
                                    color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else Color.Transparent,
                                    shape = tabShape
                                )
                                .clickable { onSelectTab(tab.tabId) }
                                .tip(tab.filePath)
                                .padding(start = spacing.small, end = spacing.extraSmall)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.fileName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            AppIconButton(
                                onClick = { onCloseTab(tab.tabId) },
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(Res.string.sandbox_close_tab_tip),
                                tooltip = stringResource(Res.string.sandbox_close_tab_tip),
                                tier = AppIconButtonTier.MICRO
                            )
                        }
                    }
                }

                HorizontalScrollbarAdapter(
                    scrollState = scrollState,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                )
            }

            if (tabs.isNotEmpty()) {
                Spacer(modifier = Modifier.width(spacing.small))
                AppButton(
                    onClick = onCloseAll,
                    text = stringResource(Res.string.sandbox_close_all),
                    icon = Icons.Default.ClearAll,
                    tier = AppButtonTier.COMPACT,
                    variant = AppButtonVariant.GHOST
                )
            }
        }
    }
}
