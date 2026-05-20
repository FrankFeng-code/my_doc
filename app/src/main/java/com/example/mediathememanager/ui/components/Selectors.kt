package com.example.mediathememanager.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mediathememanager.R
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.NodeWithChildren
import com.example.mediathememanager.data.model.Theme

/**
 * 主题选择对话框
 */
@Composable
fun ThemeSelectionDialog(
    themes: List<Theme>,
    currentThemeId: Long? = null,
    onDismiss: () -> Unit,
    onThemeSelected: (Theme) -> Unit,
    onCreateNewTheme: () -> Unit = {}
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择主题") },
        text = {
            LazyColumn {
                item {
                    ListItem(
                        modifier = Modifier.clickable { onCreateNewTheme() },
                        headlineContent = { Text("新建主题") },
                        leadingContent = {
                            Text("📁", style = MaterialTheme.typography.headlineSmall)
                        },
                    )
                }
                item {
                    ListItem(
                        modifier = Modifier.clickable {
                            val curTheme = themes.find {
                                it.id == currentThemeId
                            } ?: return@clickable
                            onThemeSelected(curTheme)
                        },
                        headlineContent = { Text("当前主题") },
                        leadingContent = {
                            Text("📁", style = MaterialTheme.typography.headlineSmall)
                        },
                    )
                }
                items(themes) { theme ->
                    val isSelected = theme.id == currentThemeId
                    ListItem(
                        modifier = Modifier.clickable { onThemeSelected(theme) },
                        headlineContent = { Text(theme.name) },
                        leadingContent = {
                            Text(theme.icon, style = MaterialTheme.typography.headlineSmall)
                        },
                        trailingContent = {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null)
                            }
                        }
                    )
                }
            }
        },
        confirmButton = { null },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/**
 * 文件夹选择对话框
 */
@Composable
fun FolderSelectionDialog(
    rootNode: NodeWithChildren?,
    currentNodeId: Long? = null,
    onDismiss: () -> Unit,
    onFolderSelected: (Node) -> Unit,
    onCreateNewFolder: () -> Unit = {}
) {
    var expandedFolders by remember { mutableStateOf<Set<Long>>(emptySet()) }

    // 根据展开状态构建要显示的文件夹列表
    val folderItems = remember(rootNode, expandedFolders) {
        rootNode?.let { buildFolderItems(it, expandedFolders) } ?: emptyList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择文件夹") },
        text = {
            Column {
                Text(
                    "选择文件要移动到的目标文件夹",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    // 根目录选项
                    item {
                        val isSelected = rootNode?.node?.id == currentNodeId
                        ListItem(
                            modifier = Modifier.clickable { 
                                rootNode?.let { onFolderSelected(it.node) }
                            },
                            headlineContent = { Text("根目录") },
                            leadingContent = {
                                Icon(Icons.Default.Home, contentDescription = null)
                            },
                            trailingContent = {
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null)
                                }
                            }
                        )
                    }

                    // 显示所有文件夹（根据展开状态）
                    items(folderItems) { item ->
                        ListItem(
                            modifier = Modifier
                                .padding(start = (item.depth * 16).dp)
                                .clickable { onFolderSelected(item.node) },
                            headlineContent = { Text(item.node.name.ifEmpty { "文件夹" }) },
                            leadingContent = {
                                Row {
                                    if (item.hasChildren) {
                                        IconButton(
                                            onClick = {
                                                expandedFolders = if (item.isExpanded) {
                                                    expandedFolders - item.node.id
                                                } else {
                                                    expandedFolders + item.node.id
                                                }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(
                                                if (item.isExpanded) Icons.Default.ExpandMore 
                                                else Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Icon(
                                        if (item.isExpanded && item.hasChildren) Icons.Default.FolderOpen 
                                        else Icons.Default.Folder,
                                        contentDescription = null
                                    )
                                }
                            },
                            trailingContent = {
                                if (item.node.id == currentNodeId) {
                                    Icon(Icons.Default.Check, contentDescription = null)
                                }
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCreateNewFolder) {
                Icon(Icons.Default.CreateNewFolder, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("新建文件夹")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

/**
 * 文件夹项目数据类
 */
private data class FolderItem(
    val node: Node,
    val depth: Int,
    val isExpanded: Boolean,
    val hasChildren: Boolean
)

/**
 * 根据展开状态构建文件夹列表
 */
private fun buildFolderItems(root: NodeWithChildren, expandedFolders: Set<Long>): List<FolderItem> {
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
