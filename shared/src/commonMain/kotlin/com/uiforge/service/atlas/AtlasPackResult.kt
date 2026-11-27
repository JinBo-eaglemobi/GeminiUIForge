package com.uiforge.service.atlas

/**
 * 完整图集打包结果（支持「单坐标配置 + 多张图」与「一图一配置」双模式）。
 *
 * @property pages 打包生成的所有图集图片页列表（如 `atlas_0.png`、`atlas_1.png`）
 * @property sharedMetaFileName 单坐标配置模式下的共用描述文件名（如 `atlas.json` 或 `atlas.atlas`）；一图一配置模式下为 null
 * @property sharedMetaContent 单坐标配置模式下的共用描述文件内容；一图一配置模式下为 null
 */
data class AtlasPackResult(
    val pages: List<AtlasPageResult>,
    val sharedMetaFileName: String? = null,
    val sharedMetaContent: String? = null
)
