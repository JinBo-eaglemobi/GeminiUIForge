package com.uiforge.ui.component.markdown

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppIconButtonVariant
import com.uiforge.ui.theme.codeAccent

/**
 * 代码行号旁微型折叠/展开触发手柄（一文件一 Composable）。
 *
 * 严格遵循 `AppIconButtonTier.MICRO` 四阶尺寸守恒规范（20dp 容器 / 12dp 图标 / 4dp 圆角），
 * 并由外层视口裁剪器（Viewport Culling）按需挂载于当前可视窗口内的可折叠行。
 */
@Composable
fun CodeLineFoldHandle(
    isFolded: Boolean,
    tooltip: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppIconButton(
        onClick = onToggle,
        imageVector = if (isFolded) Icons.Default.ChevronRight else Icons.Default.ExpandMore,
        contentDescription = tooltip,
        tooltip = tooltip,
        tier = AppIconButtonTier.MICRO,
        variant = AppIconButtonVariant.GHOST,
        tint = if (isFolded) MaterialTheme.colorScheme.codeAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        modifier = modifier
    )
}
