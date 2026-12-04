package com.uiforge.ui.component

import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign

/**
 * 将水平与垂直方向轴映射为 Compose Alignment。
 */
fun parseTextAlignment(horizontal: String, vertical: String): Alignment {
    val h = horizontal.uppercase().trim()
    val v = vertical.uppercase().trim()
    return when {
        v == "TOP" && h == "LEFT" -> Alignment.TopStart
        v == "TOP" && h == "RIGHT" -> Alignment.TopEnd
        v == "TOP" -> Alignment.TopCenter
        v == "BOTTOM" && h == "LEFT" -> Alignment.BottomStart
        v == "BOTTOM" && h == "RIGHT" -> Alignment.BottomEnd
        v == "BOTTOM" -> Alignment.BottomCenter
        h == "LEFT" -> Alignment.CenterStart
        h == "RIGHT" -> Alignment.CenterEnd
        else -> Alignment.Center
    }
}

/**
 * 将垂直方向轴映射为 Compose Alignment。
 */
fun parseVerticalAlignment(vertical: String): Alignment {
    return when (vertical.uppercase().trim()) {
        "TOP" -> Alignment.TopCenter
        "BOTTOM" -> Alignment.BottomCenter
        else -> Alignment.Center
    }
}

/**
 * 将水平方向轴映射为 Compose TextAlign。
 */
fun parseTextAlign(horizontal: String): TextAlign {
    return when (horizontal.uppercase().trim()) {
        "LEFT" -> TextAlign.Left
        "RIGHT" -> TextAlign.Right
        else -> TextAlign.Center
    }
}
