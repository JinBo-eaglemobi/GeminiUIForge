package com.uiforge.ui.uistudio.model

/**
 * Android 平台内置 UI 模板资源加载器（桌面端优先，移动端待按需适配）
 */
actual object BuiltInTemplateResourceLoader {
    actual fun loadPageJsons(packageKey: String): Map<String, String> = emptyMap()
    actual fun loadAssetBytes(packageKey: String): Map<String, ByteArray> = emptyMap()
}
