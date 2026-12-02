package com.uiforge.ui.sandbox.component

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 沙盒拖放全局转发通道 CompositionLocal。
 *
 * 允许局部只接收特定格式（如图片/目录）的面板（如 [com.uiforge.ui.uistudio.component.UIStudioAssetPanel]）
 * 在接收到非图片单文件（如 `.json` / `.md` / `.bin`）时，无侵入地自动透传转交根级沙盒管理器处理，
 * 避免局部拖放区域拦截吞掉本应由沙盒预览的文件。
 */
val LocalSandboxDropRouter = staticCompositionLocalOf<((List<String>) -> Unit)?> { null }
