package com.uiforge.service.sandbox

import com.uiforge.model.sandbox.UifbDecodeOutcome

/**
 * 沙盒程序导出 UIFB 二进制布局包的跨平台安全解码器。
 *
 * 严格遵循 `GameUiExportService.packBinaryBundle` 的 28 字节大端头 + Raw-Deflate 契约，
 * 并在只读内存中执行魔数校验、解压防炸弹上限保护与 CRC32 校验。
 */
expect fun decodeUifbPayload(bytes: ByteArray): UifbDecodeOutcome

/** 快速检查字节数组前 4 字节是否为 `UIFB` 魔数 */
fun hasUifbMagicHeader(bytes: ByteArray): Boolean {
    return bytes.size >= 4 &&
        bytes[0] == 'U'.code.toByte() &&
        bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() &&
        bytes[3] == 'B'.code.toByte()
}
