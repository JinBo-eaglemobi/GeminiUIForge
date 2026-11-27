package com.uiforge.model.export

import kotlinx.serialization.Serializable

/**
 * 图集描述文件导出格式枚举。
 *
 * 1. [JSON]：TexturePacker / PixiJS / LayaAir 通用 JSON 数组/哈希描述格式（`.json`）；
 * 2. [LIBGDX_ATLAS]：libGDX / Spine 通用文本图集描述格式（`.atlas`）。
 */
@Serializable
enum class AtlasMetadataFormat {
    /** 通用 JSON 图集描述文件 (.json) */
    JSON,

    /** libGDX / Spine 文本图集描述文件 (.atlas) */
    LIBGDX_ATLAS
}
