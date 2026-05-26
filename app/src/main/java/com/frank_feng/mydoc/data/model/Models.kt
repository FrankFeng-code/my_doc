package com.frank_feng.mydoc.data.model

import android.net.Uri
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 主题实体
 */
@Entity(tableName = "themes")
data class Theme(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val icon: String = "📁", // emoji图标
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 节点类型枚举
 */
enum class NodeType {
    FOLDER, IMAGE, VIDEO, AUDIO, DOCUMENT, TEXT;

    fun isFile(): Boolean {
        return this == IMAGE || this == VIDEO || this == AUDIO || this == DOCUMENT || this == TEXT
    }
}

/**
 * 节点实体
 */
@Entity(tableName = "nodes")
data class Node(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val themeId: Long,
    val parentId: Long? = null, // null表示根节点
    val name: String = "",
    val type: NodeType = NodeType.FOLDER,
    val uri: Uri? = null,
    val content: String? = null,   // 短文本内容
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 带有子节点的Node扩展
 */
data class NodeWithChildren(
    val node: Node,
    val children: List<NodeWithChildren> = emptyList()
)
