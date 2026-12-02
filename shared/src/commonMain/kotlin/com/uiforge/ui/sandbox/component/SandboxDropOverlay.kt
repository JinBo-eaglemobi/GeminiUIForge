package com.uiforge.ui.sandbox.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.sandbox_drop_hint_desc
import uiforge.composeapp.generated.resources.sandbox_drop_hint_title

/**
 * 全局拖放沙盒轻量悬浮指示层。
 *
 * 采用非遮挡式窗口微高亮描边与顶部居中提示胶囊，既清晰引导外部 `.json` / `.md` 文件拖入沙盒预览，
 * 又不遮挡底层资产库、聊天输入框等局部精准拖放接收区。
 */
@Composable
fun SandboxDropOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 60)),
        exit = fadeOut(animationSpec = tween(durationMillis = 80)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(spacing.sandboxFocusBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                border = BorderStroke(spacing.sandboxOverlayStrokeWidth, MaterialTheme.colorScheme.primary),
                shape = AppShapes.medium,
                shadowElevation = spacing.small,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = spacing.extraLarge)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    modifier = Modifier.padding(horizontal = spacing.large, vertical = spacing.small)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(spacing.sandboxOverlayIconSize)
                    )
                    Column {
                        Text(
                            text = stringResource(Res.string.sandbox_drop_hint_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(Res.string.sandbox_drop_hint_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
