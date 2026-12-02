package com.uiforge.model.sandbox

import com.uiforge.model.ui.SerialRect

/**
 * 沙盒外部资产解析结果。
 *
 * @property rawUrl JSON 中声明的原始资源引用（如 `btn_spin.png` 或 `assets/bg.png`）
 * @property resolvedPath 若本地散图或图集整图存在，指向安全校验通过后的本地磁盘绝对路径；否则为 null
 * @property isFound 是否成功在同目录及其安全子目录中找到对应图像资源
 * @property atlasRegion 若资源来自图集 (`atlas*.json` + PNG)，记录其在图集大图中的裁切矩形；散图则为 null
 */
data class SandboxAssetResolution(
    val rawUrl: String,
    val resolvedPath: String? = null,
    val isFound: Boolean = false,
    val atlasRegion: SerialRect? = null
)
