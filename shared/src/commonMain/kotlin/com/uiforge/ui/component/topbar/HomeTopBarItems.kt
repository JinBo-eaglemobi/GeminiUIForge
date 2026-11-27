package com.uiforge.ui.component.topbar

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.viewmodel.AppViewModel
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.home_refresh_tip
import uiforge.composeapp.generated.resources.menu_cloud_assets
import uiforge.composeapp.generated.resources.topbar_cloud_assets_tip

/**
 * 构建大厅页面 (HOME) 顶部栏右侧专属操作项列表。
 *
 * @param viewModel 全局主控视图模型
 * @param onCloudAssetManagerClicked 点击云端资产管理的回调
 * @return 大厅专属 TopBarItem 列表
 */
@Composable
fun homeTopBarItems(
    viewModel: AppViewModel,
    onCloudAssetManagerClicked: () -> Unit
): List<TopBarItem> {
    val refreshTip = stringResource(Res.string.home_refresh_tip)
    val cloudAssetsText = stringResource(Res.string.menu_cloud_assets)
    val cloudAssetsTip = stringResource(Res.string.topbar_cloud_assets_tip)

    return listOf(
        TopBarItem("refresh") {
            AppIconButton(
                imageVector = Icons.Default.Refresh,
                contentDescription = refreshTip,
                onClick = { viewModel.dispatchRefreshHomeEvent() },
                tier = AppIconButtonTier.LARGE,
                tooltip = refreshTip
            )
        },
        TopBarItem("cloud_assets") {
            AppButton(
                onClick = onCloudAssetManagerClicked,
                text = cloudAssetsText,
                icon = Icons.Default.Cloud,
                tier = AppButtonTier.STANDARD,
                variant = AppButtonVariant.GHOST,
                tooltip = cloudAssetsTip
            )
        }
    )
}
