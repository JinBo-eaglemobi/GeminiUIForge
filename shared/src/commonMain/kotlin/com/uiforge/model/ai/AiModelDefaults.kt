package com.uiforge.model.ai

/**
 * 通用 AI 模型最小兜底构造器。
 *
 * 不包含任何硬编码模型 ID 常量；所有默认模型 ID 均由外置配置与能力规则动态提供。
 */
object AiModelDefaults {

    /**
     * 当外部缓存尚未就绪或目标模型 ID 不在当前列表中时，按模型名称构造最小可用的安全兜底实体。
     */
    fun fallbackModel(modelName: String): AiModelInfo {
        val cleanName = modelName.trim()
        val isImage = cleanName.contains("image", ignoreCase = true) ||
            cleanName.contains("banana", ignoreCase = true)
        return AiModelInfo(
            modelName = cleanName,
            displayName = cleanName,
            description = "",
            supportedMethods = listOf("generateContent"),
            supportsThinking = !isImage
        )
    }
}
