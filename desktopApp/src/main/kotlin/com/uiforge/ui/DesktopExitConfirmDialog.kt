package com.uiforge.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.uiforge.ui.component.AppButton
import com.uiforge.ui.component.AppButtonTier
import com.uiforge.ui.component.AppButtonVariant
import com.uiforge.ui.component.dialog.AppDialogHeader
import com.uiforge.ui.component.dialog.AppDraggableDialog
import com.uiforge.ui.theme.LocalAppSpacing

/**
 * PC 桌面端专用的应用程序退出二次确认弹窗。
 * 遵循破坏性操作确认规范，包含「取消」与「确认退出」双按钮标准操作栏。
 */
@Composable
fun DesktopExitConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val spacing = LocalAppSpacing.current

    AppDraggableDialog(
        onDismissRequest = onDismiss
    ) { draggableState ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 24.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
            modifier = Modifier.width(spacing.dialogConfirmWidth)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = spacing.medium)
            ) {
                // 1. 顶部标题栏
                AppDialogHeader(
                    title = "退出 UI Forge",
                    state = draggableState,
                    onClose = onDismiss
                )

                // 2. 正文提示文案
                Text(
                    text = "确定要退出 UI Forge 应用程序吗？所有未保存的设计和排版可能会丢失。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.small)
                )

                Spacer(modifier = Modifier.height(spacing.medium))

                // 3. 底部操作按钮区域（取消 + 确认退出双按钮）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = spacing.medium),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small, Alignment.End)
                ) {
                    AppButton(
                        text = "取消",
                        tier = AppButtonTier.STANDARD,
                        variant = AppButtonVariant.OUTLINED,
                        onClick = onDismiss
                    )

                    AppButton(
                        text = "确认退出",
                        tier = AppButtonTier.STANDARD,
                        variant = AppButtonVariant.DESTRUCTIVE,
                        onClick = onConfirm
                    )
                }
            }
        }
    }
}
