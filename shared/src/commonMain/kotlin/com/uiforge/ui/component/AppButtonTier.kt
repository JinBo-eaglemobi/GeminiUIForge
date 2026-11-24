package com.uiforge.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.uiforge.ui.theme.AppSpacing

/**
 * 全局统一标准操作按钮尺寸分级体系 (AppButtonTier)。
 *
 * 遵循 8pt/4pt 人机工程学空间网格系统与严格的尺寸比例守恒定律：
 * - [COMPACT]：紧凑型（高 28dp / 字号 11sp / 图标 14dp / 圆角 6dp），适用于侧边栏、工具条内嵌、表格行内操作；
 * - [STANDARD]：标准型（高 32dp / 字号 12sp / 图标 16dp / 圆角 8dp），弹窗底部主操作栏、面板 Header 控制等默认标准尺寸；
 * - [LARGE]：大号型（高 36dp / 字号 13sp / 图标 18dp / 圆角 8dp），适用于主界面核心引导按钮、欢迎页大动作按钮。
 */
enum class AppButtonTier {
    /** 紧凑型：高 28dp，内边距横向 10dp */
    COMPACT,

    /** 标准型：高 32dp，内边距横向 14dp（默认） */
    STANDARD,

    /** 大号型：高 36dp，内边距横向 18dp */
    LARGE;

    /**
     * 计算当前尺寸级别的按钮容器固定物理高度
     */
    fun buttonHeight(spacing: AppSpacing): Dp = when (this) {
        COMPACT -> 28.dp
        STANDARD -> 32.dp
        LARGE -> 36.dp
    }

    /**
     * 当前尺寸级别的标准内边距
     */
    val contentPadding: PaddingValues
        get() = when (this) {
            COMPACT -> PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            STANDARD -> PaddingValues(horizontal = 14.dp, vertical = 0.dp)
            LARGE -> PaddingValues(horizontal = 18.dp, vertical = 0.dp)
        }

    /**
     * 当前尺寸级别的文字字号
     */
    val fontSize: TextUnit
        get() = when (this) {
            COMPACT -> 11.sp
            STANDARD -> 12.sp
            LARGE -> 13.sp
        }

    /**
     * 当前尺寸级别的伴生图标尺寸
     */
    val iconSize: Dp
        get() = when (this) {
            COMPACT -> 14.dp
            STANDARD -> 16.dp
            LARGE -> 18.dp
        }

    /**
     * 当前尺寸级别的工业几何默认微圆角半径（坚决告别药丸胶囊）
     */
    val defaultCornerRadius: Dp
        get() = when (this) {
            COMPACT -> 6.dp
            STANDARD, LARGE -> 8.dp
        }
}
