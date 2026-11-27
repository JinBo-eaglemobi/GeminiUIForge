package com.uiforge.ui.uistudio.model

import com.uiforge.model.ui.UIStudioPage
import com.uiforge.utils.AppLogger
import com.uiforge.utils.bindParents
import com.uiforge.utils.looseJson

/**
 * 内置视图模板生成工厂
 *
 * 优先从项目内缓存目录 `templates/builtin_ui/{packageKey}/pages/<pageId>.json`
 * 动态扫描并加载完整、可编辑的独立页面 JSON（结构与程序保存的 pages/{id}.json 100% 一致）。
 */
object BuiltInViewTemplates {

    private const val TAG = "BuiltInViewTemplates"

    /** 核心入口视图优先级排序，确保在标签栏与列表顶部优先呈现 */
    private val PRIORITY_ORDER = listOf(
        "LoadingWindow",
        "HomePrompt",
        "ImageWindow",
        "WindowModalWaiting",
        "GlobalModalWaiting",
        "Notice",
        "MessageTip",
        "PromptWindow"
    )

    /**
     * 根据模板类型，从项目内缓存加载对应的可编辑 [UIStudioPage] 列表。
     */
    fun createPages(
        type: BuiltInViewPackageType,
        folderId: String
    ): List<UIStudioPage> {
        val rawPages = BuiltInTemplateResourceLoader.loadPageJsons(type.packageKey)
        if (rawPages.isEmpty()) {
            AppLogger.w(TAG, "未在项目内置缓存找到模板 [${type.packageKey}] 的页面文件")
            return emptyList()
        }

        val decoded = rawPages.entries.mapNotNull { (pageId, jsonText) ->
            try {
                val page = looseJson.decodeFromString<UIStudioPage>(jsonText)
                val fixedBlocks = page.blocks.bindParents()
                page.copy(
                    id = page.id.ifBlank { pageId },
                    folderId = folderId,
                    blocks = fixedBlocks
                )
            } catch (e: Exception) {
                AppLogger.e(TAG, "解析内置模板页面失败: ${type.packageKey}/$pageId.json", e)
                null
            }
        }

        return decoded.sortedWith(compareBy<UIStudioPage> { page ->
            val idx = PRIORITY_ORDER.indexOf(page.id)
            if (idx >= 0) idx else Int.MAX_VALUE
        }.thenBy { it.id })
    }
}
