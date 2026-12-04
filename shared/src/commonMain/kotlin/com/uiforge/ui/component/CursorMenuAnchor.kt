package com.uiforge.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 光标定位零尺寸菜单锚点容器。
 *
 * 用于在指针右键或长按触发位置精确放置零宽高的虚拟锚点 [Box]，
 * 供内部 [AppMenu] 等浮层菜单就近弹出定位，不占用任何实际布局空间。
 *
 * @param anchorOffset 相对于父容器坐标系的锚点偏移量（像素）
 * @param modifier 外部修饰符
 * @param content 挂载于该锚点坐标上的浮层菜单内容插槽
 */
@Composable
fun CursorMenuAnchor(
    anchorOffset: Offset,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    // 使用 0.dp 占位并在布局阶段偏移至指针坐标，确保菜单贴合光标弹出而不影响父容器排版
    Box(
        modifier = modifier
            .offset { IntOffset(anchorOffset.x.roundToInt(), anchorOffset.y.roundToInt()) }
            .size(0.dp)
    ) {
        content()
    }
}
