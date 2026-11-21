package org.gemini.ui.forge.model.export

import kotlinx.serialization.Serializable

/**
 * UI Studio 纯代码 UIFactory 资源导出格式枚举。
 *
 * 对应三大工业级使用场景：
 * 1. [SEPARATE_JSON] 散装单个界面 JSON 文件 (res/layout/{pageId}.json，开发期按需秒开与热更)；
 * 2. [BUNDLE_JSON] 全工程打包到单一明文 JSON 文件中 (res/layout/bundle.json，生产期明文一次性注册)；
 * 3. [BINARY_BUNDLE] 全工程生成单个二进制压缩合包文件 (res/ui_bundle.bin，生产期 Raw-Deflate 高压与极速加载)。
 */
@Serializable
enum class UIExportFormat {
    /** 模式 1：散装单个界面的独立 JSON 文件 (res/layout/{pageId}.json，开发期推荐) */
    SEPARATE_JSON,

    /** 模式 2：全工程打包到一个单一明文 JSON 文件中 (res/layout/bundle.json，生产期明文注册) */
    BUNDLE_JSON,

    /** 模式 3：全工程生成单个二进制压缩合包文件 (res/ui_bundle.bin，生产期高性能加密/无损压缩) */
    BINARY_BUNDLE;

    /** 是否为合包形态 */
    val isBundle: Boolean get() = this != SEPARATE_JSON
}
