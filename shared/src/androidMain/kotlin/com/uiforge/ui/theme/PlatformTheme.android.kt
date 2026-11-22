package com.uiforge.ui.theme

import com.uiforge.model.app.LayoutMode

actual fun getSystemDefaultLayoutMode(): LayoutMode {
    return LayoutMode.TOUCH // Android 默认触控
}