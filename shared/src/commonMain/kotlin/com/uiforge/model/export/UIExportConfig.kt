package com.uiforge.model.export

import kotlinx.serialization.Serializable

/**
 * UI Studio 导出工程专属持久化配置模型。
 * 记录在 template.json 中，初次使用时由融合弹窗引导用户配置，后续默认直接以此方式导出。
 *
 * @property format 导出的资源编码格式（默认 PLAIN_JSON 明文格式）
 * @property outputLayoutDir 布局文件存放相对路径（相对于 build/，默认 "res/layout"）
 * @property outputAssetDir 切片资源存放相对路径（相对于 build/，默认 "res/gameui"）
 * @property autoBundleRebuild 导出完成后是否自动执行一次轻量打包或触发通知
 * @property packAtlas 是否将图片切片资源合并为图集导出（默认 false，保持散图导出向后兼容）
 * @property atlasMaxSize 单张图集最大宽高限制（像素，默认 2048，可选 1024 / 2048 / 4096；单张放不下时自动拆分为多张图集图片）
 * @property atlasPadding 图集内切片间距（像素，默认 0）
 * @property atlasPowerOfTwo 是否将图集尺寸向上对齐至 2 的幂次方（默认 false，即默认启用紧凑 NPOT 尺寸）
 * @property atlasMetadataFormat 图集描述文件格式（默认 JSON）
 * @property atlasSingleMetadata 是否所有图集图片共用单个坐标配置文件（默认 true：1 个配置文件 + 多张图集图片；false：每张图集图片对应 1 个配置文件）
 */
@Serializable
data class UIExportConfig(
    val format: UIExportFormat = UIExportFormat.PLAIN_JSON,
    val outputLayoutDir: String = "res/layout",
    val outputAssetDir: String = "res/gameui",
    val autoBundleRebuild: Boolean = true,
    val packAtlas: Boolean = false,
    val atlasMaxSize: Int = 2048,
    val atlasPadding: Int = 0,
    val atlasPowerOfTwo: Boolean = false,
    val atlasMetadataFormat: AtlasMetadataFormat = AtlasMetadataFormat.JSON,
    val atlasSingleMetadata: Boolean = true
)
