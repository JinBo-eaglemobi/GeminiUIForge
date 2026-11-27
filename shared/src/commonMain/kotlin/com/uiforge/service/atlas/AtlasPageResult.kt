package com.uiforge.service.atlas

/**
 * 单页图集打包输出结果。
 *
 * @property pageIndex 图集页码（从 0 开始）
 * @property imageFileName 图集 PNG 图片文件名（如 `atlas_0.png`）
 * @property metaFileName 图集描述文件名（如 `atlas_0.json` 或 `atlas_0.atlas`）
 * @property width 图集实际输出宽度（像素）
 * @property height 图集实际输出高度（像素）
 * @property pngBytes 编码后的 PNG 字节数组
 * @property metaContent 生成的引擎描述文件文本内容
 * @property frames 本页包含的所有切片帧坐标列表
 */
data class AtlasPageResult(
    val pageIndex: Int,
    val imageFileName: String,
    val metaFileName: String,
    val width: Int,
    val height: Int,
    val pngBytes: ByteArray,
    val metaContent: String,
    val frames: List<AtlasPackedFrame>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AtlasPageResult) return false
        return pageIndex == other.pageIndex &&
            imageFileName == other.imageFileName &&
            metaFileName == other.metaFileName &&
            width == other.width &&
            height == other.height &&
            pngBytes.contentEquals(other.pngBytes) &&
            metaContent == other.metaContent &&
            frames == other.frames
    }

    override fun hashCode(): Int {
        var result = pageIndex
        result = 31 * result + imageFileName.hashCode()
        result = 31 * result + metaFileName.hashCode()
        result = 31 * result + width
        result = 31 * result + height
        result = 31 * result + pngBytes.contentHashCode()
        result = 31 * result + metaContent.hashCode()
        result = 31 * result + frames.hashCode()
        return result
    }
}
