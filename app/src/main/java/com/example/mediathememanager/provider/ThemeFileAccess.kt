package com.example.mediathememanager.provider

import android.content.Context
import android.net.Uri
import com.example.mediathememanager.MediaThemeApp
import com.example.mediathememanager.data.model.Node
import kotlinx.coroutines.flow.first

/**
 * 主题文件访问工具类
 * 提供便捷的方法来获取主题下文件的 URI
 */
object ThemeFileAccess {

    private const val AUTHORITY = "com.example.mediathememanager.fileprovider"

    /**
     * 获取主题根目录的虚拟 URI
     * 格式: content://com.example.mediathememanager.fileprovider/themes/{themeId}
     */
    fun getThemeRootUri(themeId: Long): Uri {
        return Uri.Builder()
            .scheme("content")
            .authority(AUTHORITY)
            .appendPath("themes")
            .appendPath(themeId.toString())
            .build()
    }

    /**
     * 获取所有主题根目录的 URI
     * 格式: content://com.example.mediathememanager.fileprovider/themes
     */
    fun getAllThemesUri(): Uri {
        return Uri.Builder()
            .scheme("content")
            .authority(AUTHORITY)
            .appendPath("themes")
            .build()
    }

    /**
     * 根据节点信息生成虚拟文件 URI
     * @param node 文件节点
     * @param context Android 上下文
     */
    fun getNodeUri(node: Node, context: Context): Uri {
        return if (node.uri != null) {
            // 优先使用原始 URI
            node.uri
        } else {
            // 生成虚拟 URI（通过 ThemeFileProvider）
            getThemeRootUri(node.themeId)
        }
    }

    /**
     * 获取主题下所有文件节点的 URI 列表
     * @param context Android 上下文
     * @param themeId 主题 ID
     * @return 包含节点信息和 URI 的列表
     */
    suspend fun getThemeFileUris(context: Context, themeId: Long): List<Pair<Node, Uri>> {
        val app = context.applicationContext as? MediaThemeApp ?: return emptyList()
        val nodeDao = app.database.nodeDao()
        
        val nodes = nodeDao.getNodesByThemeId(themeId).first()
        
        return nodes
            .filter { it.type != com.example.mediathememanager.data.model.NodeType.FOLDER && it.uri != null }
            .map { node -> Pair(node, node.uri!!) }
    }

    /**
     * 列出指定主题下指定路径的文件
     * @param context Android 上下文
     * @param themeId 主题 ID
     * @param folderPath 文件夹路径（相对于主题根）
     * @return 文件 URI 列表
     */
    suspend fun listThemeFolderFiles(
        context: Context,
        themeId: Long,
        folderPath: String = ""
    ): List<Pair<Node, Uri>> {
        val app = context.applicationContext as? MediaThemeApp ?: return emptyList()
        val nodeDao = app.database.nodeDao()
        
        val nodes = nodeDao.getNodesByThemeId(themeId).first()
        
        // 过滤出指定路径下的文件节点
        return nodes
            .filter { node ->
                node.type != com.example.mediathememanager.data.model.NodeType.FOLDER &&
                node.uri != null &&
                (folderPath.isEmpty() || isNodeInFolder(node, folderPath))
            }
            .map { node -> Pair(node, node.uri!!) }
    }

    /**
     * 检查节点是否在指定文件夹路径下
     */
    private fun isNodeInFolder(node: Node, folderPath: String): Boolean {
        // 如果节点没有 parentId（根节点），则不在任何子文件夹中
        if (node.parentId == null) return false
        
        // TODO: 实现完整的路径检查逻辑
        // 这里需要递归查找父节点来确定完整路径
        return true
    }

    /**
     * 生成用于分享的 Intent URI
     * 格式: content://com.example.mediathememanager.fileprovider/themes/{themeId}/{relativePath}
     */
    fun generateShareUri(themeId: Long, relativePath: String): Uri {
        return Uri.Builder()
            .scheme("content")
            .authority(AUTHORITY)
            .appendPath("themes")
            .appendPath(themeId.toString())
            .appendPath(relativePath)
            .build()
    }

    /**
     * 生成用于分享的多个 Intent URI
     */
    fun generateShareUris(themeId: Long, relativePaths: List<String>): List<Uri> {
        return relativePaths.map { generateShareUri(themeId, it) }
    }
}
