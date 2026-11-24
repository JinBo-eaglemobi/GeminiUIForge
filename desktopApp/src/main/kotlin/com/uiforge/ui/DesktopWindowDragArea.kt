package com.uiforge.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import java.awt.MouseInfo
import java.awt.Point
import java.awt.Window
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.MouseMotionAdapter

/**
 * PC 桌面端通用窗口拖拽与双击最大化/还原区域容器。
 *
 * 采用原生 AWT 窗口事件监听，彻底杜绝 Compose 多手势管道冲突 (如 List is empty 异常)。
 * 1. 内部子组件（按钮、输入框）正常响应点击交互；
 * 2. 鼠标在 TopBar 高度范围内拖动时，基于 AWT MouseInfo 平滑移动窗口；
 * 3. 鼠标在 TopBar 高度范围内双击时，瞬时切换最大化与常规尺寸。
 */
@Composable
fun DesktopWindowDragArea(
    window: Window,
    isMaximized: Boolean,
    onToggleMaximize: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val currentIsMaximized by rememberUpdatedState(isMaximized)
    val currentToggleMaximize by rememberUpdatedState(onToggleMaximize)

    DisposableEffect(window) {
        var startMousePoint: Point? = null

        val mouseListener = object : MouseAdapter() {
            override fun mousePressed(e: MouseEvent) {
                // 仅响应鼠标左键，且位于 TopBar 物理高度范围内 (0..54px)
                if (e.button == MouseEvent.BUTTON1 && e.y in 0..54) {
                    if (e.clickCount == 2) {
                        currentToggleMaximize()
                    } else {
                        startMousePoint = MouseInfo.getPointerInfo()?.location
                    }
                }
            }

            override fun mouseReleased(e: MouseEvent) {
                startMousePoint = null
            }
        }

        val motionListener = object : MouseMotionAdapter() {
            override fun mouseDragged(e: MouseEvent) {
                val start = startMousePoint ?: return
                val current = MouseInfo.getPointerInfo()?.location ?: return
                if (currentIsMaximized) {
                    currentToggleMaximize()
                }
                val dx = current.x - start.x
                val dy = current.y - start.y
                window.setLocation(window.x + dx, window.y + dy)
                startMousePoint = current
            }
        }

        window.addMouseListener(mouseListener)
        window.addMouseMotionListener(motionListener)

        onDispose {
            window.removeMouseListener(mouseListener)
            window.removeMouseMotionListener(motionListener)
        }
    }

    Box(modifier = modifier) {
        content()
    }
}
