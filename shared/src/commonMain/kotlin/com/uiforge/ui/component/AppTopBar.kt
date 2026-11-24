package com.uiforge.ui.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.*
import org.jetbrains.compose.resources.stringResource

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import com.uiforge.service.mcp.McpController
import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.uiforge.model.app.AppScreen
import com.uiforge.state.app.AppGlobalState
import com.uiforge.ui.component.tip
import com.uiforge.ui.component.topbar.LocalTopBarContainer
import com.uiforge.ui.component.topbar.LocalTopBarTransformer
import com.uiforge.ui.component.topbar.TopBarItem
import com.uiforge.ui.theme.AppShapes
import com.uiforge.viewmodel.AppViewModel

/**
 * 应用顶部导航栏组件。
 * 提供返回、标题显示、当前模式标识以及核心功能按钮（保存、云资产、帮助、设置）。
 *
 * @param viewModel 全局主控视图模型
 * @param globalState 全局主控状态机
 * @param onNavigateHome 点击返回首页的回调
 * @param onCloudAssetManagerClicked 点击云端资产管理的回调
 * @param onCompileClicked 点击编译配置的回调
 * @param onSettingsClicked 点击应用设置的回调
 * @param onHelpClicked 点击帮助的回调
 */
@Composable
fun AppTopBar(
    viewModel: AppViewModel,
    globalState: AppGlobalState,
    onNavigateHome: () -> Unit,
    onCloudAssetManagerClicked: () -> Unit = {},
    onCompileClicked: () -> Unit = {},
    onGlobalStyleClicked: () -> Unit = {},
    onLiveOverlayPreviewClicked: () -> Unit = {},
    onSettingsClicked: () -> Unit = {},
    onMcpClicked: () -> Unit = {},
    onHelpClicked: () -> Unit = {}
) {
    val currentScreen = globalState.currentScreen
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val containerWrapper = LocalTopBarContainer.current
    val transformer = LocalTopBarTransformer.current
    val isMcpRunning by McpController.isRunning.collectAsState()

    val rightItems = mutableListOf<TopBarItem>()

    if (currentScreen == AppScreen.HOME) {
        rightItems.add(
            TopBarItem("refresh") {
                IconButton(
                    onClick = { viewModel.dispatchRefreshHomeEvent() },
                    modifier = Modifier.tip(stringResource(Res.string.home_refresh_tip))
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(Res.string.home_refresh_tip),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )
        rightItems.add(
            TopBarItem("cloud_assets") {
                TextButton(
                    onClick = onCloudAssetManagerClicked,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    shape = AppShapes.medium,
                    modifier = Modifier.tip("管理已上传至云端的媒体资产")
                ) {
                    Icon(Icons.Default.Cloud, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(Res.string.menu_cloud_assets), style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    } else if (currentScreen == AppScreen.PROJECT_WORKSPACE) {
        val playErrorStr = stringResource(Res.string.play_error_no_root)
        rightItems.add(
            TopBarItem("play") {
                IconButton(
                    onClick = { viewModel.playProject(playErrorStr) },
                    modifier = Modifier.tip(stringResource(Res.string.play_tip))
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = stringResource(Res.string.menu_play))
                }
            }
        )
        rightItems.add(
            TopBarItem("compile") {
                IconButton(
                    onClick = onCompileClicked,
                    modifier = Modifier.tip(stringResource(Res.string.compile_tip))
                ) {
                    Icon(Icons.Default.Build, contentDescription = stringResource(Res.string.menu_compile))
                }
            }
        )
        rightItems.add(
            TopBarItem("save") {
                IconButton(
                    onClick = { viewModel.dispatchSaveEvent() },
                    modifier = Modifier.tip("保存当前项目修改 (Ctrl+S)")
                ) {
                    Icon(Icons.Default.Save, contentDescription = "Save Layout", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
        rightItems.add(
            TopBarItem("global_style") {
                IconButton(
                    onClick = onGlobalStyleClicked,
                    modifier = Modifier.tip("全局风格与图像参数设置")
                ) {
                    Icon(Icons.Default.Palette, contentDescription = "Global Style Settings", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )
        rightItems.add(
            TopBarItem("project_settings") {
                IconButton(
                    onClick = { viewModel.dispatchProjectSettingsEvent() },
                    modifier = Modifier.tip("项目资源配置设置")
                ) {
                    Icon(Icons.Default.Tune, contentDescription = "Project Settings", tint = MaterialTheme.colorScheme.secondary)
                }
            }
        )
        rightItems.add(
            TopBarItem("calibrate_split") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VerticalDivider(
                        modifier = Modifier.height(20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    CalibrateSplitButton()
                    IconButton(
                        onClick = onLiveOverlayPreviewClicked,
                        modifier = Modifier.tip(stringResource(Res.string.overlay_preview_tip))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = stringResource(Res.string.overlay_preview_title),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        )
    }

    // MCP 服务中心入口
    rightItems.add(
        TopBarItem("mcp") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VerticalDivider(
                    modifier = Modifier.height(20.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onMcpClicked,
                    modifier = Modifier.tip(if (isMcpRunning) "MCP 服务运行中 (点击管理)" else "MCP 服务与客户端配置")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Hub,
                            contentDescription = "MCP Service",
                            tint = if (isMcpRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (isMcpRunning) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .align(Alignment.TopEnd)
                                    .background(Color(0xFF4CAF50), shape = CircleShape)
                            )
                        }
                    }
                }
            }
        }
    )

    // 帮助按钮
    rightItems.add(
        TopBarItem("help") {
            IconButton(onClick = onHelpClicked, modifier = Modifier.tip("查看使用说明")) {
                Icon(Icons.AutoMirrored.Filled.Help, contentDescription = stringResource(Res.string.menu_help))
            }
        }
    )

    // 设置按钮
    rightItems.add(
        TopBarItem("settings") {
            IconButton(onClick = onSettingsClicked, modifier = Modifier.tip("应用全局设置")) {
                Icon(Icons.Default.Settings, contentDescription = stringResource(Res.string.menu_settings))
            }
        }
    )

    val finalItems = transformer(rightItems)

    containerWrapper.Wrap {
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .drawBehind {
                    drawLine(
                        color = borderColor,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )
                }
        ) {
            val hasWindowControls = finalItems.any { it.id == "desktop_window_controls" }
            Row(
                modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = if (hasWindowControls) 0.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 左侧：返回按钮 + 标题
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (currentScreen != AppScreen.HOME) {
                        IconButton(
                            onClick = onNavigateHome, 
                            modifier = Modifier.size(32.dp).tip("返回首页")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(Res.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // 当前模式标识
                    val modeNameRes = when (currentScreen) {
                        AppScreen.PROJECT_WORKSPACE -> Res.string.screen_project_workspace
                        AppScreen.GAME_PROJECT_MANAGER -> Res.string.screen_game_project_manager
                        AppScreen.GAME_PROJECT_WORKSPACE -> Res.string.screen_game_project_workspace
                        else -> Res.string.screen_home
                    }
                    
                    Surface(
                        modifier = Modifier.padding(start = 12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        shape = AppShapes.small
                    ) {
                        Text(
                            text = stringResource(modeNameRes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                // 右侧功能按钮 (通过 Pipeline 输出)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    finalItems.forEach { item ->
                        item.content()
                    }
                }
            }
        }
    }
}
