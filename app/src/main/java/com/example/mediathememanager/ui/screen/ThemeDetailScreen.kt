package com.example.mediathememanager.ui.screen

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
    onTextEdit: (Node, String) -> Unit
) {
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
                        onDelete = onDeleteNode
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
                        onTextEdit = { text -> onTextEdit(node, text) }
                    )
                }
            }
        }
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
    onDelete: (Long) -> Unit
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
                onDelete = onDelete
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
    onDelete: (Long) -> Unit
) {
    val node = nodeWithChildren.node
    val isExpanded = node.id in expandedNodes
    val hasChildren = nodeWithChildren.children.isNotEmpty()
    val isSelected = node.id == currentNodeId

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

            // Add child button for folders
            if (node.type == NodeType.FOLDER) {
                IconButton(onClick = { onAddChild(node.id, NodeType.FOLDER) }) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = stringResource(R.string.add_node),
                        modifier = Modifier.size(20.dp)
                    )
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
                    onDelete = onDelete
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
    onTextEdit: (String) -> Unit
) {
    val context = LocalContext.current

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
            node.filePath?.let { path ->
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(path))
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
            node.filePath?.let { path ->
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(path))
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
                    node.filePath?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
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
                    node.filePath?.let { path ->
                        AsyncImage(
                            model = File(path),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } ?: Icon(Icons.Default.Image, null, modifier = Modifier.size(32.dp))
                }

                NodeType.VIDEO -> {
                    node.filePath?.let { path ->
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(path))
                                .decoderFactory { result, options, _ ->
                                    VideoFrameDecoder(result.source, options)
                                }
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
