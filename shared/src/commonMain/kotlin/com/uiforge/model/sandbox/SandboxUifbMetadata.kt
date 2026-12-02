package com.uiforge.model.sandbox

/**
 * 沙盒解析 UIFB 二进制布局包的元信息摘要。
 */
data class SandboxUifbMetadata(
    val headerVersion: Int,
    val flags: Int,
    val rawLength: Int,
    val compressedLength: Int,
    val crc32Hex: String
)
