package com.uiforge.model.ui

import kotlinx.serialization.Serializable

/**
 * UI Studio 视图界面逻辑文件夹模型 (UIViewFolder)
 *
 * 专用于 UI Studio 左侧「视图界面」面板的功能分组与导出合包：
 * - 在工程私有存储层（pages/{id}.json）依然保持平级单目录存储；
 * - 支持任意层级嵌套（parentId）；
 * - 导出至游戏工程时，同一顶级根文件夹（含其全部子文件夹）内的视图强制合并为同一个 JSON 文件。
 *
 * @property id 文件夹唯一标识符
 * @property name 文件夹展示名称（同时作为根文件夹合并导出的文件名）
 * @property parentId 父文件夹 ID（null 表示顶级根文件夹）
 */
@Serializable
data class UIViewFolder(
    val id: String,
    val name: String,
    val parentId: String? = null
)
