package com.uiforge.ui.component.chat.traffic

/**
 * 网络通信归档统计摘要数据模型
 */
internal data class StatsInfo(
    val total: Int,
    val reqCount: Int,
    val respCount: Int,
    val sizeStr: String
)
