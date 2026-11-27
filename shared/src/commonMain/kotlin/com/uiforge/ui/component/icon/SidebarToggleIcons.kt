package com.uiforge.ui.component.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 顶部栏左右侧边栏展开/收起对称矢量图标集（24dp 视口，8pt 网格对齐）。
 *
 * - 展开态（Filled）：对应侧边栏区域实心填充，直观标识面板当前处于打开状态；
 * - 收起态（Outlined）：对应侧边栏区域为空心线框，直观标识面板当前处于收起状态。
 */
object SidebarToggleIcons {

    private val BlackFill = SolidColor(Color.Black)

    /** 左侧边栏已展开（点击收起）图标 */
    val PanelLeftFilled: ImageVector by lazy {
        buildPanelIcon(
            name = "PanelLeftFilled",
            isLeft = true,
            isFilled = true
        )
    }

    /** 左侧边栏已收起（点击展开）图标 */
    val PanelLeftOutlined: ImageVector by lazy {
        buildPanelIcon(
            name = "PanelLeftOutlined",
            isLeft = true,
            isFilled = false
        )
    }

    /** 右侧边栏已展开（点击收起）图标 */
    val PanelRightFilled: ImageVector by lazy {
        buildPanelIcon(
            name = "PanelRightFilled",
            isLeft = false,
            isFilled = true
        )
    }

    /** 右侧边栏已收起（点击展开）图标 */
    val PanelRightOutlined: ImageVector by lazy {
        buildPanelIcon(
            name = "PanelRightOutlined",
            isLeft = false,
            isFilled = false
        )
    }

    private fun buildPanelIcon(
        name: String,
        isLeft: Boolean,
        isFilled: Boolean
    ): ImageVector {
        val dividerX = if (isLeft) 9.5f else 14.5f
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // 1. 展开态先绘制侧边栏实心区域（与外框圆角内壁贴合）
            if (isFilled) {
                path(
                    fill = BlackFill,
                    pathFillType = PathFillType.NonZero
                ) {
                    if (isLeft) {
                        moveTo(3.4f, 4.4f)
                        lineTo(dividerX, 4.4f)
                        lineTo(dividerX, 19.6f)
                        lineTo(3.4f, 19.6f)
                        close()
                    } else {
                        moveTo(dividerX, 4.4f)
                        lineTo(20.6f, 4.4f)
                        lineTo(20.6f, 19.6f)
                        lineTo(dividerX, 19.6f)
                        close()
                    }
                }
            }

            // 2. 外层圆角矩形窗口边框 (x: 3..21, y: 4..20, r = 2)
            path(
                stroke = BlackFill,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 4f)
                lineTo(19f, 4f)
                quadTo(21f, 4f, 21f, 6f)
                lineTo(21f, 18f)
                quadTo(21f, 20f, 19f, 20f)
                lineTo(5f, 20f)
                quadTo(3f, 20f, 3f, 18f)
                lineTo(3f, 6f)
                quadTo(3f, 4f, 5f, 4f)
                close()
            }

            // 3. 垂直分割线
            path(
                stroke = BlackFill,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Butt
            ) {
                moveTo(dividerX, 4.5f)
                lineTo(dividerX, 19.5f)
            }
        }.build()
    }
}
