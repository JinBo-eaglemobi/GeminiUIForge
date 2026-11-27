package com.uiforge.service.atlas

/**
 * 图集打包输入切片模型。
 *
 * @property name 切片唯一名称（通常为切片文件名，如 `btn_spin.png`）
 * @property bytes 原始图片编码字节流（PNG / JPEG / WebP 等）
 */
data class AtlasSpriteInput(
    val name: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AtlasSpriteInput) return false
        return name == other.name && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = name.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}
