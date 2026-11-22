package com.uiforge.ui.theme

import com.uiforge.model.app.LayoutMode

actual fun getSystemDefaultLayoutMode(): LayoutMode {
    return LayoutMode.COMPACT // PC/JVM 端默认紧凑
}