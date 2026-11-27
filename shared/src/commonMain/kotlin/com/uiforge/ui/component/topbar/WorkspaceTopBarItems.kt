package com.uiforge.ui.component.topbar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.CalibrateSplitButton
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.viewmodel.AppViewModel
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.compile_tip
import uiforge.composeapp.generated.resources.menu_compile
import uiforge.composeapp.generated.resources.menu_play
import uiforge.composeapp.generated.resources.overlay_preview_tip
import uiforge.composeapp.generated.resources.overlay_preview_title
import uiforge.composeapp.generated.resources.play_error_no_root
import uiforge.composeapp.generated.resources.play_tip
import uiforge.composeapp.generated.resources.topbar_global_style_cd
import uiforge.composeapp.generated.resources.topbar_global_style_tip
import uiforge.composeapp.generated.resources.topbar_project_settings_cd
import uiforge.composeapp.generated.resources.topbar_project_settings_tip
import uiforge.composeapp.generated.resources.topbar_save_layout_cd
import uiforge.composeapp.generated.resources.topbar_save_layout_tip

/**
 * 构建传统模板工作区 (PROJECT_WORKSPACE) 顶部栏右侧专属操作项列表。
 *
 * @param viewModel 全局主控视图模型
 * @param onCompileClicked 点击编译配置的回调
 * @param onGlobalStyleClicked 点击全局风格设置的回调
 * @param onLiveOverlayPreviewClicked 点击实时叠加预览的回调
 * @return 工作区专属 TopBarItem 列表
 */
@Composable
fun workspaceTopBarItems(
    viewModel: AppViewModel,
    onCompileClicked: () -> Unit,
    onGlobalStyleClicked: () -> Unit,
    onLiveOverlayPreviewClicked: () -> Unit
): List<TopBarItem> {
    val spacing = LocalAppSpacing.current
    val playErrorStr = stringResource(Res.string.play_error_no_root)
    val playTip = stringResource(Res.string.play_tip)
    val playContentDesc = stringResource(Res.string.menu_play)
    val compileTip = stringResource(Res.string.compile_tip)
    val compileContentDesc = stringResource(Res.string.menu_compile)
    val overlayTip = stringResource(Res.string.overlay_preview_tip)
    val overlayTitle = stringResource(Res.string.overlay_preview_title)

    return listOf(
        TopBarItem("play") {
            AppIconButton(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = playContentDesc,
                onClick = { viewModel.playProject(playErrorStr) },
                tier = AppIconButtonTier.LARGE,
                tooltip = playTip
            )
        },
        TopBarItem("compile") {
            AppIconButton(
                imageVector = Icons.Default.Build,
                contentDescription = compileContentDesc,
                onClick = onCompileClicked,
                tier = AppIconButtonTier.LARGE,
                tooltip = compileTip
            )
        },
        TopBarItem("save") {
            AppIconButton(
                imageVector = Icons.Default.Save,
                contentDescription = stringResource(Res.string.topbar_save_layout_cd),
                onClick = { viewModel.dispatchSaveEvent() },
                tier = AppIconButtonTier.LARGE,
                tooltip = stringResource(Res.string.topbar_save_layout_tip),
                tint = MaterialTheme.colorScheme.onSurface
            )
        },
        TopBarItem("global_style") {
            AppIconButton(
                imageVector = Icons.Default.Palette,
                contentDescription = stringResource(Res.string.topbar_global_style_cd),
                onClick = onGlobalStyleClicked,
                tier = AppIconButtonTier.LARGE,
                tooltip = stringResource(Res.string.topbar_global_style_tip),
                tint = MaterialTheme.colorScheme.onSurface
            )
        },
        TopBarItem("project_settings") {
            AppIconButton(
                imageVector = Icons.Default.Tune,
                contentDescription = stringResource(Res.string.topbar_project_settings_cd),
                onClick = { viewModel.dispatchProjectSettingsEvent() },
                tier = AppIconButtonTier.LARGE,
                tooltip = stringResource(Res.string.topbar_project_settings_tip),
                tint = MaterialTheme.colorScheme.secondary
            )
        },
        TopBarItem("calibrate_split") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                VerticalDivider(
                    modifier = Modifier.height(spacing.iconLargeSize),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                CalibrateSplitButton()
                AppIconButton(
                    imageVector = Icons.Default.Layers,
                    contentDescription = overlayTitle,
                    onClick = onLiveOverlayPreviewClicked,
                    tier = AppIconButtonTier.LARGE,
                    tooltip = overlayTip,
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    )
}
