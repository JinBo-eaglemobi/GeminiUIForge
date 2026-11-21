package org.gemini.ui.forge.model.export

import kotlinx.serialization.Serializable

/**
 * 导出静态资源清单与初始化代码配置模型 (UIExportManifest)。
 * 物理生成文件路径：build/res/layout/export_manifest.json。
 *
 * 核心架构定位：
 * 专职向嵌入的 AI 架构师提供当前导出格式的标准初始化调用代码范式，
 * 供 AI 自主构建与挂载游戏界面，导出程序本体不参与具体业务代码编写与运行。
 *
 * @property format 导出的资源格式模式 (SEPARATE_JSON / BUNDLE_JSON / BINARY_BUNDLE)
 * @property timestamp 导出时间戳 (毫秒)
 * @property mainPageId 主入口页面 ID (例如 "Main")
 * @property exportedPages 导出的全部页面文件相对路径列表
 * @property initCodeSnippet 专属于当前导出格式的标准纯代码初始化代码配置片段
 */
@Serializable
data class UIExportManifest(
    val format: UIExportFormat,
    val timestamp: Long = org.gemini.ui.forge.getCurrentTimeMillis(),
    val mainPageId: String = "Main",
    val exportedPages: List<String> = emptyList(),
    val initCodeSnippet: String
)
