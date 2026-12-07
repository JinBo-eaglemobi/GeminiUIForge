package com.uiforge.model.ai

/**
 * AI 模型在工作室中的展示元数据包装。
 *
 * @property model 通用模型信息实体
 * @property group 模型所属能力分组
 * @property badge 特性徽标（如 旗舰 / 轻量 / 最新 / 通用）
 * @property summaryZh 简短功能说明
 */
data class AiModelMeta(
    val model: AiModelInfo,
    val group: AiModelGroup,
    val badge: String,
    val summaryZh: String
)
