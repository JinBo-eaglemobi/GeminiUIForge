package com.uiforge.service.sandbox

/**
 * 单页面布局解析过程中的计数统计与缺失资源记录。
 */
class SandboxPageParseStats(
    var nodeCount: Int = 0,
    var totalAssetRefs: Int = 0,
    var resolvedAssets: Int = 0,
    val missingUrls: MutableList<String> = mutableListOf()
)
