package com.uiforge.ui.component.topbar

import androidx.compose.runtime.Composable

/**
 * TopBar 外部容器包装器函数式接口。
 */
fun interface TopBarContainerWrapper {
    /**
     * 包装 TopBar 内容。
     */
    @Composable
    fun Wrap(content: @Composable () -> Unit)
}
