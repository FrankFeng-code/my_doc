package com.example.mediathememanager.provider

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.UriMatcher
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException

/**
 * 主题文件 Provider
 * 
 * 将主题下的文件以虚拟文件系统的方式暴露出去
 * 虚拟路径格式: content://com.example.mediathememanager.fileprovider/themes/{themeId}/{folder}/{filename}
 * 
 * 由于主题下的文件是通过 URI 引用的外部文件，这里提供以下功能：
 * 1. 文件查询（返回文件名、大小等元数据）
 * 2. 文件打开（返回 ParcelFileDescriptor）
 * 3. 文件列举（列出指定路径下的文件）
 */
class ThemeFileProvider : ContentProvider() {

    companion object {
        const val AUTHORITY = "com.example.mediathememanager.fileprovider"
        
        // URI 匹配码
        private const val THEMES_ROOT = 1
        private const val THEME_ROOT = 2
        private const val FILE = 3
        
        // 虚拟文件根路径
        const val VIRTUAL_PATH_THEMES = "themes"
        
        private val uriMatcher = UriMatcher(UriMatcher.NO_MATCH).apply {
            addURI(AUTHORITY, VIRTUAL_PATH_THEMES, THEMES_ROOT)
            addURI(AUTHORITY, "$VIRTUAL_PATH_THEMES/*", THEME_ROOT)
            addURI(AUTHORITY, "$VIRTUAL_PATH_THEMES/*/**", FILE)
        }
        
        /**
         * 生成主题文件的虚拟 URI
         * @param themeId 主题 ID
         * @param relativePath 文件相对于主题根的路径（如 "images/photo.jpg"）
         */
        fun getThemeFileUri(themeId: Long, relativePath: String): Uri {
            return Uri.Builder()
                .scheme("content")
                .authority(AUTHORITY)
                .appendPath(VIRTUAL_PATH_THEMES)
                .appendPath(themeId.toString())
                .appendPath(relativePath)
                .build()
        }
        
        /**
         * 生成主题根目录的 URI
         */
        fun getThemeRootUri(themeId: Long): Uri {
            return Uri.Builder()
                .scheme("content")
                .authority(AUTHORITY)
                .appendPath(VIRTUAL_PATH_THEMES)
                .appendPath(themeId.toString())
                .build()
        }
        
        /**
         * 生成所有主题根目录的 URI
         */
        fun getThemesRootUri(): Uri {
            return Uri.Builder()
                .scheme("content")
                .authority(AUTHORITY)
                .appendPath(VIRTUAL_PATH_THEMES)
                .build()
        }
        
        /**
         * 从虚拟 URI 解析出主题 ID 和相对路径
         * @return Pair(themeId, relativePath) 或 null
         */
        fun parseThemeFileUri(uri: Uri): Pair<Long, String>? {
            if (uri.authority != AUTHORITY) return null
            
            val pathSegments = uri.pathSegments
            if (pathSegments.size < 2 || pathSegments[0] != VIRTUAL_PATH_THEMES) return null
            
            val themeId = pathSegments[1].toLongOrNull() ?: return null
            val relativePath = if (pathSegments.size > 2) {
                pathSegments.subList(2, pathSegments.size).joinToString("/")
            } else {
                ""
            }
            
            return Pair(themeId, relativePath)
        }
    }

    override fun onCreate(): Boolean {
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val context = context ?: return null
        
        return when (uriMatcher.match(uri)) {
            THEMES_ROOT -> {
                // 返回所有主题列表
                queryAllThemes(context, projection)
            }
            THEME_ROOT -> {
                // 返回指定主题下的文件列表
                val themeId = uri.lastPathSegment?.toLongOrNull() ?: return null
                queryThemeFiles(context, themeId, projection)
            }
            FILE -> {
                // 返回文件元数据
                val parsed = parseThemeFileUri(uri) ?: return null
                queryFileMetadata(context, parsed.first, parsed.second, projection)
            }
            else -> null
        }
    }

    private fun queryAllThemes(context: Context, projection: Array<out String>?): Cursor {
        val columns = projection ?: arrayOf("_id", "name", "path")
        val cursor = MatrixCursor(columns)
        
        // 获取所有主题
        val app = context.applicationContext as? com.example.mediathememanager.MediaThemeApp
        if (app != null) {
            val database = app.database
            val themeDao = database.themeDao()
            
            // 使用协程获取主题列表（同步方式）
            // 注意：这里需要使用 blocking 方式，因为 ContentProvider 在主线程外执行
            kotlinx.coroutines.runBlocking {
                themeDao.getAllThemes().collect { themes ->
                    for (theme in themes) {
                        val row = columns.map { col ->
                            when (col) {
                                "_id" -> theme.id
                                "name" -> theme.name
                                "path" -> getThemeRootUri(theme.id).toString()
                                else -> null
                            }
                        }.toTypedArray()
                        cursor.addRow(row)
                    }
                }
            }
        }
        
        cursor.setNotificationUri(context.contentResolver, getThemesRootUri())
        return cursor
    }

    private fun queryThemeFiles(context: Context, themeId: Long, projection: Array<out String>?): Cursor {
        val columns = projection ?: arrayOf("_id", "_display_name", "path", "size")
        val cursor = MatrixCursor(columns)
        
        val app = context.applicationContext as? com.example.mediathememanager.MediaThemeApp
        if (app != null) {
            val database = app.database
            val nodeDao = database.nodeDao()
            
            kotlinx.coroutines.runBlocking {
                val nodes = nodeDao.getNodesByThemeId(themeId)
                nodes.collect { nodeList ->
                    for (node in nodeList) {
                        val row = columns.map { col ->
                            when (col) {
                                "_id" -> node.id
                                "_display_name" -> node.name
                                "path" -> node.uri?.toString() ?: ""
                                "size" -> -1L // 外部 URI 无法直接获取大小
                                else -> null
                            }
                        }.toTypedArray()
                        cursor.addRow(row)
                    }
                }
            }
        }
        
        cursor.setNotificationUri(context.contentResolver, getThemeRootUri(themeId))
        return cursor
    }

    private fun queryFileMetadata(
        context: Context, 
        themeId: Long, 
        relativePath: String, 
        projection: Array<out String>?
    ): Cursor {
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val cursor = MatrixCursor(columns)
        
        val app = context.applicationContext as? com.example.mediathememanager.MediaThemeApp
        if (app != null) {
            val database = app.database
            val nodeDao = database.nodeDao()
            
            kotlinx.coroutines.runBlocking {
                // 通过主题 ID 和相对路径查找节点
                val nodes = nodeDao.getNodesByThemeId(themeId)
                nodes.collect { nodeList ->
                    // 简化匹配：按名称匹配
                    val fileName = relativePath.substringAfterLast("/")
                    val node = nodeList.find { it.name == fileName && it.uri != null }
                    
                    node?.let {
                        val row = columns.map { col ->
                            when (col) {
                                OpenableColumns.DISPLAY_NAME -> it.name
                                OpenableColumns.SIZE -> -1L
                                else -> null
                            }
                        }.toTypedArray()
                        cursor.addRow(row)
                    }
                }
            }
        }
        
        cursor.setNotificationUri(context.contentResolver, getThemeFileUri(themeId, relativePath))
        return cursor
    }

    override fun getType(uri: Uri): String? {
        return when (uriMatcher.match(uri)) {
            THEMES_ROOT -> "vnd.android.cursor.dir/vnd.$AUTHORITY.themes"
            THEME_ROOT -> "vnd.android.cursor.dir/vnd.$AUTHORITY.theme"
            FILE -> {
                val parsed = parseThemeFileUri(uri) ?: return null
                val fileName = parsed.second.substringAfterLast("/", "")
                getMimeType(fileName)
            }
            else -> null
        }
    }

    private fun getMimeType(fileName: String): String {
        return when {
            fileName.endsWith(".jpg", true) || fileName.endsWith(".jpeg", true) -> "image/jpeg"
            fileName.endsWith(".png", true) -> "image/png"
            fileName.endsWith(".gif", true) -> "image/gif"
            fileName.endsWith(".webp", true) -> "image/webp"
            fileName.endsWith(".mp4", true) -> "video/mp4"
            fileName.endsWith(".mkv", true) -> "video/x-matroska"
            fileName.endsWith(".mp3", true) -> "audio/mpeg"
            fileName.endsWith(".wav", true) -> "audio/wav"
            fileName.endsWith(".pdf", true) -> "application/pdf"
            fileName.endsWith(".txt", true) -> "text/plain"
            fileName.endsWith(".doc", true) || fileName.endsWith(".docx", true) -> "application/msword"
            else -> "application/octet-stream"
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        if (mode != "r") {
            throw FileNotFoundException("Write mode not supported for theme files: $uri")
        }
        
        val parsed = parseThemeFileUri(uri) ?: return null
        val (themeId, relativePath) = parsed
        
        val context = context ?: return null
        val app = context.applicationContext as? com.example.mediathememanager.MediaThemeApp
            ?: return null
        
        // 查找对应的节点 URI
        val fileName = relativePath.substringAfterLast("/")
        val nodeUri = findNodeUri(app, themeId, fileName) ?: return null
        
        // 通过原始 URI 打开文件
        return context.contentResolver.openFileDescriptor(nodeUri, mode)
    }

    private fun findNodeUri(app: com.example.mediathememanager.MediaThemeApp, themeId: Long, fileName: String): Uri? {
        val database = app.database
        val nodeDao = database.nodeDao()
        
        return kotlinx.coroutines.runBlocking {
            var result: Uri? = null
            nodeDao.getNodesByThemeId(themeId).collect { nodes ->
                result = nodes.find { it.name == fileName && it.uri != null }?.uri
            }
            result
        }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        // 不支持插入操作
        throw UnsupportedOperationException("Insert not supported")
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int {
        // 不支持更新操作
        throw UnsupportedOperationException("Update not supported")
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        // 不支持删除操作
        throw UnsupportedOperationException("Delete not supported")
    }
}
