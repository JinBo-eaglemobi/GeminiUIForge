package com.uiforge.state.ui

import kotlinx.serialization.Serializable
import com.uiforge.data.TemplateFile
import com.uiforge.model.export.UIExportConfig
import com.uiforge.model.ui.BlockProperties
import com.uiforge.model.ui.UIBlock
import com.uiforge.model.ui.UIBlockType
import com.uiforge.model.ui.UIPage
import com.uiforge.model.ui.UIStudioPage
import com.uiforge.model.ui.UIViewFolder

/**
 * 顶级数据模型：应用模板工程 (ProjectState)
 * 整个模板所有数据序列化落盘的最外层容器结构，通常保存为 `<模板名>.json`。
 * @property projectId 模板的项目 ID 或名称
 * @property globalTheme 整个项目的宏观主题风格（大模型分析得出）
 * @property referenceImages 参与模板分析的所有原始参考图的本地归档路径列表
 * @property pages 该项目内部包含的不同游戏/展示页面集合
 * @property createdAt 模板创建时间戳（毫秒）
 */
@Serializable
data class ProjectState(
    val projectId: String = "default_project",
    val globalTheme: String = "classic casino",
    /** 整个生成模块的风格定义 (持久化保存) */
    val globalStyle: String = "",
    /** 生成模块选中的参考图本地路径 (持久化保存) */
    val styleReferenceUri: TemplateFile? = null,
    val referenceImages: List<TemplateFile> = emptyList(), // 多参考图路径列表
    val pages: List<UIPage> = emptyList(),
    /** UI Studio 独立工作台的视图界面集合（图元模型为 UIStudioBlock，不含任何路径引用属性；传统 Slots 工程恒为空） */
    val studioPages: List<UIStudioPage> = emptyList(),
    /** UI Studio 视图界面逻辑文件夹集合（仅用于 UI 面板功能分组与导出合并，磁盘页面仍位于同一目录） */
    val studioViewFolders: List<UIViewFolder> = emptyList(),
    /** 模板创建时间戳（毫秒） */
    val createdAt: Long = 0L,
    /** 模板最后修改时间戳（毫秒） */
    val updatedAt: Long = 0L,
    /** 绑定的外部游戏工程物理根目录（为 UI Studio 提供游戏运行预览与代码生成对接） */
    val gameProjectPath: String? = null,
    /** UI Studio 专属资源导出配置（定制格式模式、路径等，首次弹窗配置并持久化） */
    val exportConfig: UIExportConfig? = null
) {

    /**
     * 是否为独立 UI Studio 工作台工程。
     * 天然特征：独立 UI Studio 工程由空白创建或图集切图导入构成，无全景设计参考图（referenceImages 为空）。
     */
    val isUiStudioProject: Boolean
        get() = referenceImages.isEmpty()

    /**
     * 模板解析后处理逻辑。
     * 针对特定的复杂组件（如 REEL）进行二次结构化调整。
     */
    fun postProcess(): ProjectState {
        return copy(pages = pages.map { it.postProcess() })
    }

}