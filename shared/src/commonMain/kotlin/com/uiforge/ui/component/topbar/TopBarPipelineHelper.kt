package com.uiforge.ui.component.topbar

/**
 * TopBar 组件管线扩展操作工具对象。
 * 提供按 ID 搜索前插、后插、替换、索引定位插入等核心能力。
 */
object TopBarPipelineHelper {

    /**
     * 在目标 ID 组件前插入新组件。若未找到目标 ID 则返回原列表。
     */
    fun addBefore(items: List<TopBarItem>, targetId: String, newItem: TopBarItem): List<TopBarItem> {
        val index = items.indexOfFirst { it.id == targetId }
        if (index == -1) return items
        return items.toMutableList().apply { add(index, newItem) }
    }

    /**
     * 在目标 ID 组件后插入新组件。若未找到目标 ID 则直接追加在末尾。
     */
    fun addAfter(items: List<TopBarItem>, targetId: String, newItem: TopBarItem): List<TopBarItem> {
        val index = items.indexOfFirst { it.id == targetId }
        if (index == -1) return items + newItem
        return items.toMutableList().apply { add(index + 1, newItem) }
    }

    /**
     * 在指定的数字索引位置插入新组件。支持超出范围自动安全 Clamp。
     */
    fun insertAt(items: List<TopBarItem>, index: Int, newItem: TopBarItem): List<TopBarItem> {
        val safeIndex = index.coerceIn(0, items.size)
        return items.toMutableList().apply { add(safeIndex, newItem) }
    }

    /**
     * 替换指定 ID 的组件。若未找到目标 ID 则返回原列表。
     */
    fun replace(items: List<TopBarItem>, targetId: String, newItem: TopBarItem): List<TopBarItem> {
        val index = items.indexOfFirst { it.id == targetId }
        if (index == -1) return items
        return items.toMutableList().apply { set(index, newItem) }
    }

    /**
     * 根据 ID 检索组件在列表中的索引。未找到返回 -1。
     */
    fun indexOf(items: List<TopBarItem>, targetId: String): Int {
        return items.indexOfFirst { it.id == targetId }
    }
}
