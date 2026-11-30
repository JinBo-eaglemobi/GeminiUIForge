package com.uiforge.ui.uistudio.model

/**
 * AI 对话生图资产管理条目。
 * 关联 AI 返回生成的图片路径与其所在会话、消息轮次，支持回溯跳转到对应对话位置。
 *
 * @property imageUri 生成图片的本地路径或 Data URI
 * @property messageId 生成该图片的 AI 回复消息 ID
 * @property sessionId 所属对话会话 ID
 * @property sessionTitle 所属对话会话标题
 * @property promptSummary 对应的用户提示词或回复摘要
 * @property modelName 生成所使用的模型名称
 * @property timestamp 生成时间戳
 * @property isMessageStillExists 对应消息是否仍然存在于会话消息列表中
 */
data class AiGeneratedAssetEntry(
    val imageUri: String,
    val messageId: String,
    val sessionId: String,
    val sessionTitle: String,
    val promptSummary: String,
    val modelName: String? = null,
    val timestamp: Long = 0L,
    val isMessageStillExists: Boolean = true
)
