package com.uiforge.ui.sandbox.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.uiforge.model.sandbox.SandboxContentType
import com.uiforge.model.sandbox.SandboxDocumentTab
import com.uiforge.model.sandbox.SandboxLayoutFormat
import com.uiforge.service.sandbox.SandboxSecurityConfig
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.pathBannerBackground
import com.uiforge.ui.theme.sandboxBinaryBadge
import com.uiforge.ui.theme.success
import com.uiforge.ui.theme.successContainer
import com.uiforge.utils.openFileOrParentInExplorer
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.sandbox_badge_readonly
import uiforge.composeapp.generated.resources.sandbox_badge_tooltip
import uiforge.composeapp.generated.resources.sandbox_format_compiler_export
import uiforge.composeapp.generated.resources.sandbox_format_studio_page
import uiforge.composeapp.generated.resources.sandbox_format_uistudio_bundle
import uiforge.composeapp.generated.resources.sandbox_format_uistudio_panel
import uiforge.composeapp.generated.resources.sandbox_open_folder_tip
import uiforge.composeapp.generated.resources.sandbox_uifb_badge
import uiforge.composeapp.generated.resources.sandbox_uifb_badge_tip
import uiforge.composeapp.generated.resources.sandbox_view_json
import uiforge.composeapp.generated.resources.sandbox_view_json_tip
import uiforge.composeapp.generated.resources.sandbox_view_layout
import uiforge.composeapp.generated.resources.sandbox_view_layout_tip

/**
 * 沙盒顶部工具条：只读隔离徽章、文件元信息、在资源管理器中定位及模式切换（界面预览 / JSON 结构）。
 */
@Composable
fun SandboxTopToolbar(
    tab: SandboxDocumentTab,
    onSwitchMode: (SandboxContentType) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val scope = rememberCoroutineScope()

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.small),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.medium, vertical = spacing.extraSmall)
        ) {
            // 只读沙盒安全胶囊
            Surface(
                color = MaterialTheme.colorScheme.successContainer,
                border = BorderStroke(spacing.sandboxHairlineBorderWidth, MaterialTheme.colorScheme.success.copy(alpha = 0.4f)),
                shape = AppShapes.small,
                modifier = Modifier.tip(stringResource(Res.string.sandbox_badge_tooltip))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.success,
                        modifier = Modifier.size(spacing.sandboxToolbarInlineIconSize)
                    )
                    Text(
                        text = stringResource(Res.string.sandbox_badge_readonly),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.success
                    )
                }
            }

            // 识别出 UIFB 二进制 UI 导出包时展示专属标签
            if (tab.isUifbBinary) {
                val uifbMeta = tab.uifbMetadata
                val uifbColor = MaterialTheme.colorScheme.sandboxBinaryBadge
                val uifbTip = if (uifbMeta != null) {
                    stringResource(
                        Res.string.sandbox_uifb_badge_tip,
                        uifbMeta.headerVersion,
                        SandboxSecurityConfig.formatFileSize(uifbMeta.compressedLength.toLong()),
                        SandboxSecurityConfig.formatFileSize(uifbMeta.rawLength.toLong())
                    )
                } else {
                    stringResource(Res.string.sandbox_uifb_badge)
                }
                Surface(
                    color = uifbColor.copy(alpha = 0.14f),
                    border = BorderStroke(spacing.sandboxThinBorderWidth, uifbColor.copy(alpha = 0.45f)),
                    shape = AppShapes.small,
                    modifier = Modifier.tip(uifbTip)
                ) {
                    Text(
                        text = stringResource(Res.string.sandbox_uifb_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = uifbColor,
                        modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                    )
                }
            }

            // 识别到布局格式时的类型标签
            if (tab.isLayoutDetected && tab.layoutFormat != SandboxLayoutFormat.UNKNOWN) {
                val formatLabel = when (tab.layoutFormat) {
                    SandboxLayoutFormat.UI_STUDIO_BUNDLE -> stringResource(Res.string.sandbox_format_uistudio_bundle)
                    SandboxLayoutFormat.UI_STUDIO_PANEL -> stringResource(Res.string.sandbox_format_uistudio_panel)
                    SandboxLayoutFormat.COMPILER_EXPORT -> stringResource(Res.string.sandbox_format_compiler_export)
                    SandboxLayoutFormat.STUDIO_PAGE -> stringResource(Res.string.sandbox_format_studio_page)
                    SandboxLayoutFormat.UNKNOWN -> ""
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    border = BorderStroke(spacing.sandboxHairlineBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    shape = AppShapes.small
                ) {
                    Text(
                        text = formatLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                    )
                }
            }

            // 文件路径与体积信息
            Surface(
                color = MaterialTheme.colorScheme.pathBannerBackground,
                shape = AppShapes.small,
                modifier = Modifier
                    .weight(1f)
                    .tip(tab.filePath)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
                ) {
                    Text(
                        text = tab.filePath,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (tab.fileSizeBytes > 0L) {
                        Text(
                            text = SandboxSecurityConfig.formatFileSize(tab.fileSizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 在文件管理器中打开所在目录
            AppIconButton(
                onClick = {
                    scope.launch {
                        openFileOrParentInExplorer(tab.filePath)
                    }
                },
                imageVector = Icons.Default.FolderOpen,
                tooltip = stringResource(Res.string.sandbox_open_folder_tip),
                tier = AppIconButtonTier.COMPACT
            )

            // 识别出导出布局 JSON 时，支持在「界面预览」与「JSON 结构」间自由切换
            if (tab.isLayoutDetected) {
                Spacer(modifier = Modifier.size(spacing.sandboxTreeRowSpacing))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sandboxTreeRowSpacing),
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, AppShapes.small)
                        .padding(spacing.sandboxTreeRowSpacing)
                ) {
                    SandboxViewModeSegment(
                        selected = tab.contentType == SandboxContentType.JSON_LAYOUT,
                        label = stringResource(Res.string.sandbox_view_layout),
                        tooltip = stringResource(Res.string.sandbox_view_layout_tip),
                        icon = Icons.Default.Widgets,
                        onClick = { onSwitchMode(SandboxContentType.JSON_LAYOUT) }
                    )
                    SandboxViewModeSegment(
                        selected = tab.contentType == SandboxContentType.JSON_RAW,
                        label = stringResource(Res.string.sandbox_view_json),
                        tooltip = stringResource(Res.string.sandbox_view_json_tip),
                        icon = Icons.Default.DataObject,
                        onClick = { onSwitchMode(SandboxContentType.JSON_RAW) }
                    )
                }
            }
        }
    }
}
