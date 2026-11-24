package com.uiforge.ui.component.topbar

import androidx.compose.runtime.Composable

/**
 * TopBar 动态组件项数据实体。
 *
 * @param id 组件的唯一语义标识（如 "refresh", "cloud_assets", "mcp", "settings", "desktop_window_controls"）
 * @param content 该组件的 Compose 视图渲染 Lambda
 */
data class TopBarItem(
    val id: String,
    val content: @Composable () -> Unit
)
