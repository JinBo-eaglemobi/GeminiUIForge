package com.uiforge.model.ai

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.uiforge.ui.theme.brandNeutral
import com.uiforge.ui.theme.warning

/**
 * AI 模型能力分组定义。
 *
 * 全能多模态推理系列排在首位，专属视觉生图系列排在次位。
 */
enum class AiModelGroup(
    val title: String,
    val icon: ImageVector
) {
    /** ✨ 全能多模态推理系列（具备深度多轮视觉理解与混合思维链推理） */
    MULTIMODAL_REASONING(
        title = "全能多模态推理系列",
        icon = Icons.Default.Psychology
    ),

    /** 🎨 专属视觉生图系列（专为游戏美术、按钮、图标与原图切片生成优化） */
    IMAGE_SPECIALIZED(
        title = "专属视觉生图系列",
        icon = Icons.Default.AutoAwesome
    );

    /**
     * 动态解析分组语义品牌色（收拢至 MaterialTheme.colorScheme）
     */
    @Composable
    fun resolveBrandColor(): Color = when (this) {
        MULTIMODAL_REASONING -> MaterialTheme.colorScheme.brandNeutral
        IMAGE_SPECIALIZED -> MaterialTheme.colorScheme.warning
    }
}
