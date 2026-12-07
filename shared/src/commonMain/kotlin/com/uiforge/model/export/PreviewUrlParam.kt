package com.uiforge.model.export

import kotlinx.serialization.Serializable

/**
 * 游戏预览 URL 自定义查询参数条目。
 *
 * @property key 参数名（例如 "gameId"、"demo"）
 * @property value 参数值（例如 "1001"、"1"）
 * @property enabled 是否在打开预览链接时附加该参数
 */
@Serializable
data class PreviewUrlParam(
    val key: String = "",
    val value: String = "",
    val enabled: Boolean = true
)
