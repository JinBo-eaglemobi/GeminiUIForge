package com.uiforge.service.mcp

import com.uiforge.ui.uistudio.UIStudioViewModel

/**
 * 前端真实 UI 动作执行管线调度器 (单例)
 * 负责维护当前活跃的 UI Studio 工作台 ViewModel 引用，供 MCP 工具实时查询与同步状态。
 */
object McpUiActionPipeline {

    private var activeUiStudioViewModel: UIStudioViewModel? = null

    /**
     * UI Studio 界面进入时注册当前活动的 UIStudioViewModel 引用
     */
    fun registerActiveUiStudioViewModel(viewModel: UIStudioViewModel) {
        activeUiStudioViewModel = viewModel
    }

    /**
     * UI Studio 界面销毁或离开时注销引用
     */
    fun unregisterActiveUiStudioViewModel(viewModel: UIStudioViewModel) {
        if (activeUiStudioViewModel === viewModel) {
            activeUiStudioViewModel = null
        }
    }

    /**
     * 获取当前活动的 UIStudioViewModel
     */
    fun getActiveUiStudioViewModel(): UIStudioViewModel? = activeUiStudioViewModel
}
