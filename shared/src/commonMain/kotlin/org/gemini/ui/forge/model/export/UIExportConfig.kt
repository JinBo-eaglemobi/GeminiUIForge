package org.gemini.ui.forge.model.export

import kotlinx.serialization.Serializable

/**
 * UI Studio 导出工程专属持久化配置模型。
 * 记录在 template.json 中，初次使用时由融合弹窗引导用户配置，后续默认直接以此方式导出。
 *
 * @property format 导出的资源格式模式（默认 SEPARATE_JSON 散装文件）
 * @property outputLayoutDir 布局文件存放相对路径（相对于 build/，默认 "res/layout"）
 * @property outputAssetDir 切片资源存放相对路径（相对于 build/，默认 "res/gameui"）
 * @property autoBundleRebuild 导出完成后是否自动执行一次轻量打包或触发通知
 */
@Serializable
data class UIExportConfig(
    val format: UIExportFormat = UIExportFormat.SEPARATE_JSON,
    val outputLayoutDir: String = "res/layout",
    val outputAssetDir: String = "res/gameui",
    val autoBundleRebuild: Boolean = true
)
