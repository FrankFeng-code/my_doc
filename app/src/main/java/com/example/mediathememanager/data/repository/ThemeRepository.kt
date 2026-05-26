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
    companion object {
        fun createRootNode(themeId: Long): Node {
            return Node(id = -1L, themeId = themeId, name = "root", type = NodeType.FOLDER)
        }

        fun Node.isRoot(): Boolean {
            return id == -1L && type == NodeType.FOLDER
        }
    }

    suspend fun getAllThemes2(): List<Theme> = themeDao.getAllThemes2()

    fun getAllThemes(): Flow<List<Theme>> = themeDao.getAllThemes()
    fun getCommonThemes(): Flow<List<Theme>> = themeDao.getCommonThemes()
    suspend fun getThemeById(id: Long): Theme? = themeDao.getThemeById(id)

    suspend fun createTheme(name: String, icon: String = "📁"): Long {
        val theme = Theme(name = name, icon = icon)
        val themeId = themeDao.insertTheme(theme)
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

    suspend fun getNodeById(id: Long): Node? = nodeDao.getNodeById(id)

    suspend fun addChildNode(themeId: Long?, parentId: Long?, name: String, type: NodeType, uri: Uri? = null, content: String? = null): Long? {
        val normalThemeId = if (parentId != null) {
            val node = nodeDao.getNodeById(parentId) ?: return null
            node.themeId
        } else {
            themeId ?: return null
        }

        val node = Node(
            themeId = normalThemeId,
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

    private suspend fun deleteNodeRecursive(nodeId: Long) {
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
    suspend fun moveNode(nodeId: Long, newParentId: Long?, newThemeId: Long) {
        val node = nodeDao.getNodeById(nodeId) ?: return

        // 检查是否是自己或自己的后代节点（防止移动到自己的子节点下）
        if (newParentId != null && isDescendant(newParentId, nodeId)) {
            return // 不能移动到自己的后代下
        }

        val updatedNode = node.copy(
            parentId = newParentId,
            themeId = newThemeId,
            updatedAt = System.currentTimeMillis()
        )
        nodeDao.updateNode(updatedNode)

        if (node.themeId != newThemeId) {
            updateDescendantsThemeId(nodeId, newThemeId)
        }
    }

    /**
     * 递归更新指定节点的所有子孙节点的 themeId
     */
    private suspend fun updateDescendantsThemeId(parentId: Long, newThemeId: Long) {
        val children = nodeDao.getAllChildNodes(parentId)
        for (child in children) {
            val updated = child.copy(
                themeId = newThemeId,
                updatedAt = System.currentTimeMillis()
            )
            nodeDao.updateNode(updated)
            // 递归处理子节点的后代
            updateDescendantsThemeId(child.id, newThemeId)
        }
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
        val rootNode = createRootNode(themeId)
        return buildNodeWithChildren(rootNode, nodes)
    }

    suspend fun buildNodeTree2(themeId: Long): NodeWithChildren {
        val nodes = nodeDao.getNodesByThemeId2(themeId)
        val rootNode = createRootNode(themeId)
        return buildNodeWithChildren(rootNode, nodes)
    }

    private fun buildNodeWithChildren(node: Node, allNodes: List<Node>): NodeWithChildren {
        val parentId = if (node.isRoot()) {
            null
        } else {
            node.id
        }
        val children = allNodes.filter { it.parentId == parentId }
            .map { buildNodeWithChildren(it, allNodes) }
        return NodeWithChildren(node, children)
    }

    suspend fun getChildNodes(parentId: Long): List<Node> = nodeDao.getAllChildNodes(parentId)

    /**
     * 检查主题名是否重复
     * @param name 主题名称
     * @param excludeId 排除的主题 ID（更新场景排除自身）
     * @return true 表示名字已存在
     */
    suspend fun isThemeNameDuplicate(name: String, excludeId: Long? = null): Boolean {
        val existing = themeDao.getThemeByName(name) ?: return false
        return excludeId == null || existing.id != excludeId
    }

    /**
     * 检查文件夹名在同级是否重复
     * @param parentId 父文件夹 ID
     * @param name 文件夹名称
     * @return true 表示名字已存在
     */
    suspend fun isFolderNameDuplicate(parentId: Long, name: String): Boolean {
        return nodeDao.getFolderByName(parentId, name) != null
    }
}
