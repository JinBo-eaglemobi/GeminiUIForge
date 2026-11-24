package com.uiforge.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Compose Material 3 [ColorScheme] 专属工业流线扩展色彩体系 (ColorSchemeExt)。
 *
 * 遵循极简单一 API 入口原则：
 * 业务组件无论访问官方原生色彩角色还是自研扩展语义色彩，统一通过 `MaterialTheme.colorScheme.*` 直接调用。
 */

/**
 * 选中卡片/条目的细腻中性冷灰高光描边
 */
val ColorScheme.selectedBorder: Color
    get() = Color(0xFFECEFF4).copy(alpha = 0.65f)

/**
 * 选中卡片/条目的深炭微提亮底板
 */
val ColorScheme.selectedBackground: Color
    get() = surfaceContainerHighest.copy(alpha = 0.85f)

/**
 * 未选中卡片的平整深炭底板
 */
val ColorScheme.cardBackground: Color
    get() = surfaceContainerHighest.copy(alpha = 0.35f)

/**
 * 破坏性危险操作（如清除配置）的常态中性深炭灰边框（与保存配置完全一致，绝不常态顶着刺眼红框）
 */
val ColorScheme.destructiveBorder: Color
    get() = outlineVariant.copy(alpha = 0.65f)

/**
 * 破坏性危险操作的内敛柔和暗红文字
 */
val ColorScheme.destructiveContent: Color
    get() = error.copy(alpha = 0.9f)

/**
 * 只读完整路径指示条的中性深炭底板
 */
val ColorScheme.pathBannerBackground: Color
    get() = surfaceVariant.copy(alpha = 0.22f)

/**
 * 工业微胶囊标签的深炭灰底板
 */
val ColorScheme.badgeBackground: Color
    get() = surfaceVariant.copy(alpha = 0.6f)

/**
 * 工业微胶囊标签的浅冷灰文字
 */
val ColorScheme.badgeContent: Color
    get() = onSurfaceVariant.copy(alpha = 0.9f)

/**
 * 全局统一业务成功/就绪/运行状态绿色 (Success)
 */
val ColorScheme.success: Color
    get() = Color(0xFF10B981)

/**
 * 成功状态微底板
 */
val ColorScheme.successContainer: Color
    get() = Color(0xFF10B981).copy(alpha = 0.15f)

/**
 * 全局统一业务警示/未保存脏数据点/吸附中状态橙色 (Warning)
 */
val ColorScheme.warning: Color
    get() = Color(0xFFF59E0B)

/**
 * 警告状态微底板
 */
val ColorScheme.warningContainer: Color
    get() = Color(0xFFF59E0B).copy(alpha = 0.15f)

/**
 * 全局统一信息蓝色 (Info)
 */
val ColorScheme.info: Color
    get() = primary

/**
 * 信息状态微底板
 */
val ColorScheme.infoContainer: Color
    get() = primaryContainer
