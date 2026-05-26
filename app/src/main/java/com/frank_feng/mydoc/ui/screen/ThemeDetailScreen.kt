package com.frank_feng.mydoc.ui.screen

import android.content.Context
import android.content.Intent
import android.graphics.fonts.FontStyle
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.frank_feng.mydoc.R
import com.frank_feng.mydoc.data.model.Node
import com.frank_feng.mydoc.data.model.NodeType
import com.frank_feng.mydoc.data.model.NodeWithChildren
import com.frank_feng.mydoc.ui.components.NodeTypeSelectionDialogWrapper
import com.frank_feng.mydoc.ui.navigation.PendingShare
import com.frank_feng.mydoc.ui.navigation.TAG
import com.frank_feng.mydoc.ui.viewmodel.ThemeDetailViewModel
import com.frank_feng.mydoc.ui.viewmodel.ThemeEditDialogWrapper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeDetailScreen(
    viewModel: ThemeDetailViewModel,
    target: Pair<Long, Long?>?,
    onTargetConsumed: () -> Unit,
    pendingShare: PendingShare? = null,
    onShareConsumed: () -> Unit = {},
    onBack: () -> Unit,
    onMove: () -> Unit
) {
    val context = LocalContext.current
    val themeId = viewModel.themeId

    var showAddNodeDialog by remember { mutableStateOf(false) }
    var pendingParentNodeIdForAdd by remember { mutableStateOf<Long?>(null) }

    var isLoading by remember { mutableStateOf(true) }

    // 节点 ID 已在 ViewModel 中管理（避免 remember 状态在导航时丢失）
    val nodeIdForMove by viewModel.nodeIdForMove.collectAsState()

    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var pendingDeleteNode by remember { mutableStateOf<NodeWithChildren?>(null) }

    // 将 StateFlow 桥接到 Compose snapshot 体系，确保值变化时触发重组
    val nodeTree by viewModel.nodeTree.collectAsState()
    val currentNode by viewModel.currentNode.collectAsState()
    val expandedNodes by viewModel.expandedNodes.collectAsState()

    LaunchedEffect(themeId) {
        isLoading = true
        viewModel.loadTheme(themeId) {
            isLoading = false
        }
    }

    // 处理从 picker 页面返回的移动目标
    LaunchedEffect(target) {
        if (target != null) {
            val (targetThemeId, targetFolderId) = target
            val curNodeId = nodeIdForMove
            if (curNodeId != null) {
                Log.i(TAG, "执行移动: themeId=$targetThemeId, folderId=$targetFolderId, curNodeId=$curNodeId")
                viewModel.moveNode(curNodeId, targetFolderId, targetThemeId)
                viewModel.clearNodeIdForMove()
            }
            // 消费 target，避免重复触发
            onTargetConsumed()
        }
    }

    // 处理外部分享：检查是否有待处理的分享数据，自动添加文件节点
    LaunchedEffect(pendingShare) {
        if (pendingShare != null && pendingShare.themeId == themeId) {
            Log.i(TAG, "处理分享文件: uri=${pendingShare.uri}, type=${pendingShare.type}, folderId=${pendingShare.folderId}")
            viewModel.addFileNode(
                themeId = pendingShare.themeId,
                parentId = pendingShare.folderId,
                name = null,
                type = pendingShare.type,
                uri = pendingShare.uri
            )
            onShareConsumed()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isLoading) {
                            viewModel.theme?.let {
                                Text(it.icon, style = MaterialTheme.typography.headlineMedium)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(it.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        showAddNodeDialog = true
                        pendingParentNodeIdForAdd = null // null 表示 root 节点下添加
                    }) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_node))
                    }
                    IconButton(onClick = {
                        viewModel.showEditDialog.value = true
                    }) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_theme))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Node Tree Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                nodeTree?.let { tree ->
                    NodeTreeView(
                        tree = tree,
                        currentNodeId = currentNode?.node?.id,
                        expandedNodes = expandedNodes,
                        onNodeClick = { node ->
                            viewModel.setCurrentNode(node)
                        },
                        onToggleExpand = {
                            viewModel.toggleExpanded(it)
                        },
                        onAddChild = { parentId ->
                            showAddNodeDialog = true
                            pendingParentNodeIdForAdd = parentId
                        },
                        onDelete = {

                        },
                        onMove = { node ->
                            viewModel.setNodeIdForMove(node.id)
                            onMove()
                        }
                    )
                } ?: Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator()
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.empty_themes))
                            Button(onClick = {
                                showAddNodeDialog = true
                                pendingParentNodeIdForAdd = null
                            }) {
                                Text(stringResource(R.string.add_node))
                            }
                        }
                    }
                }
            }

            Divider()

            // Preview Section
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                currentNode?.let { node ->
                    NodePreview(
                        root = node,
                        onChildClick = { _node ->
                            viewModel.setCurrentNode(_node)
                        },
                        onTextEdit = { text ->
                            // ToDo
                        },
                        onDelete = {
                            pendingDeleteNode = node
                            showDeleteConfirmDialog = true
                        },
                        onMove = {
                            viewModel.setNodeIdForMove(node.node.id)
                            onMove()
                        },
                        onShare = {
                            if (node.node.type == NodeType.TEXT) {
                                shareText(context, node.node)
                            } else if (node.node.type.isFile()) {
                                shareUri(context, node.node)
                            }

                        }
                    )
                }
            }
        }
    }

    if (viewModel.showEditDialog.value) {
        ThemeEditDialogWrapper(viewModel.createThemeEditModel(), viewModel.theme) {
            viewModel.showEditDialog.value = false
        }
    }

    val resetAddDialogState = {
        pendingParentNodeIdForAdd = null
        showAddNodeDialog = false
    }

    if (showAddNodeDialog) {
        NodeTypeSelectionDialogWrapper(
            {
                resetAddDialogState()
            },
            { nodeType, uris ->
                uris.forEach {
                    viewModel.addFileNode(themeId,pendingParentNodeIdForAdd,
                        null, nodeType, it)
                }
                resetAddDialogState()
            }, { name ->
                viewModel.addFolder(themeId, pendingParentNodeIdForAdd, name)
                resetAddDialogState()
            }, { title, content ->
                viewModel.addTextNode(themeId, pendingParentNodeIdForAdd, title, content)
                resetAddDialogState()
            })
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteConfirmDialog = false
                pendingDeleteNode = null
            },
            title = { Text("确认删除") },
            text = {
                Text("确定要删除「${pendingDeleteNode?.node?.name ?: ""}」吗？此操作不可恢复。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteNode?.let {
                            viewModel.deleteNode(it.node.id)
                        }
                        showDeleteConfirmDialog = false
                        pendingDeleteNode = null
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        pendingDeleteNode = null
                    }
                ) {
                    Text("取消")
                }
            }
        )
    }
}

fun shareUri(context: Context, node: Node) {
    val uri = node.uri ?: return
    val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"

    val shareIntent = Intent().apply {
        action = Intent.ACTION_SEND
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    try {
        context.startActivity(Intent.createChooser(shareIntent, "Share"))
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

fun shareText(context: Context, node: Node) {
    val text = buildString {
        append(node.name)
        node.content?.let {
            append("\n\n")
            append(it)
        }
    }

    val shareIntent = Intent().apply {
        action = Intent.ACTION_SEND
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }

    try {
        context.startActivity(Intent.createChooser(shareIntent, "Share"))
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

@Composable
fun NodeTreeView(
    tree: NodeWithChildren,
    currentNodeId: Long?,
    expandedNodes: Set<Long>,
    onNodeClick: (NodeWithChildren) -> Unit,
    onToggleExpand: (Long) -> Unit,
    onAddChild: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onMove: (Node) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp)
    ) {
        items(tree.children.size, key = { index ->
            tree.children[index].node.id
        }) { index ->
            NodeTreeItem(
                nodeWithChildren = tree.children[index],
                depth = 0,
                currentNodeId = currentNodeId,
                expandedNodes = expandedNodes,
                onNodeClick = onNodeClick,
                onToggleExpand = onToggleExpand,
                onAddChild = onAddChild,
                onDelete = onDelete,
                onMove = onMove
            )
        }
    }
}

@Composable
fun NodeTreeItem(
    nodeWithChildren: NodeWithChildren,
    depth: Int,
    currentNodeId: Long?,
    expandedNodes: Set<Long>,
    onNodeClick: (NodeWithChildren) -> Unit,
    onToggleExpand: (Long) -> Unit,
    onAddChild: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onMove: (Node) -> Unit
) {
    val node = nodeWithChildren.node
    val isExpanded = node.id in expandedNodes
    val hasChildren = nodeWithChildren.children.isNotEmpty()
    val isSelected = node.id == currentNodeId

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNodeClick(nodeWithChildren) }
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                )
                .padding(start = (16.dp * depth), end = 8.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Expand/Collapse button
            if (hasChildren) {
                IconButton(
                    onClick = { onToggleExpand(node.id) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        if (isExpanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(32.dp))
            }

            // Node Icon
            Icon(
                imageVector = when (node.type) {
                    NodeType.FOLDER -> Icons.Default.Folder
                    NodeType.IMAGE -> Icons.Default.Image
                    NodeType.VIDEO -> Icons.Default.VideoFile
                    NodeType.AUDIO -> Icons.Default.AudioFile
                    NodeType.DOCUMENT -> Icons.Default.Description
                    NodeType.TEXT -> Icons.Default.TextSnippet
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Node Name
            Text(
                text = node.name.ifEmpty { "root" },
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // More menu button
            // Add child button for root folder
            if (node.type == NodeType.FOLDER) {
                IconButton(onClick = { onAddChild(node.id) }) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_node))
                }
            }
        }

        // Children
        if (isExpanded) {
            nodeWithChildren.children.forEach { child ->
                NodeTreeItem(
                    nodeWithChildren = child,
                    depth = depth + 1,
                    currentNodeId = currentNodeId,
                    expandedNodes = expandedNodes,
                    onNodeClick = onNodeClick,
                    onToggleExpand = onToggleExpand,
                    onAddChild = onAddChild,
                    onDelete = onDelete,
                    onMove = onMove
                )
            }
        }
    }
}

@Composable
fun NodePreview(
    root: NodeWithChildren,
    onChildClick: (NodeWithChildren) -> Unit,
    onTextEdit: (String) -> Unit,
    onDelete: () -> Unit,
    onMove: () -> Unit,
    onShare: () -> Unit,
) {
    val context = LocalContext.current
    val node = root.node

    Column(modifier = Modifier.fillMaxSize()) {
        // 操作栏
        if (node.type != NodeType.FOLDER) {
            Row(
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                // 打开按钮
                IconButton(onClick = {
                    node.uri?.let { uri ->
                        try {
                            val intent = when (node.type) {
                                NodeType.IMAGE -> Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "image/*")
                                }
                                NodeType.VIDEO -> Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "video/*")
                                }
                                NodeType.AUDIO -> Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "audio/*")
                                }
                                NodeType.DOCUMENT -> Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "*/*")
                                }
                                else -> null
                            }
                            intent?.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            intent?.let { Intent.createChooser(it, "打开文件")?.let { chooser ->
                                context.startActivity(chooser)
                            }}
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "打开", modifier = Modifier.size(18.dp))
                }
                // 分享按钮
                IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "分享", modifier = Modifier.size(18.dp))
                }
                // 移动按钮
                IconButton(onClick = onMove, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.DriveFileMove, contentDescription = "移动", modifier = Modifier.size(18.dp))
                }
                // 删除按钮
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            // 文件夹操作按钮
            Row(
                modifier = Modifier
                    .wrapContentWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onMove, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.DriveFileMove, contentDescription = "移动", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }

        Divider()

        // 内容区域
        Box(modifier = Modifier.weight(1f)) {
            when (node.type) {
                NodeType.FOLDER -> {
                    if (root.children.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "文件夹为空",
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(root.children) { child ->
                                NodeGridItem(node = child.node, onClick = { onChildClick(child) })
                            }
                        }
                    }
                }

                NodeType.IMAGE -> {
                    node.uri?.let { uri ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(uri)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } ?: Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("未选择图片", color = MaterialTheme.colorScheme.outline)
                    }
                }

                NodeType.VIDEO -> {
                    node.uri?.let { uri ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(uri)
                                .decoderFactory { result, options, _ ->
                                    VideoFrameDecoder(result.source, options)
                                }
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    } ?: Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("未选择视频", color = MaterialTheme.colorScheme.outline)
                    }
                }

                NodeType.AUDIO, NodeType.DOCUMENT -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                when (node.type) {
                                    NodeType.AUDIO -> Icons.Default.AudioFile
                                    else -> Icons.Default.Description
                                },
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(node.name, style = MaterialTheme.typography.titleMedium)
                            node.uri?.let { Text(it.toString(), style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }

                NodeType.TEXT -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text(text = node.name, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(node.content ?: "")
                    }
                }
            }
        }
    }
}

@Composable
fun NodeGridItem(
    node: Node,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            when (node.type) {
                NodeType.FOLDER -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            node.name.ifEmpty { "文件夹" },
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }

                NodeType.IMAGE -> {
                    node.uri?.let { uri ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(uri)
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } ?: Icon(Icons.Default.Image, null, modifier = Modifier.size(32.dp))
                }

                NodeType.VIDEO -> {
                    node.uri?.let { uri ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(uri)
                                .decoderFactory { result, options, _ ->
                                    VideoFrameDecoder(result.source, options)
                                }
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } ?: Icon(Icons.Default.VideoFile, null, modifier = Modifier.size(32.dp))
                }

                else -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            when (node.type) {
                                NodeType.AUDIO -> Icons.Default.AudioFile
                                NodeType.DOCUMENT -> Icons.Default.Description
                                NodeType.TEXT -> Icons.Default.TextSnippet
                                else -> Icons.Default.InsertDriveFile
                            },
                            contentDescription = null,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            node.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
