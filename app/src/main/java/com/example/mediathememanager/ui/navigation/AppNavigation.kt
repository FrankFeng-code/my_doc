package com.example.mediathememanager.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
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
import com.example.mediathememanager.ui.screen.ThemeFilePickerScreen
import com.example.mediathememanager.ui.screen.ThemeListScreen
import com.example.mediathememanager.ui.viewmodel.DetailPageViewModelFactory
import com.example.mediathememanager.ui.viewmodel.FolderSelectViewModel
import com.example.mediathememanager.ui.viewmodel.ThemeDetailViewModel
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

    // Dialog states
    var showThemeDialog by remember { mutableStateOf(false) }
    var showNodeTypeDialog by remember { mutableStateOf(false) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteFileDialog by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<Theme?>(null) }
    var selectedParentNodeId by remember { mutableStateOf<Long?>(null) }

    var deleteTargetId by remember { mutableStateOf<Long?>(null) }

    // 移动节点状态
    var showMoveDialog by remember { mutableStateOf(false) }
    var movingNode by remember { mutableStateOf<Node?>(null) }

    // 外部分享状态
    var showShareThemeSelection by remember { mutableStateOf(false) }
    var shareFileUri by remember { mutableStateOf<Uri?>(null) }
    var shareFileType by remember { mutableStateOf<NodeType?>(null) }

    // 处理外部分享的 Intent
    val sharedFiles = remember { mutableListOf<Uri>() }

    // Picker 相关状态（从 ViewModel 读取）
    val pickerMode by viewModel.pickerMode.collectAsState()
    val allThemeTrees by viewModel.allThemeTrees.collectAsState()
    val movingNodeForPicker by viewModel.movingNodeForPicker.collectAsState()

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

        // theme详情页
        composable(
            route = Screen.ThemeDetail.route,
            arguments = listOf(navArgument("themeId") { type = NavType.LongType })
        ) { backStackEntry ->
//            val themeId = backStackEntry.savedStateHandle.getStateFlow<Long?>("themeId", null)
//            val folderId = backStackEntry.savedStateHandle.getStateFlow<Long?>("folderId", null)
            val themeId = backStackEntry.arguments?.getLong("themeId")
            if (themeId == null) {
                Text("empty theme")
            } else {
                val extra = MutableCreationExtras().apply {
                    set(DetailPageViewModelFactory.THEME_ID_KEY, themeId)
                    set(DetailPageViewModelFactory.APPLICATION_KEY, viewModel.getApplication())
                    set(DetailPageViewModelFactory.REPO_KEY, viewModel.repository)
                }

                ThemeDetailScreen(
                    viewModel(key = themeId.toString(), factory = DetailPageViewModelFactory(), extras = extra),
                    null, null,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // 统一的文件选择器页面
        composable(Screen.ThemeFilePicker.route) {
            ThemeFilePickerScreen(
                viewModel = FolderSelectViewModel(viewModel.repository),
                allThemes = allThemes,
                allThemeTrees = allThemeTrees,
                pickerMode = pickerMode,
                movingNode = movingNodeForPicker,
                onBack = {
                    navController.popBackStack()
                },
                onConfirm = { themeId, folderId ->
                    val stateHandle = navController.previousBackStackEntry?.savedStateHandle
                    stateHandle?.set("themeId", themeId)
                    stateHandle?.set("folderId", folderId)
                    // ToDo
                    navController.navigateUp()
                },
            )
        }
    }

//    if (showDeleteDialog) {
//        DeleteConfirmDialog(
//            message = "确定要删除吗？",
//            onDismiss = {
//                showDeleteDialog = false
//                deleteTargetId = null
//            },
//            onConfirm = {
//                deleteTargetId?.let { id ->
//                    viewModel.deleteNode(id)
//                }
//                showDeleteDialog = false
//                deleteTargetId = null
//            }
//        )
//    }

    // 移动节点 → 导航到 picker 页面
    if (showMoveDialog && movingNode != null) {
        showMoveDialog = false
        viewModel.preparePickerForMove(movingNode!!)
        navController.navigate(Screen.ThemeFilePicker.route)
    }

    // 外部分享 → 导航到 picker 页面
    if (showShareThemeSelection && shareFileUri != null && shareFileType != null) {
        showShareThemeSelection = false
        viewModel.preparePickerForShare(shareFileUri!!, shareFileType!!)
        navController.navigate(Screen.ThemeFilePicker.route)
        shareFileUri = null
        shareFileType = null
    }



    // 是否删除原文件对话框
//    if (showDeleteFileDialog) {
//        val pendingFileCount = viewModel.pendingFileUris.value.size
//        DeleteOriginalFileDialog(
//            fileCount = pendingFileCount,
//            onDismiss = {
//                showDeleteFileDialog = false
//                viewModel.pendingFileUris.value = emptyList()
//                pendingFileNodeType = null
//            },
//            onDeleteOriginal = {
//                selectedParentNodeId?.let { parentId ->
//                    viewModel.pendingFileUris.value.forEach { uri ->
//                        viewModel.importFileWithDelete(parentId, pendingFileNodeType!!, uri)
//                    }
//                }
//                showDeleteFileDialog = false
//                viewModel.pendingFileUris.value = emptyList()
//                pendingFileNodeType = null
//            },
//            onKeepOriginal = {
//                selectedParentNodeId?.let { parentId ->
//                    viewModel.pendingFileUris.value.forEach { uri ->
//                        viewModel.addFileNode(parentId, pendingFileNodeType!!, uri)
//                    }
//                }
//                showDeleteFileDialog = false
//                viewModel.pendingFileUris.value = emptyList()
//                pendingFileNodeType = null
//            }
//        )
//    }
}
