package com.uiforge.model.sandbox

/**
 * 外部沙盒临时页签当前激活的渲染模式。
 */
enum class SandboxContentType {
    /** 识别为本程序导出/工程布局结构后的可视化界面还原视图 */
    JSON_LAYOUT,
    /** 完整 JSON DOM 结构树与格式化文本视图 */
    JSON_RAW,
    /** Markdown 文档渲染与右侧标题大纲联动视图 */
    MARKDOWN,
    /** 文件读取或解析受限/失败时的安全降级提示视图 */
    ERROR
}
