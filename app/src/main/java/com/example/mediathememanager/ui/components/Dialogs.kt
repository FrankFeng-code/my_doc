@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.mediathememanager.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.mediathememanager.R
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.Theme

// Theme Edit Dialog
@Composable
fun ThemeEditDialog(
    theme: Theme?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, icon: String) -> Unit
) {
    var name by remember { mutableStateOf(theme?.name ?: "") }
    var icon by remember { mutableStateOf(theme?.icon ?: "📁") }
    val icons = listOf("📁", "🏠", "💼", "🎮", "🎨", "📚", "🎵", "📷", "🎬", "📝")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_theme)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.theme_name)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("选择图标", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    icons.take(5).forEach { emoji ->
                        FilterChip(
                            selected = icon == emoji,
                            onClick = { icon = emoji },
                            label = { Text(emoji, style = MaterialTheme.typography.titleLarge) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    icons.drop(5).forEach { emoji ->
                        FilterChip(
                            selected = icon == emoji,
                            onClick = { icon = emoji },
                            label = { Text(emoji, style = MaterialTheme.typography.titleLarge) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, icon) },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// Node Type Selection Dialog
@Composable
fun NodeTypeSelectionDialog(
    onDismiss: () -> Unit,
    onTypeSelected: (NodeType) -> Unit
) {
    val types = listOf(
        NodeType.FOLDER to Pair(Icons.Default.Folder, "文件夹"),
        NodeType.IMAGE to Pair(Icons.Default.Image, "图片"),
        NodeType.VIDEO to Pair(Icons.Default.VideoFile, "视频"),
        NodeType.AUDIO to Pair(Icons.Default.AudioFile, "音频"),
        NodeType.DOCUMENT to Pair(Icons.Default.Description, "文档"),
        NodeType.TEXT to Pair(Icons.Default.TextSnippet, "短文本")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.select_node_type)) },
        text = {
            Column {
                types.forEach { (type, pair) ->
                    ListItem(
                        headlineContent = { Text(pair.second) },
                        leadingContent = {
                            Icon(pair.first, contentDescription = null)
                        },
                        modifier = Modifier.clickable { onTypeSelected(type) }
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// Text Input Dialog
@Composable
fun TextInputDialog(
    title: String,
    initialValue: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(title) }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(text) },
                enabled = text.isNotBlank()
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// Delete Confirmation Dialog
@Composable
fun DeleteConfirmDialog(
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_theme)) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

// Delete Original File Dialog
@Composable
fun DeleteOriginalFileDialog(
    fileCount: Int = 1,
    onDismiss: () -> Unit,
    onDeleteOriginal: () -> Unit,
    onKeepOriginal: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_original)) },
        text = { 
            Text(
                if (fileCount > 1) 
                    "已选择 $fileCount 个文件，是否删除原始文件？"
                else 
                    "是否删除原始文件？"
            ) 
        },
        confirmButton = {
            TextButton(onClick = onDeleteOriginal) {
                Text(stringResource(R.string.delete_original), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onKeepOriginal) {
                Text(stringResource(R.string.keep_original))
            }
        }
    )
}

// Node Edit Dialog
@Composable
fun NodeEditDialog(
    node: Node?,
    onDismiss: () -> Unit,
    onConfirm: (name: String) -> Unit,
    onDelete: () -> Unit
) {
    var name by remember { mutableStateOf(node?.name ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_node)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("节点名称") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name) },
                enabled = name.isNotBlank()
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.delete_node), color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    )
}
