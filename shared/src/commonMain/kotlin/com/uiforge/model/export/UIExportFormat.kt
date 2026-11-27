package com.uiforge.model.export

import kotlinx.serialization.Serializable

/**
 * UI Studio 纯代码 UIFactory 资源导出编码格式枚举。
 *
 * 注：视图合并与分包规则已完全由逻辑文件夹决定（根目录单页独立导出，同根文件夹含子文件夹强制合包导出），
 * 此枚举仅控制导出资源包的编码格式：
 * 1. [PLAIN_JSON] 明文 JSON 格式（.json，开发期可读可查、修改即所得）；
 * 2. [BINARY] 二进制压缩格式（.bin，28 字节 'UIFB' 文件头 + Raw-Deflate 高压封包，体积削减 95%）。
 */
@Serializable
enum class UIExportFormat {
    /** 明文 JSON 格式 (.json) */
    PLAIN_JSON,

    /** 二进制压缩格式 (.bin) */
    BINARY;

    /** 是否为二进制压缩格式 */
    val isBinary: Boolean get() = this == BINARY
}
