package com.uiforge.ui.component.topbar

import androidx.compose.runtime.compositionLocalOf

/**
 * TopBar 动态组件管线变换器 CompositionLocal。
 * 允许外部平台/宿主壳（如桌面端、Web端）在渲染前拦截、重排、前插或后插特定组件。
 * 默认行为为恒等函数 { it }，非桌面平台完全保持现状且 0 开销。
 */
val LocalTopBarTransformer = compositionLocalOf<((List<TopBarItem>) -> List<TopBarItem>)> { { it } }
