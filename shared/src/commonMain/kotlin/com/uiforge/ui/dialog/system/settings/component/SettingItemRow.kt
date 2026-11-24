package com.uiforge.ui.dialog.system.settings.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uiforge.ui.component.tip
import com.uiforge.ui.theme.LocalAppSpacing

/**
 * 设置弹窗工业流线两列行容器 (SettingItemRow)。
 *
 * 核心设计范式：
 * 1. 【带功能介绍项 (subtitle != null)】：
 *    - 第一行：左侧标题与右侧操作控件直接同行左右对称对齐，高度紧凑（仅约 28dp~32dp）；
 *    - 第二行：功能介绍与说明文案完全独立整行舒展展开（Full-Width Description），充分利用全宽，
 *      文字 1~2 行自然平铺，彻底消除横向狭窄挤压与垂直虚高空洞；
 * 2. 【无功能介绍的纯属性项 (subtitle == null)】：
 *    - 纯单行双列绝对垂直共线，右侧控件统一设置 320dp 黄金比例限宽，左右对称。
 */
@Composable
fun SettingItemRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    controlMaxWidth: Dp = 320.dp,
    tooltip: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val spacing = LocalAppSpacing.current
    val dynamicTitleStyle = if (spacing.isCompact) {
        MaterialTheme.typography.bodySmall
    } else {
        MaterialTheme.typography.bodyMedium
    }

    if (!subtitle.isNullOrBlank()) {
        // ── 带功能介绍项：整行独立舒展范式 ──
        Column(
            modifier = modifier
                .fillMaxWidth()
                .then(if (tooltip != null) Modifier.tip(tooltip) else Modifier)
                .padding(vertical = 3.dp)
        ) {
            // 第一行：标题 + 右侧操作控件 (同行左右对称)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 32.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = dynamicTitleStyle.copy(
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f).padding(end = spacing.medium)
                )

                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.widthIn(max = controlMaxWidth),
                    content = content
                )
            }

            // 第二行：功能介绍整行独立展开 (充裕全宽，致密平铺)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f)
                ),
                modifier = Modifier.fillMaxWidth().padding(top = 1.dp)
            )
        }
    } else {
        // ── 无功能介绍项：纯单行双列绝对垂直共线范式 ──
        Row(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp)
                .then(if (tooltip != null) Modifier.tip(tooltip) else Modifier)
                .padding(vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                maxLines = 1,
                softWrap = false,
                style = dynamicTitleStyle.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.weight(1f).padding(end = spacing.medium)
            )

            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.widthIn(min = 280.dp, max = controlMaxWidth),
                content = content
            )
        }
    }
}
