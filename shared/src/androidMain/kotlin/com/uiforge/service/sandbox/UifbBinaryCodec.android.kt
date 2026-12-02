package com.uiforge.service.sandbox

import com.uiforge.model.sandbox.UifbDecodeOutcome
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import java.util.zip.Inflater

private const val MAX_UIFB_DECOMPRESSED_BYTES_ANDROID = 20 * 1024 * 1024

actual fun decodeUifbPayload(bytes: ByteArray): UifbDecodeOutcome {
    if (!hasUifbMagicHeader(bytes)) return UifbDecodeOutcome(isUifbMagic = false)
    if (bytes.size < 28) {
        return UifbDecodeOutcome(isUifbMagic = true, isSuccess = false, errorMessage = "UIFB header truncated")
    }
    val buffer = ByteBuffer.wrap(bytes, 0, 28).order(ByteOrder.BIG_ENDIAN)
    buffer.position(4)
    val headerVer = buffer.short.toInt() and 0xFFFF
    val flags = buffer.get().toInt() and 0xFF
    val crypto = buffer.get().toInt() and 0xFF
    val rawLen = buffer.int
    val compLen = buffer.int
    val expectedCrc = buffer.int
    if (crypto != 0 || rawLen <= 0 || rawLen > MAX_UIFB_DECOMPRESSED_BYTES_ANDROID ||
        compLen <= 0 || 28L + compLen > bytes.size
    ) {
        return UifbDecodeOutcome(isUifbMagic = true, isSuccess = false, errorMessage = "Invalid UIFB header")
    }
    val crcHex = expectedCrc.toUInt().toString(16).uppercase().padStart(8, '0')
    val rawBytes = try {
        if ((flags and 0x01) != 0) {
            val inflater = Inflater(true)
            val out = ByteArrayOutputStream(rawLen)
            val chunk = ByteArray(8192)
            var total = 0
            try {
                inflater.setInput(bytes, 28, compLen)
                while (!inflater.finished()) {
                    val read = inflater.inflate(chunk)
                    if (read == 0) {
                        if (inflater.needsInput() || inflater.needsDictionary()) break
                        continue
                    }
                    total += read
                    if (total > rawLen) throw IllegalStateException("UIFB size overflow")
                    out.write(chunk, 0, read)
                }
                out.toByteArray()
            } finally {
                inflater.end()
            }
        } else {
            bytes.copyOfRange(28, 28 + compLen)
        }
    } catch (e: Exception) {
        return UifbDecodeOutcome(isUifbMagic = true, isSuccess = false, errorMessage = e.message)
    }
    val actualCrc = CRC32().apply { update(rawBytes) }.value.toInt()
    if (rawBytes.size != rawLen || actualCrc != expectedCrc) {
        return UifbDecodeOutcome(isUifbMagic = true, isSuccess = false, errorMessage = "UIFB integrity check failed")
    }
    return UifbDecodeOutcome(
        isUifbMagic = true,
        isSuccess = true,
        jsonText = rawBytes.decodeToString(),
        headerVersion = headerVer,
        flags = flags,
        rawLength = rawLen,
        compressedLength = compLen,
        crc32Hex = crcHex
    )
}
