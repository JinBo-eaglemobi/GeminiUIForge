package org.gemini.ui.forge.model.export

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/**
 * 纯代码 UIFactory 布局配置合包清单模型 (IUILayoutBundle)。
 * 对应生成的静态文件路径恒为 res/layout/bundle.json。
 * 支持游戏端通过 UIFactory.registerBundle 一次性批量注册全工程页面。
 *
 * @property version 合包格式规范版本（默认 "1.0"）
 * @property timestamp 合包生成时间戳（毫秒）
 * @property layouts 全工程各页面的标准路径与配置字典（Key 形如 "res/layout/Main.json"）
 */
@Serializable
data class UIFactoryLayoutBundle(
    val version: String = "1.0",
    val timestamp: Long = org.gemini.ui.forge.getCurrentTimeMillis(),
    val layouts: Map<String, JsonObject> = emptyMap()
)
