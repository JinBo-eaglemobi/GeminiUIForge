package com.uiforge.model.sandbox

/**
 * 沙盒识别出的外部 JSON 布局数据结构格式类型。
 */
enum class SandboxLayoutFormat(val displayLabel: String) {
    /** UI Studio 导出的多页合包格式 (Bundle: { version, package, layouts: { ... } }) */
    UI_STUDIO_BUNDLE("UI Studio Bundle"),
    /** UI Studio 导出的单页配置格式 (IPanelConfig: { type: "panel", elements: [...] }) */
    UI_STUDIO_PANEL("UI Studio Panel"),
    /** 传统 CompilerService 导出的 GameConfig 工程格式 ({ projectName, pages: [...] }) */
    COMPILER_EXPORT("GameConfig Export"),
    /** UI Studio 工程单页原始模型格式 ({ id, width, height, blocks: [...] }) */
    STUDIO_PAGE("UI Studio Page"),
    /** 未识别为本程序布局结构 */
    UNKNOWN("JSON")
}
