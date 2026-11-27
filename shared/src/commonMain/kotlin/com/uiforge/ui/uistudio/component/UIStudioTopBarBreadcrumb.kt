package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.uistudio.UIStudioState
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.uistudio_default_project_name

/**
 * UI Studio 顶部栏左侧扩展面包屑内容：工程名称 + 当前画布视图分辨率药丸。
 *
 * @param state UI Studio 当前状态
 */
@Composable
fun RowScope.UIStudioTopBarBreadcrumb(state: UIStudioState) {
    val spacing = LocalAppSpacing.current
    val dynamicTitleStyle = if (spacing.isCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge
    val dynamicPillStyle = if (spacing.isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium
    val projectName = state.project?.projectId ?: stringResource(Res.string.uistudio_default_project_name)

    // 项目名称
    Text(
        text = projectName,
        style = dynamicTitleStyle.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface
    )

    // 画布当前视图分辨率药丸
    val currentView = state.currentView
    val currentW = currentView?.width?.toInt() ?: state.canvasWidth.toInt()
    val currentH = currentView?.height?.toInt() ?: state.canvasHeight.toInt()

    Surface(
        shape = AppShapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
    ) {
        Text(
            text = "$currentW × $currentH",
            style = dynamicPillStyle,
            color = MaterialTheme.colorScheme.outline,
            modifier = Modifier.padding(
                horizontal = spacing.small,
                vertical = spacing.inspectorFieldPaddingVertical
            )
        )
    }
}
