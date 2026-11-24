package com.uiforge.ui.component.topbar

import androidx.compose.runtime.compositionLocalOf

/**
 * TopBar 外部容器包装器 CompositionLocal。
 * 允许外部平台/宿主壳（如桌面端 DesktopWindowDragArea）在外层包装手势或特定容器能力。
 * 默认直接执行 content() 穿透，非桌面平台完全保持现状且 0 开销。
 */
val LocalTopBarContainer = compositionLocalOf<TopBarContainerWrapper> {
    TopBarContainerWrapper { content -> content() }
}
