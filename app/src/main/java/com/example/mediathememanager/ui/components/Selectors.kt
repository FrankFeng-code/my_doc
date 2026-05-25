package com.example.mediathememanager.ui.components

import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.NodeWithChildren

/**
 * 文件夹项目数据类（供 ThemeFilePickerScreen 使用）
 */
internal data class FolderItem(
    val node: Node,
    val depth: Int,
    val isExpanded: Boolean,
    val hasChildren: Boolean
)

/**
 * 根据展开状态构建文件夹列表（供 ThemeFilePickerScreen 使用）
 */
internal fun buildFolderItems(root: NodeWithChildren, expandedFolders: Set<Long>): List<FolderItem> {
    val result = mutableListOf<FolderItem>()
    
    fun addFolders(nodeWithChildren: NodeWithChildren, depth: Int) {
        if (nodeWithChildren.node.type == NodeType.FOLDER && nodeWithChildren.node.parentId != null) {
            val node = nodeWithChildren.node
            val isExpanded = node.id in expandedFolders
            val hasChildren = nodeWithChildren.children.any { it.node.type == NodeType.FOLDER }
            result.add(FolderItem(node, depth, isExpanded, hasChildren))
            
            // 如果展开了，则递归添加子文件夹
            if (isExpanded) {
                nodeWithChildren.children.forEach { child ->
                    if (child.node.type == NodeType.FOLDER) {
                        addFolders(child, depth + 1)
                    }
                }
            }
        }
    }
    
    addFolders(root, 0)
    return result
}
