package com.uiforge.ui.uistudio.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.uiforge.ui.component.AppIconButton
import com.uiforge.ui.component.AppIconButtonTier
import com.uiforge.ui.component.AppIconButtonVariant
import com.uiforge.ui.theme.AppShapes
import com.uiforge.ui.theme.LocalAppSpacing
import com.uiforge.ui.theme.selectedBackground
import com.uiforge.ui.theme.selectedBorder
import org.jetbrains.compose.resources.stringResource
import uiforge.composeapp.generated.resources.Res
import uiforge.composeapp.generated.resources.uistudio_asset_batch_delete_tip
import uiforge.composeapp.generated.resources.uistudio_asset_clear_selection_tip
import uiforge.composeapp.generated.resources.uistudio_asset_select_all_tip
import uiforge.composeapp.generated.resources.uistudio_asset_selected_count

/**
 * UI Studio 素材多选批量操作条组件。
 *
 * 当在素材库中多选切片 (selectedAssetHashes.size > 1) 时原位替换标题栏右侧工具条展示，
 * 提供已选项数提示、一键全选、清空选择以及批量删除二次确认触发。
 *
 * @param selectedCount 当前选中的素材数量
 * @param onSelectAll 全选回调
 * @param onClearSelection 清空选择回调
 * @param onDeleteRequested 触发批量删除请求回调
 * @param modifier 外部修饰符
 */
@Composable
fun UIStudioAssetBatchBar(
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onDeleteRequested: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = LocalAppSpacing.current
    val dynamicBadgeStyle = if (spacing.isCompact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium

    Surface(
        shape = AppShapes.medium,
        color = MaterialTheme.colorScheme.selectedBackground,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.selectedBorder),
        tonalElevation = spacing.inspectorFieldPaddingVertical,
        modifier = modifier.height(spacing.inspectorFieldHeight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = spacing.extraSmall),
            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(Res.string.uistudio_asset_selected_count, selectedCount),
                style = dynamicBadgeStyle.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            // 操作按钮组
            Row(
                horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 全选
                AppIconButton(
                    imageVector = Icons.Default.SelectAll,
                    onClick = onSelectAll,
                    tier = AppIconButtonTier.MICRO,
                    variant = AppIconButtonVariant.GHOST,
                    tooltip = stringResource(Res.string.uistudio_asset_select_all_tip)
                )

                // 清空选择
                AppIconButton(
                    imageVector = Icons.Default.Close,
                    onClick = onClearSelection,
                    tier = AppIconButtonTier.MICRO,
                    variant = AppIconButtonVariant.GHOST,
                    tooltip = stringResource(Res.string.uistudio_asset_clear_selection_tip)
                )

                // 批量删除
                AppIconButton(
                    imageVector = Icons.Default.Delete,
                    onClick = onDeleteRequested,
                    tier = AppIconButtonTier.MICRO,
                    variant = AppIconButtonVariant.FILLED_TONAL,
                    tint = MaterialTheme.colorScheme.error,
                    tooltip = stringResource(Res.string.uistudio_asset_batch_delete_tip, selectedCount)
                )
            }
        }
    }
}
