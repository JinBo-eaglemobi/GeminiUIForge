package com.uiforge.service.sandbox

import com.uiforge.model.sandbox.UifbDecodeOutcome

actual fun decodeUifbPayload(bytes: ByteArray): UifbDecodeOutcome {
    if (!hasUifbMagicHeader(bytes)) return UifbDecodeOutcome(isUifbMagic = false)
    return UifbDecodeOutcome(
        isUifbMagic = true,
        isSuccess = false,
        errorMessage = "UIFB raw-deflate preview is currently supported on JVM Desktop"
    )
}
