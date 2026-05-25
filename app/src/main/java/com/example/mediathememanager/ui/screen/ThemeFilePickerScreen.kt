package com.example.mediathememanager.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.example.mediathememanager.R
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.NodeWithChildren
import com.example.mediathememanager.data.model.Theme
import com.example.mediathememanager.ui.viewmodel.FolderSelectViewModel
import com.example.mediathememanager.ui.viewmodel.PickerMode
import kotlinx.coroutines.launch

@Composable
fun NewNameDialog(showDialog: MutableState<Boolean>, title: String, hintText: String,
                  onCreate: (name: String, onFailed: (err: String?) -> Unit) -> Unit
) {
    var newNameInput by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }

    if (showDialog.value) {
        AlertDialog(
            onDismissRequest = {
                showDialog.value = false
                newNameInput = ""
                nameError = null
            },
            title = { Text(title) },
            text = {
                Column {
                    OutlinedTextField(
                        value = newNameInput,
                        onValueChange = {
                            newNameInput = it
                        },
                        label = { Text(hintText) },
                        isError = nameError != null,
                        supportingText = nameError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val name = newNameInput.trim()
                        if (name.isNotEmpty() && nameError == null) {
                            onCreate(name) { errMsg ->
                                if (errMsg == null) {
                                    newNameInput = ""
                                    showDialog.value = false
                                } else {
                                    nameError = errMsg
                                }
                            }
                        }
                    },
                    enabled = newNameInput.trim().isNotEmpty() && nameError == null
                ) {
                    Text("创建")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDialog.value = false
                    newNameInput = ""
                    nameError = null
                }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Preview
@Composable
fun NewNameDialogPreview() {
    NewNameDialog(mutableStateOf( true),"新建主题", "请输入主题名称") { _, _ ->

    }
}
/**
 * 统一的主题文件选择器页面
 * 主题作为顶级虚拟文件夹，可展开查看内部文件夹树
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeFilePickerScreen(
    viewModel: FolderSelectViewModel,
    allThemes: List<Theme>,
    allThemeTrees: Map<Long, NodeWithChildren?>,
    pickerMode: PickerMode?,
    movingNode: Node?,
    onBack: () -> Unit,
    onConfirm: (themeId: Long, folderId: Long?) -> Unit
) {
    val modeName = when (pickerMode) {
        PickerMode.MOVE -> "移动"
        PickerMode.SHARE -> "保存文件到"
        null -> "选择位置"
    }

    var selectedThemeId by remember { mutableStateOf<Long?>(null) }
    var selectedFolderId by remember { mutableStateOf<Long?>(null) }
    var expandedThemes by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val expandedFoldersMap = remember { mutableStateMapOf<Long, Set<Long>>() }

    val showNewThemeDialog = remember { mutableStateOf(false)  }
    val showNewFolderDialog = remember { mutableStateOf(false) }

    BackHandler {
        onBack()
    }

    NewNameDialog(showNewThemeDialog, "新建主题", "请输入主题名称") { name, onFailed ->
        viewModel.createTheme(name, onFailed)
        showNewThemeDialog.value = false
    }

    NewNameDialog(showNewFolderDialog, "新建文件夹", "请输入文件夹名称") { name, onFailed ->
        viewModel.createFolder(selectedThemeId, selectedFolderId, name, onFailed)
        showNewFolderDialog.value = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(modeName)
                        movingNode?.let { node ->
                            Text(
                                text = node.name.ifEmpty { "文件" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(
                        enabled = selectedThemeId != null,
                        onClick = {
                            showNewFolderDialog.value = true
                        }
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = "新建文件夹")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            if (selectedThemeId != null) {
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val theme = allThemes.find { it.id == selectedThemeId }
                            Text("目标: ${theme?.name ?: ""}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Button(onClick = {
                            onConfirm(selectedThemeId!!, selectedFolderId)
                        }) {
                            Text("确认")
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            // 新建主题入口
            item {
                ListItem(
                    modifier = Modifier.clickable {
                        showNewThemeDialog.value = true
                    },
                    headlineContent = {
                        Text("新建主题", color = MaterialTheme.colorScheme.primary)
                    },
                    leadingContent = {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
                Divider()
            }

            // 渲染所有主题
            items(allThemes, key = { it.id }) { theme ->
                val isExpanded = theme.id in expandedThemes
                val tree = allThemeTrees[theme.id]

                Column {
                    // 主题标题行
                    ListItem(
                        modifier = Modifier.clickable {
                            expandedThemes = if (isExpanded) {
                                expandedThemes - theme.id
                            } else {
                                expandedThemes + theme.id
                            }
                            selectedThemeId = theme.id
                            selectedFolderId = null
                        },
                        headlineContent = {
                            Text(
                                text = theme.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        expandedThemes = if (isExpanded) {
                                            expandedThemes - theme.id
                                        } else {
                                            expandedThemes + theme.id
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        if (isExpanded) Icons.Default.ExpandMore
                                        else Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        trailingContent = {
                            if (selectedFolderId == tree?.node?.id || (selectedThemeId == theme.id && selectedFolderId == null)) {
                                Icon(Icons.Default.Check, contentDescription = null)
                            }
                        }
                    )

                    // 展开后的文件夹树
                    if (isExpanded && tree != null) {
                        val currentExpanded = expandedFoldersMap[theme.id] ?: emptySet()
                        // 子文件夹列表
                        folderTreeItems(
                            tree = tree,
                            themeId = theme.id,
                            selectedThemeId = selectedThemeId,
                            selectedFolderId = selectedFolderId,
                            expandedFolders = currentExpanded,
                            onSelectFolder = { folderId ->
                                selectedThemeId = theme.id
                                selectedFolderId = folderId
                            },
                            onToggleExpand = { folderId ->
                                val updated = currentExpanded.toMutableSet()
                                if (folderId in updated) updated -= folderId
                                else updated += folderId
                                expandedFoldersMap[theme.id] = updated
                            },
                            depth = 1
                        )
                    }

                    Divider()
                }
            }
        }
    }
}

/**
 * 递归渲染文件夹树节点
 */
@Composable
private fun folderTreeItems(
    tree: NodeWithChildren,
    themeId: Long,
    selectedThemeId: Long?,
    selectedFolderId: Long?,
    expandedFolders: Set<Long>,
    onSelectFolder: (Long) -> Unit,
    onToggleExpand: (Long) -> Unit,
    depth: Int
) {
    // 获取所有子文件夹
    val childFolders = tree.children.filter { it.node.type == NodeType.FOLDER }

    childFolders.forEach { childFolder ->
        val node = childFolder.node
        val isExpanded = node.id in expandedFolders
        val hasSubFolders = childFolder.children.any { it.node.type == NodeType.FOLDER }
        val isSelected = selectedThemeId == themeId && selectedFolderId == node.id
        val indent = (24 + depth * 16).dp

        Column {
            // 文件夹行
            ListItem(
                modifier = Modifier
                    .clickable {
                        onSelectFolder(node.id)
                    }
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    ),
                headlineContent = {
                    Text(
                        node.name.ifEmpty { "文件夹" },
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingContent = {
                    Row(
                        modifier = Modifier.padding(start = indent),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasSubFolders) {
                            IconButton(
                                onClick = { onToggleExpand(node.id) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    if (isExpanded) Icons.Default.ExpandMore
                                    else Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(24.dp))
                        }
                        Icon(
                            if (isExpanded && hasSubFolders) Icons.Default.FolderOpen
                            else Icons.Default.Folder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                trailingContent = {
                    if (isSelected) {
                        Icon(Icons.Default.Check, contentDescription = null)
                    }
                }
            )

            // 递归展开子文件夹
            if (isExpanded) {
                folderTreeItems(
                    tree = childFolder,
                    themeId = themeId,
                    selectedThemeId = selectedThemeId,
                    selectedFolderId = selectedFolderId,
                    expandedFolders = expandedFolders,
                    onSelectFolder = onSelectFolder,
                    onToggleExpand = onToggleExpand,
                    depth = depth + 1
                )
            }
        }
    }
}
