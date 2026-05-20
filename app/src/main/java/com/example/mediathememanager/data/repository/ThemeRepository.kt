package com.example.mediathememanager.data.repository

import com.example.mediathememanager.data.NodeDao
import com.example.mediathememanager.data.ThemeDao
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.NodeWithChildren
import com.example.mediathememanager.data.model.Theme
import android.net.Uri
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class ThemeRepository(
    private val themeDao: ThemeDao,
    private val nodeDao: NodeDao
) {
    fun getAllThemes(): Flow<List<Theme>> = themeDao.getAllThemes()
    fun getCommonThemes(): Flow<List<Theme>> = themeDao.getCommonThemes()
    suspend fun getThemeById(id: Long): Theme? = themeDao.getThemeById(id)

    suspend fun createTheme(name: String, icon: String = "📁"): Long {
        val theme = Theme(name = name, icon = icon)
        val themeId = themeDao.insertTheme(theme)
        // 创建默认根节点
        val rootNode = Node(themeId = themeId, name = "", type = NodeType.FOLDER)
        nodeDao.insertNode(rootNode)
        return themeId
    }

    suspend fun updateTheme(theme: Theme) {
        themeDao.updateTheme(theme.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTheme(themeId: Long) {
        nodeDao.deleteNodesByThemeId(themeId)
        themeDao.deleteThemeById(themeId)
    }

    fun getNodesByThemeId(themeId: Long): Flow<List<Node>> = nodeDao.getNodesByThemeId(themeId)

    suspend fun getRootNode(themeId: Long): Node? = nodeDao.getRootNode(themeId)

    suspend fun getNodeById(id: Long): Node? = nodeDao.getNodeById(id)

    suspend fun addChildNode(parentId: Long, name: String, type: NodeType, uri: Uri? = null, content: String? = null): Long {
        val parentNode = nodeDao.getNodeById(parentId)
        val node = Node(
            themeId = parentNode!!.themeId,
            parentId = parentId,
            name = name,
            type = type,
            uri = uri,
            content = content
        )
        return nodeDao.insertNode(node)
    }

    suspend fun updateNode(node: Node) {
        nodeDao.updateNode(node.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteNode(nodeId: Long) {
        // 递归删除子节点
        deleteNodeRecursive(nodeId)
    }

    private     suspend fun deleteNodeRecursive(nodeId: Long) {
        val children = nodeDao.getAllChildNodes(nodeId)
        children.forEach { child ->
            deleteNodeRecursive(child.id)
        }
        nodeDao.deleteNodeById(nodeId)
    }

    /**
     * 移动节点到新的父节点下
     * @param nodeId 要移动的节点ID
     * @param newParentId 新的父节点ID（null表示移动到根节点）
     * @param newThemeId 新的主题ID（如果跨主题移动）
     */
    suspend fun moveNode(nodeId: Long, newParentId: Long?, newThemeId: Long?) {
        val node = nodeDao.getNodeById(nodeId) ?: return
        val targetThemeId = newThemeId ?: node.themeId
        val targetParentId = newParentId

        // 检查是否是自己或自己的后代节点（防止移动到自己的子节点下）
        if (targetParentId != null && isDescendant(targetParentId, nodeId)) {
            return // 不能移动到自己的后代下
        }

        val updatedNode = node.copy(
            parentId = targetParentId,
            themeId = targetThemeId,
            updatedAt = System.currentTimeMillis()
        )
        nodeDao.updateNode(updatedNode)
    }

    /**
     * 检查 targetId 是否是 ancestorId 的后代节点
     */
    private suspend fun isDescendant(targetId: Long, ancestorId: Long): Boolean {
        var current = nodeDao.getNodeById(targetId)
        while (current != null) {
            if (current.id == ancestorId) return true
            current = current.parentId?.let { nodeDao.getNodeById(it) }
        }
        return false
    }

    suspend fun buildNodeTree(themeId: Long): NodeWithChildren? {
        val nodes = nodeDao.getNodesByThemeId(themeId).first()
        val rootNode = nodes.find { it.parentId == null } ?: return null
        return buildNodeWithChildren(rootNode, nodes)
    }

    private fun buildNodeWithChildren(node: Node, allNodes: List<Node>): NodeWithChildren {
        val children = allNodes.filter { it.parentId == node.id }
            .map { buildNodeWithChildren(it, allNodes) }
        return NodeWithChildren(node, children)
    }

    suspend fun getChildNodes(parentId: Long): List<Node> = nodeDao.getAllChildNodes(parentId)
}
