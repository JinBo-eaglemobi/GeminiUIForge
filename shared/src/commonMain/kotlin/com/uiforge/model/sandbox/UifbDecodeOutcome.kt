package com.uiforge.model.sandbox

/**
 * 程序导出的 UIFB 二进制布局包解码结果。
 *
 * 对应 `GameUiExportService.packBinaryBundle` 写入的 28 字节大端头 + Raw-Deflate 负载。
 */
data class UifbDecodeOutcome(
    val isUifbMagic: Boolean,
    val isSuccess: Boolean = false,
    val jsonText: String = "",
    val headerVersion: Int = 0,
    val flags: Int = 0,
    val rawLength: Int = 0,
    val compressedLength: Int = 0,
    val crc32Hex: String = "",
    val errorMessage: String? = null
)
