package com.uiforge.model.ai

import kotlinx.serialization.Serializable

/**
 * AI 模型目录外置缓存文件数据结构（对应 `models/ai_models.json`）。
 *
 * @property schemaVersion 结构版本号，用于后续字段平滑迁移
 * @property updatedAtEpochMs 最近一次从远端成功更新的时间戳（毫秒；0 表示来自内置默认缓存）
 * @property defaults 外置各业务角色默认模型 ID 映射（代码内零硬编码）
 * @property models 模型条目集合
 */
@Serializable
data class AiModelCatalog(
    val schemaVersion: Int = 1,
    val updatedAtEpochMs: Long = 0L,
    val defaults: AiModelDefaultsConfig = AiModelDefaultsConfig(),
    val models: List<AiModelInfo> = emptyList()
)
