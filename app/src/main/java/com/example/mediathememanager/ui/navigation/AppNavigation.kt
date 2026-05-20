package com.example.mediathememanager.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mediathememanager.R
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.Theme
import com.example.mediathememanager.ui.components.*
import com.example.mediathememanager.ui.screen.HomeScreen
import com.example.mediathememanager.ui.screen.ThemeDetailScreen
import com.example.mediathememanager.ui.screen.ThemeListScreen
import com.example.mediathememanager.ui.viewmodel.ThemeViewModel

enum class MoveTargetType {
    THEME,   // 移动到其他主题
    FOLDER   // 移动到当前主题的文件夹
}

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    viewModel: ThemeViewModel = viewModel(),
    receivedIntent: Intent? = null
) {
    val commonThemes by viewModel.commonThemes.collectAsState()
    val allThemes by viewModel.allThemes.collectAsState()
    val currentTheme by viewModel.currentTheme.collectAsState()
    val currentNode by viewModel.currentNode.collectAsState()
    val nodeTree by viewModel.nodeTree.collectAsState()
    val childNodes by viewModel.childNodes.collectAsState()
    val expandedNodes by viewModel.expandedNodes.collectAsState()

    // Dialog states
    var showThemeDialog by remember { mutableStateOf(false) }
    var showNodeTypeDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteFileDialog by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<Theme?>(null) }
    var selectedParentNodeId by remember { mutableStateOf<Long?>(null) }
    var pendingNodeType by remember { mutableStateOf<NodeType?>(null) }
    var deleteTargetId by remember { mutableStateOf<Long?>(null) }

    // 文件选择器状态
    var showImagePicker by remember { mutableStateOf(false) }
    var showVideoPicker by remember { mutableStateOf(false) }
    var showAudioPicker by remember { mutableStateOf(false) }
    var showDocumentPicker by remember { mutableStateOf(false) }
    var pendingFileNodeType by remember { mutableStateOf<NodeType?>(null) }

    // 移动节点相关状态
    var showMoveDialog by remember { mutableStateOf(false) }
    var showThemeSelectionForMove by remember { mutableStateOf(false) }
    var showFolderSelectionForMove by remember { mutableStateOf(false) }
    var movingNode by remember { mutableStateOf<Node?>(null) }

    // 外部分享相关状态
    var showShareThemeSelection by remember { mutableStateOf(false) }
    var showShareFolderSelection by remember { mutableStateOf(false) }
    var shareFileUri by remember { mutableStateOf<Uri?>(null) }
    var shareFileType by remember { mutableStateOf<NodeType?>(null) }

    // 处理外部分享的 Intent
    val sharedFiles = remember { mutableListOf<Uri>() }
    
    // 图片选择器（多选）
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            showDeleteFileDialog = true
            pendingFileNodeType = NodeType.IMAGE
            viewModel.pendingFileUris.value = uris
        }
        showImagePicker = false
    }

    // 视频选择器（多选）
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            showDeleteFileDialog = true
            pendingFileNodeType = NodeType.VIDEO
            viewModel.pendingFileUris.value = uris
        }
        showVideoPicker = false
    }

    // 音频选择器（多选）
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            showDeleteFileDialog = true
            pendingFileNodeType = NodeType.AUDIO
            viewModel.pendingFileUris.value = uris
        }
        showAudioPicker = false
    }

    // 文档选择器（多选）
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            showDeleteFileDialog = true
            pendingFileNodeType = NodeType.DOCUMENT
            viewModel.pendingFileUris.value = uris
        }
        showDocumentPicker = false
    }

    // 处理接收到的分享
    remember(receivedIntent) {
        receivedIntent?.let { intent ->
            when (intent.action) {
                Intent.ACTION_SEND -> {
                    if (intent.type?.startsWith("image/") == true) {
                        shareFileUri = intent.getParcelableExtra(Intent.EXTRA_STREAM)
                        shareFileType = NodeType.IMAGE
                        showShareThemeSelection = true
                    } else if (intent.type?.startsWith("video/") == true) {
                        shareFileUri = intent.getParcelableExtra(Intent.EXTRA_STREAM)
                        shareFileType = NodeType.VIDEO
                        showShareThemeSelection = true
                    } else if (intent.type?.startsWith("audio/") == true) {
                        shareFileUri = intent.getParcelableExtra(Intent.EXTRA_STREAM)
                        shareFileType = NodeType.AUDIO
                        showShareThemeSelection = true
                    } else {
                        shareFileUri = intent.getParcelableExtra(Intent.EXTRA_STREAM)
                        shareFileType = NodeType.DOCUMENT
                        showShareThemeSelection = true
                    }
                }
                Intent.ACTION_SEND_MULTIPLE -> {
                    // 处理多文件分享
                }
            }
        }
    }

    NavHost(navController = navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) {
            HomeScreen(
                commonThemes = commonThemes,
                onThemeClick = { themeId ->
                    viewModel.loadTheme(themeId)
                    navController.navigate(Screen.ThemeDetail.createRoute(themeId))
                },
                onMoreClick = { navController.navigate(Screen.ThemeList.route) },
                onAddTheme = { showThemeDialog = true }
            )
        }

        composable(Screen.ThemeList.route) {
            ThemeListScreen(
                themes = allThemes,
                onBack = { navController.popBackStack() },
                onThemeClick = { themeId ->
                    viewModel.loadTheme(themeId)
                    navController.navigate(Screen.ThemeDetail.createRoute(themeId))
                },
                onAddTheme = { showThemeDialog = true },
                onEditTheme = { theme ->
                    editingTheme = theme
                    showThemeDialog = true
                },
                onDeleteTheme = { themeId ->
                    deleteTargetId = themeId
                    showDeleteDialog = true
                }
            )
        }

        composable(
            route = Screen.ThemeDetail.route,
            arguments = listOf(navArgument("themeId") { type = NavType.LongType })
        ) { backStackEntry ->
            ThemeDetailScreen(
                theme = currentTheme,
                currentNode = currentNode,
                nodeTree = nodeTree,
                childNodes = childNodes,
                expandedNodes = expandedNodes,
                onBack = { navController.popBackStack() },
                onNodeSelect = { viewModel.selectNode(it) },
                onToggleExpand = { viewModel.toggleExpanded(it) },
                onEditTheme = {
                    currentTheme?.let { theme ->
                        editingTheme = theme
                        showThemeDialog = true
                    }
                },
                onAddNode = { parentId, _ ->
                    selectedParentNodeId = parentId
                    showNodeTypeDialog = true
                },
                onDeleteNode = { nodeId ->
                    deleteTargetId = nodeId
                    showDeleteDialog = true
                },
                onTextEdit = { node, text ->
                    viewModel.updateNode(node.copy(content = text))
                },
                onMoveNode = { node ->
                    movingNode = node
                    showMoveDialog = true
                }
            )
        }
    }

    // Dialogs
    if (showThemeDialog) {
        ThemeEditDialog(
            theme = editingTheme,
            onDismiss = {
                showThemeDialog = false
                editingTheme = null
            },
            onConfirm = { name, icon ->
                if (editingTheme != null) {
                    viewModel.updateTheme(editingTheme!!.copy(name = name, icon = icon))
                } else {
                    viewModel.createTheme(name, icon) { themeId ->
                        viewModel.loadTheme(themeId)
                        navController.navigate(Screen.ThemeDetail.createRoute(themeId))
                    }
                }
                showThemeDialog = false
                editingTheme = null
            }
        )
    }

    if (showNodeTypeDialog) {
        NodeTypeSelectionDialog(
            onDismiss = {
                showNodeTypeDialog = false
                selectedParentNodeId = null
            },
            onTypeSelected = { type ->
                showNodeTypeDialog = false
                selectedParentNodeId?.let { parentId ->
                    when (type) {
                        NodeType.FOLDER, NodeType.TEXT -> {
                            pendingNodeType = type
                            showTextDialog = true
                        }
                        NodeType.IMAGE -> { showImagePicker = true }
                        NodeType.VIDEO -> { showVideoPicker = true }
                        NodeType.AUDIO -> { showAudioPicker = true }
                        NodeType.DOCUMENT -> { showDocumentPicker = true }
                    }
                }
            }
        )
    }

    if (showTextDialog) {
        val nodeType = pendingNodeType ?: NodeType.FOLDER
        val title = if (nodeType == NodeType.FOLDER)
            stringResource(R.string.enter_folder_name)
        else
            stringResource(R.string.enter_text_content)

        TextInputDialog(
            title = title,
            onDismiss = {
                showTextDialog = false
                pendingNodeType = null
            },
            onConfirm = { name ->
                selectedParentNodeId?.let { parentId ->
                    viewModel.addNode(parentId, name, nodeType)
                }
                showTextDialog = false
                selectedParentNodeId = null
                pendingNodeType = null
            }
        )
    }

    if (showDeleteDialog) {
        DeleteConfirmDialog(
            message = "确定要删除吗？",
            onDismiss = {
                showDeleteDialog = false
                deleteTargetId = null
            },
            onConfirm = {
                deleteTargetId?.let { id ->
                    viewModel.deleteNode(id)
                }
                showDeleteDialog = false
                deleteTargetId = null
            }
        )
    }

    // 移动节点对话框
    if (showMoveDialog && movingNode != null) {
        showMoveDialog = false
        showThemeSelectionForMove = true
    }

    // 选择其他主题
    if (showThemeSelectionForMove && movingNode != null) {
        ThemeSelectionDialog(
            themes = allThemes,
            currentThemeId = movingNode!!.themeId,
            onDismiss = {
                showThemeSelectionForMove = false
                movingNode = null
            },
            onThemeSelected = { theme ->
                // 获取目标主题的根节点
                viewModel.allThemes.value.find { it.id == theme.id }?.let {
                    showThemeSelectionForMove = false
                    // TODO: 获取主题根节点并打开文件夹选择
                    showFolderSelectionForMove = true
                }
            },
            onCreateNewTheme = {
                showThemeSelectionForMove = false
                showThemeDialog = true
            }
        )
    }

    // 在当前主题内选择文件夹
    if (showFolderSelectionForMove && movingNode != null && nodeTree != null) {
        FolderSelectionDialog(
            rootNode = nodeTree,
            currentNodeId = movingNode!!.parentId,
            onDismiss = {
                showFolderSelectionForMove = false
                movingNode = null
            },
            onFolderSelected = { folder ->
                viewModel.moveNode(movingNode!!.id, folder.id, null)
                showFolderSelectionForMove = false
                movingNode = null
            },
            onCreateNewFolder = {
                showFolderSelectionForMove = false
                selectedParentNodeId = movingNode!!.parentId
                pendingNodeType = NodeType.FOLDER
                showTextDialog = true
            }
        )
    }

    // 外部分享 - 选择主题
    if (showShareThemeSelection && shareFileUri != null) {
        ThemeSelectionDialog(
            themes = allThemes,
            onDismiss = {
                showShareThemeSelection = false
                shareFileUri = null
                shareFileType = null
            },
            onThemeSelected = { theme ->
                showShareThemeSelection = false
                viewModel.loadTheme(theme.id)
                showShareFolderSelection = true
            },
            onCreateNewTheme = {
                showShareThemeSelection = false
                showThemeDialog = true
            }
        )
    }

    // 外部分享 - 选择文件夹
    if (showShareFolderSelection && shareFileUri != null && shareFileType != null && nodeTree != null) {
        FolderSelectionDialog(
            rootNode = nodeTree,
            onDismiss = {
                showShareFolderSelection = false
                shareFileUri = null
                shareFileType = null
            },
            onFolderSelected = { folder ->
                // 添加文件节点
                shareFileUri?.let { uri ->
                    viewModel.addFileNode(folder.id, shareFileType!!, uri)
                }
                showShareFolderSelection = false
                shareFileUri = null
                shareFileType = null
            },
            onCreateNewFolder = {
                showShareFolderSelection = false
                selectedParentNodeId = nodeTree?.node?.id
                pendingNodeType = NodeType.FOLDER
                showTextDialog = true
            }
        )
    }

    // 文件选择器触发
    if (showImagePicker) { imagePickerLauncher.launch(arrayOf("image/*")) }
    if (showVideoPicker) { videoPickerLauncher.launch(arrayOf("video/*")) }
    if (showAudioPicker) { audioPickerLauncher.launch(arrayOf("audio/*")) }
    if (showDocumentPicker) {
        documentPickerLauncher.launch(arrayOf(
            "application/pdf", "application/msword",
            "application/vnd.openxmlformats-officedocument.*", "text/*"
        ))
    }

    // 是否删除原文件对话框
    if (showDeleteFileDialog) {
        val pendingFileCount = viewModel.pendingFileUris.value.size
        DeleteOriginalFileDialog(
            fileCount = pendingFileCount,
            onDismiss = {
                showDeleteFileDialog = false
                viewModel.pendingFileUris.value = emptyList()
                pendingFileNodeType = null
            },
            onDeleteOriginal = {
                selectedParentNodeId?.let { parentId ->
                    viewModel.pendingFileUris.value.forEach { uri ->
                        viewModel.importFileWithDelete(parentId, pendingFileNodeType!!, uri)
                    }
                }
                showDeleteFileDialog = false
                viewModel.pendingFileUris.value = emptyList()
                pendingFileNodeType = null
            },
            onKeepOriginal = {
                selectedParentNodeId?.let { parentId ->
                    viewModel.pendingFileUris.value.forEach { uri ->
                        viewModel.addFileNode(parentId, pendingFileNodeType!!, uri)
                    }
                }
                showDeleteFileDialog = false
                viewModel.pendingFileUris.value = emptyList()
                pendingFileNodeType = null
            }
        )
    }
}
