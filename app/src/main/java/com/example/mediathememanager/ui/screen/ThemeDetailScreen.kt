package com.example.mediathememanager.ui.screen

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.example.mediathememanager.R
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.NodeWithChildren
import com.example.mediathememanager.data.model.Theme
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeDetailScreen(
    theme: Theme?,
    currentNode: Node?,
    nodeTree: NodeWithChildren?,
    childNodes: List<Node>,
    expandedNodes: Set<Long>,
    onBack: () -> Unit,
    onNodeSelect: (Node) -> Unit,
    onToggleExpand: (Long) -> Unit,
    onEditTheme: () -> Unit,
    onAddNode: (Long, NodeType) -> Unit,
    onDeleteNode: (Long) -> Unit,
    onTextEdit: (Node, String) -> Unit,
    onMoveNode: (Node) -> Unit
) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(theme?.icon ?: "📁", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(theme?.name ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onEditTheme) {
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
        floatingActionButton = {
            currentNode?.let { node ->
                if (node.type == NodeType.FOLDER) {
                    FloatingActionButton(
                        onClick = { onAddNode(node.id, NodeType.FOLDER) }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_node))
                    }
                }
            }
        }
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
                        currentNodeId = currentNode?.id,
                        expandedNodes = expandedNodes,
                        onNodeClick = onNodeSelect,
                        onToggleExpand = onToggleExpand,
                        onAddChild = onAddNode,
                        onDelete = onDeleteNode,
                        onMove = onMoveNode
                    )
                } ?: Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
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
                        node = node,
                        childNodes = if (node.type == NodeType.FOLDER) childNodes else emptyList(),
                        onChildClick = onNodeSelect,
                        onTextEdit = { text -> onTextEdit(node, text) },
                        onDelete = { onDeleteNode(node.id) },
                        onMove = { onMoveNode(node) },
                        onShare = { shareUri(context, node) }
                    )
                }
            }
        }
    }
}

fun shareUri(context: Context, node: Node) {
    val shareIntent = Intent().apply {
        action = Intent.ACTION_SEND
        type = "image/*"
        putExtra(Intent.EXTRA_STREAM, node.uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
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
    onNodeClick: (Node) -> Unit,
    onToggleExpand: (Long) -> Unit,
    onAddChild: (Long, NodeType) -> Unit,
    onDelete: (Long) -> Unit,
    onMove: (Node) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(8.dp)
    ) {
        item {
            NodeTreeItem(
                nodeWithChildren = tree,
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
    onNodeClick: (Node) -> Unit,
    onToggleExpand: (Long) -> Unit,
    onAddChild: (Long, NodeType) -> Unit,
    onDelete: (Long) -> Unit,
    onMove: (Node) -> Unit
) {
    val node = nodeWithChildren.node
    val isExpanded = node.id in expandedNodes
    val hasChildren = nodeWithChildren.children.isNotEmpty()
    val isSelected = node.id == currentNodeId
    val isRoot = node.parentId == null // 是否为根节点

    var showMenu by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNodeClick(node) }
                .background(
                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                )
                .padding(start = (16.dp * depth), end = 8.dp, top = 8.dp, bottom = 8.dp),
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
                IconButton(onClick = { onAddChild(node.id, NodeType.FOLDER) }) {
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
    node: Node,
    childNodes: List<Node>,
    onChildClick: (Node) -> Unit,
    onTextEdit: (String) -> Unit,
    onDelete: () -> Unit,
    onMove: () -> Unit,
    onShare: () -> Unit,
) {
    val context = LocalContext.current
    val isRoot = node.parentId == null

    Column(modifier = Modifier.fillMaxSize()) {
        // 内容区域
        Box(modifier = Modifier.weight(1f)) {
            when (node.type) {
                NodeType.FOLDER -> {
                    if (childNodes.isEmpty()) {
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
                            items(childNodes) { child ->
                                NodeGridItem(node = child, onClick = { onChildClick(child) })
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
                    var text by remember(node.content) { mutableStateOf(node.content ?: "") }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        label = { Text(stringResource(R.string.enter_text_content)) }
                    )
                }
            }

            // 操作栏
            if (!isRoot && node.type != NodeType.FOLDER) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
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
                    }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "打开")
                    }

                    // 分享按钮
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "分享")
                    }

                    // 移动按钮
                    IconButton(onClick = onMove) {
                        Icon(Icons.Default.DriveFileMove, contentDescription = "移动")
                    }

                    // 删除按钮
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
                    }
                }
            } else if (!isRoot && node.type == NodeType.FOLDER) {
                // 文件夹的移动按钮
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onMove) {
                        Icon(Icons.Default.DriveFileMove, contentDescription = "移动")
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.error)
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
