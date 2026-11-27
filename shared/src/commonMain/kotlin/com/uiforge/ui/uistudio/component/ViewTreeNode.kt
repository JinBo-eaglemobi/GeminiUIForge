package com.uiforge.ui.uistudio.component

import com.uiforge.model.ui.UIStudioPage
import com.uiforge.model.ui.UIViewFolder

/**
 * 视图树扁平化渲染节点契约
 */
sealed interface ViewTreeNode {
    data class FolderNode(val folder: UIViewFolder, val depth: Int, val count: Int) : ViewTreeNode
    data class PageNode(val page: UIStudioPage, val depth: Int) : ViewTreeNode
}
