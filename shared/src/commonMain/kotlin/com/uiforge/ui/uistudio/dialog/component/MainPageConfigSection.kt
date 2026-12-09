package com.uiforge.ui.uistudio.dialog.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.model.ui.UIStudioPage
import com.uiforge.model.ui.UIViewFolder
import com.uiforge.ui.component.AppDropdownMenu
import com.uiforge.ui.component.AppMenuItemRow
import com.uiforge.ui.component.AppMenuTier
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.cardBackground
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.*

/**
 * 项目配置弹窗中的「主入口界面 (Main JSON)」选择区块。
 * 允许用户从当前工程现有的 panel 类型界面中显式指定游戏启动加载的主界面并持久化缓存。
 */
@Composable
fun MainPageConfigSection(
    pages: List<UIStudioPage>,
    folders: List<UIViewFolder>,
    selectedMainPageId: String,
    onMainPageChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val theme = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val cardShape = RoundedCornerShape(spacing.small)
    val selectorShape = RoundedCornerShape(spacing.extraSmall)

    val folderMap = remember(folders) { folders.associateBy { it.id } }
    val selectedPage = remember(pages, selectedMainPageId) {
        pages.find { it.id == selectedMainPageId }
            ?: pages.find { it.id.equals("Main", ignoreCase = true) }
            ?: pages.firstOrNull()
    }

    var menuExpanded by remember { mutableStateOf(false) }
    val rootFolderLabel = stringResource(Res.string.project_config_main_page_root_folder)
    val panelBadgeLabel = stringResource(Res.string.project_config_main_page_panel_badge)

    val resolveFolderLabel: (UIStudioPage) -> String = { page ->
        val folder = page.folderId?.let { folderMap[it] }
        folder?.name?.ifBlank { rootFolderLabel } ?: rootFolderLabel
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
                    imageVector = Icons.Default.Home,
                    contentDescription = null,
                    tint = theme.onSurface,
                    modifier = Modifier.size(spacing.iconStandardSize)
                )
                Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                    Text(
                        text = stringResource(Res.string.project_config_main_page_title),
                        style = typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = theme.onSurface
                    )
                    Text(
                        text = stringResource(Res.string.project_config_main_page_desc),
                        style = typography.bodySmall,
                        color = theme.onSurfaceVariant
                    )
                }
            }

            // panel 类型标识徽章
            Surface(
                shape = selectorShape,
                color = theme.selectedBackground,
                border = androidx.compose.foundation.BorderStroke(1.dp, theme.selectedBorder.copy(alpha = 0.6f))
            ) {
                Text(
                    text = panelBadgeLabel,
                    style = typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium),
                    color = theme.primary,
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                )
            }
        }

        AppDropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            modifier = Modifier.fillMaxWidth(),
            matchAnchorWidth = true,
            tier = AppMenuTier.WIDE,
            title = stringResource(Res.string.project_config_main_page_menu_title),
            totalCount = pages.size,
            trigger = { _, _ ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(selectorShape)
                        .background(theme.surface)
                        .border(1.dp, theme.outlineVariant.copy(alpha = 0.6f), selectorShape)
                        .tip(stringResource(Res.string.project_config_main_page_select_tip))
                        .clickable(enabled = pages.isNotEmpty()) { menuExpanded = !menuExpanded }
                        .padding(horizontal = spacing.medium, vertical = spacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (selectedPage != null) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(spacing.small)
                        ) {
                            Text(
                                text = selectedPage.id,
                                style = typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = theme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "(${resolveFolderLabel(selectedPage)})",
                                style = typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = theme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(Res.string.project_config_main_page_empty),
                            style = typography.bodySmall,
                            color = theme.onSurfaceVariant
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = theme.onSurfaceVariant,
                        modifier = Modifier.size(spacing.iconStandardSize)
                    )
                }
            },
            menuContent = { dismiss ->
                pages.forEach { page ->
                    AppMenuItemRow(
                        title = page.id,
                        subtitle = resolveFolderLabel(page),
                        trailingBadge = panelBadgeLabel,
                        isSelected = page.id == (selectedPage?.id ?: selectedMainPageId),
                        onClick = {
                            onMainPageChange(page.id)
                            dismiss()
                        }
                    )
                }
            }
        )
    }
}
