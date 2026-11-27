package com.uiforge.ui.uistudio.model

/**
 * 内置 UI 模板资源加载器（跨平台 expect/actual 抽象）
 *
 * 专职从项目内缓存目录 `templates/builtin_ui/{packageKey}/pages/<pageId>.json` 与 `assets/<fileName>`
 * 动态扫描并读取独立页面 JSON 与图片切片字节流（与程序保存结构 1:1 一致，无需 manifest.json）。
 */
expect object BuiltInTemplateResourceLoader {
    /**
     * 列出并读取指定模板包下 `pages/` 目录的所有页面 JSON 文本（Map<pageId, jsonText>）
     */
    fun loadPageJsons(packageKey: String): Map<String, String>

    /**
     * 列出并读取指定模板包下 `assets/` 目录的所有图片切片字节（Map<fileName, ByteArray>）
     */
    fun loadAssetBytes(packageKey: String): Map<String, ByteArray>
}
