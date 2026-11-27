package com.uiforge.ui.uistudio.verify

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uiforge.model.ui.SerialRect
import com.uiforge.ui.component.InspectorPropRow
import com.uiforge.ui.component.InspectorSectionHeader
import com.uiforge.ui.component.NumberOutlinedTextField
import com.uiforge.ui.component.SelectAllOutlinedTextField
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.LocalAppSpacing
import kotlin.math.roundToInt
import com.uiforge.ui.common.VerticalScrollbarAdapter

/**
 * 切片预审校对弹窗右侧固定属性面板 (Inspector)
 *
 * 遵循一文件一 Composable 铁律。固定展示在最右侧，
 * 未选中时显示占位引导，选中时支持实时编辑图元名称、分类及几何坐标。
 *
 * @param selectedItem 当前选中的图元实体（为空时展示占位引导）
 * @param onDeselect 取消选中回调
 * @param onUpdateItem 更新图元属性回调
 * @param onDeleteItem 删除当前图元回调
 * @param modifier 外部修饰符
 */
@Composable
fun AssetSlicePropertyPanel(
    selectedItem: EditableSliceItem?,
    onDeselect: () -> Unit,
    onUpdateItem: (EditableSliceItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    modifier: Modifier = Modifier,
    onSnapItem: ((EditableSliceItem) -> Unit)? = null
) {
    val spacing = LocalAppSpacing.current

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(spacing.medium)
    ) {
        // 顶部 Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(spacing.small))
                Text(
                    text = "图元属性 (Inspector)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            if (selectedItem != null) {
                IconButton(
                    onClick = onDeselect,
                    modifier = Modifier.size(28.dp).tip("取消选中")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.medium))

        if (selectedItem == null) {
            // 未选中图元时的空状态占位
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(spacing.small))
                    Text(
                        text = "未选中任何图元",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(spacing.extraSmall))
                    Text(
                        text = "请在画布或左侧元件列表中\n点击选择图元以编辑其属性",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // 选中图元的属性表单
            val formScrollState = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(formScrollState)
                        .padding(end = spacing.small)
                ) {
                // 1. 基础信息段
                var isBasicExpanded by remember { mutableStateOf(true) }
                InspectorSectionHeader(
                    title = "基础信息",
                    isExpanded = isBasicExpanded,
                    onToggle = { isBasicExpanded = !isBasicExpanded }
                )

                if (isBasicExpanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(spacing.inspectorRowSpacing),
                        modifier = Modifier.fillMaxWidth().padding(bottom = spacing.inspectorRowSpacing)
                    ) {
                        InspectorPropRow(label = "图元 ID") {
                            Text(
                                text = selectedItem.id,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        InspectorPropRow(label = "图元名称") {
                            SelectAllOutlinedTextField(
                                value = selectedItem.name,
                                onValueChange = { onUpdateItem(selectedItem.copy(name = it)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        InspectorPropRow(label = "业务分类") {
                            SelectAllOutlinedTextField(
                                value = selectedItem.category,
                                onValueChange = { onUpdateItem(selectedItem.copy(category = it)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 2. 几何坐标与尺寸 (X, Y, W, H)
                var isTransformExpanded by remember { mutableStateOf(true) }
                InspectorSectionHeader(
                    title = "几何坐标与尺寸",
                    isExpanded = isTransformExpanded,
                    onToggle = { isTransformExpanded = !isTransformExpanded }
                )

                if (isTransformExpanded) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(spacing.inspectorRowSpacing),
                        modifier = Modifier.fillMaxWidth().padding(bottom = spacing.inspectorRowSpacing)
                    ) {
                        val bounds = selectedItem.bounds
                        var xText by remember(bounds.left) { mutableStateOf(bounds.left.roundToInt().toString()) }
                        var yText by remember(bounds.top) { mutableStateOf(bounds.top.roundToInt().toString()) }
                        InspectorPropRow(label = "位置") {
                            NumberOutlinedTextField(
                                value = xText,
                                onValueChange = { input ->
                                    xText = input
                                    input.toIntOrNull()?.let { newVal ->
                                        val w = bounds.width
                                        onUpdateItem(selectedItem.copy(bounds = SerialRect(newVal.toFloat(), bounds.top, newVal + w, bounds.bottom)))
                                    }
                                },
                                prefixTag = "X",
                                isFloat = false,
                                modifier = Modifier.weight(1f).tip("水平坐标 X (px)")
                            )
                            NumberOutlinedTextField(
                                value = yText,
                                onValueChange = { input ->
                                    yText = input
                                    input.toIntOrNull()?.let { newVal ->
                                        val h = bounds.height
                                        onUpdateItem(selectedItem.copy(bounds = SerialRect(bounds.left, newVal.toFloat(), bounds.right, newVal + h)))
                                    }
                                },
                                prefixTag = "Y",
                                isFloat = false,
                                modifier = Modifier.weight(1f).tip("垂直坐标 Y (px)")
                            )
                        }

                        var wText by remember(bounds.width) { mutableStateOf(bounds.width.roundToInt().toString()) }
                        var hText by remember(bounds.height) { mutableStateOf(bounds.height.roundToInt().toString()) }
                        InspectorPropRow(label = "尺寸") {
                            NumberOutlinedTextField(
                                value = wText,
                                onValueChange = { input ->
                                    wText = input
                                    input.toIntOrNull()?.let { newVal ->
                                        val safeW = newVal.coerceAtLeast(8)
                                        onUpdateItem(selectedItem.copy(bounds = SerialRect(bounds.left, bounds.top, bounds.left + safeW, bounds.bottom)))
                                    }
                                },
                                prefixTag = "W",
                                isFloat = false,
                                modifier = Modifier.weight(1f).tip("宽度 W (px)")
                            )
                            NumberOutlinedTextField(
                                value = hText,
                                onValueChange = { input ->
                                    hText = input
                                    input.toIntOrNull()?.let { newVal ->
                                        val safeH = newVal.coerceAtLeast(8)
                                        onUpdateItem(selectedItem.copy(bounds = SerialRect(bounds.left, bounds.top, bounds.right, bounds.top + safeH)))
                                    }
                                },
                                prefixTag = "H",
                                isFloat = false,
                                modifier = Modifier.weight(1f).tip("高度 H (px)")
                            )
                        }
                    }
                }
            }
            VerticalScrollbarAdapter(
                scrollState = formScrollState,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
            )
        }

        Spacer(modifier = Modifier.height(spacing.medium))

            // 自适应贴合图片范围按钮
            FilledTonalButton(
                onClick = { onSnapItem?.invoke(selectedItem) },
                modifier = Modifier.fillMaxWidth().tip("根据当前图片内容轮廓，自动吸附并贴合该图元边缘与宽高"),
                enabled = onSnapItem != null
            ) {
                Icon(
                    imageVector = Icons.Default.AutoFixHigh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(spacing.small))
                Text("自适应贴合图片范围", fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(spacing.small))

            // 删除当前图元按钮
            OutlinedButton(
                onClick = { onDeleteItem(selectedItem.id) },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().tip("删除此图元")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(spacing.small))
                Text("删除图元")
            }
        }
    }
}
