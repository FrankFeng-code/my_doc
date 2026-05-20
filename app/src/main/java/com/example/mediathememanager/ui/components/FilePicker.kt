package com.example.mediathememanager.ui.components

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream

/**
 * 文件选择结果数据类
 */
data class FilePickResult(
    val uri: Uri,
    val fileName: String,
    val mimeType: String,
    val filePath: String? = null // 如果文件已复制到应用目录，则记录新路径
)

/**
 * 文件选择器帮助类
 */
class FilePickerHelper(private val context: Context) {

    /**
     * 从 Uri 获取文件名
     */
    fun getFileName(uri: Uri): String {
        var name = "unknown"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                name = cursor.getString(nameIndex)
            }
        }
        return name
    }

    /**
     * 获取文件的 MIME 类型
     */
    fun getMimeType(uri: Uri): String {
        return context.contentResolver.getType(uri) ?: "application/octet-stream"
    }

    /**
     * 将 Uri 指向的文件复制到应用私有目录
     * @param uri 原始文件 Uri
     * @param prefix 文件名前缀（可选）
     * @return 复制后的文件路径，失败返回 null
     */
    fun copyToAppDirectory(uri: Uri, prefix: String = ""): String? {
        return try {
            val fileName = getFileName(uri)
            val destDir = File(context.filesDir, "media")
            if (!destDir.exists()) destDir.mkdirs()

            val destFile = File(destDir, "${prefix}${System.currentTimeMillis()}_$fileName")
            
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            
            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 检查 MIME 类型是否属于特定类别
     */
    fun isImage(mimeType: String): Boolean = mimeType.startsWith("image/")

    fun isVideo(mimeType: String): Boolean = mimeType.startsWith("video/")

    fun isAudio(mimeType: String): Boolean = mimeType.startsWith("audio/")

    fun isDocument(mimeType: String): Boolean = 
        mimeType.startsWith("application/pdf") ||
        mimeType.startsWith("application/msword") ||
        mimeType.startsWith("application/vnd.openxmlformats") ||
        mimeType.startsWith("text/")

    companion object {
        // 图片 MIME 类型
        val IMAGE_MIME_TYPES = arrayOf("image/*")
        
        // 视频 MIME 类型  
        val VIDEO_MIME_TYPES = arrayOf("video/*")
        
        // 音频 MIME 类型
        val AUDIO_MIME_TYPES = arrayOf("audio/*")
        
        // 文档 MIME 类型
        val DOCUMENT_MIME_TYPES = arrayOf(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.*",
            "text/*"
        )
        
        // 所有支持的文件类型
        val ALL_FILE_MIME_TYPES = arrayOf(
            "image/*",
            "video/*", 
            "audio/*",
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.*",
            "text/*"
        )
    }
}
