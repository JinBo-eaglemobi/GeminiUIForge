package com.uiforge.service.game

/**
 * 导出目录解析结果，记录相对于 `build/` 的布局目录、切片目录及游戏模块子目录名。
 */
internal data class EffectiveExportDirs(
    val layoutDirRelToBuild: String,
    val assetDirRelToBuild: String,
    val gameDirName: String?
)
