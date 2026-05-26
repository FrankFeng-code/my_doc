package com.frank_feng.mydoc.ui.navigation

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.frank_feng.mydoc.data.model.Node
import com.frank_feng.mydoc.data.model.NodeType
import com.frank_feng.mydoc.ui.screen.HomeScreen
import com.frank_feng.mydoc.ui.screen.NewNameDialog
import com.frank_feng.mydoc.ui.screen.ThemeDetailScreen
import com.frank_feng.mydoc.ui.screen.ThemeFilePickerScreen
import com.frank_feng.mydoc.ui.screen.ThemeListScreen
import com.frank_feng.mydoc.ui.viewmodel.DetailPageViewModelFactory
import com.frank_feng.mydoc.ui.viewmodel.DetailPageViewModelFactory.Companion.REPO_KEY
import com.frank_feng.mydoc.ui.viewmodel.FolderSelectViewModel
import com.frank_feng.mydoc.ui.viewmodel.PickerMode
import com.frank_feng.mydoc.ui.viewmodel.ThemeViewModel

/**
 * 待处理的分享数据（在 picker 选择目标后，导航到目标主题页添加文件节点）
 */
data class PendingShare(
    val themeId: Long,
    val folderId: Long?,
    val uri: Uri,
    val type: NodeType
)

val TAG = "AppNav"

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    viewModel: ThemeViewModel = viewModel(),
    receivedIntent: Intent? = null
) {
    val commonThemes by viewModel.commonThemes.collectAsState()
    val allThemes by viewModel.allThemes.collectAsState()

    // Dialog states
    val showThemeDialog = remember { mutableStateOf(false) }

    // 移动节点状态
    var showMoveDialog by remember { mutableStateOf(false) }
    var movingNode by remember { mutableStateOf<Node?>(null) }

    // 外部分享状态
    var showShareThemeSelection by remember { mutableStateOf(false) }
    var shareFileUri by remember { mutableStateOf<Uri?>(null) }
    var shareFileType by remember { mutableStateOf<NodeType?>(null) }

    // Picker 相关状态（从 ViewModel 读取）
    val pickerMode by viewModel.pickerMode.collectAsState()

    // 用于 picker → ThemeDetail 回传移动目标
    var pendingTargetPath by remember { mutableStateOf<Pair<Long, Long?>?>(null) }

    // 用于分享：picker 选择目标后，携带文件信息导航到目标主题页
    var pendingShare by remember { mutableStateOf<PendingShare?>(null) }

    // 处理接收到的分享（用 LaunchedEffect 确保在组合完成后执行，不阻塞首次渲染）
    LaunchedEffect(receivedIntent) {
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
                onAddTheme = { showThemeDialog.value = true }
            )
        }

        composable(Screen.ThemeList.route) {
            ThemeListScreen(
                themes = allThemes,
                onBack = { navController.popBackStack() },
                onThemeClick = { themeId ->
                    navController.navigate(Screen.ThemeDetail.createRoute(themeId))
                },
                onAddTheme = { showThemeDialog.value = true },
                onEditTheme = { showThemeDialog.value = true },
                onDeleteTheme = { /* TODO */ }
            )
        }

        // theme详情页
        composable(
            route = Screen.ThemeDetail.route,
            arguments = listOf(navArgument("themeId") { type = NavType.LongType })
        ) { backStackEntry ->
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
                    viewModel(key = "theme:$themeId", factory = DetailPageViewModelFactory(), extras = extra),
                    target = pendingTargetPath,
                    onTargetConsumed = { pendingTargetPath = null },
                    pendingShare = pendingShare,
                    onShareConsumed = { pendingShare = null },
                    onBack = { navController.popBackStack() },
                    onMove = {
                        navController.navigate(Screen.ThemeFilePicker.route)
                    },
                )
            }
        }

        // 统一的文件选择器页面
        composable(Screen.ThemeFilePicker.route) {
            val extra = MutableCreationExtras().apply {
                set(APPLICATION_KEY, viewModel.getApplication())
                set(REPO_KEY, viewModel.repository)
            }

            ThemeFilePickerScreen(
                viewModel = viewModel<FolderSelectViewModel>(),
                "请选择目标",
                onBack = {
                    navController.navigateUp()
                },
                onConfirm = { themeId, folderId ->
                    when (pickerMode) {
                        PickerMode.MOVE -> {
                            pendingTargetPath = Pair(themeId, folderId)
                            navController.navigateUp()
                        }
                        PickerMode.SHARE -> {
                            val uri = viewModel.shareUriForPicker.value
                            val type = viewModel.shareTypeForPicker.value
                            if (uri != null && type != null) {
                                pendingShare = PendingShare(themeId, folderId, uri, type)
                                // 跳转到目标主题页，并从回退栈中移除 picker
                                navController.navigate(Screen.ThemeDetail.createRoute(themeId)) {
                                    popUpTo(Screen.ThemeFilePicker.route) { inclusive = true }
                                }
                            }
                            viewModel.clearPicker()
                        }
                        null -> {}
                    }
                    Log.i(TAG, "picker onConfirm: mode=$pickerMode, themeId=$themeId, folderId=$folderId")
                },
            )
        }
    }

    // 移动节点 → 导航到 picker 页面
    LaunchedEffect(showMoveDialog, movingNode) {
        val node = movingNode
        if (showMoveDialog && node != null) {
            showMoveDialog = false
            viewModel.preparePickerForMove(node)
            navController.navigate(Screen.ThemeFilePicker.route)
        }
    }

    // 外部分享 → 导航到 picker 页面
    LaunchedEffect(showShareThemeSelection, shareFileUri, shareFileType) {
        val uri = shareFileUri
        val type = shareFileType
        if (showShareThemeSelection && uri != null && type != null) {
            viewModel.preparePickerForShare(uri, type)
            navController.navigate(Screen.ThemeFilePicker.route)
            showShareThemeSelection = false
            shareFileUri = null
            shareFileType = null
        }
    }

    // 新建主题对话框
    NewNameDialog(showThemeDialog, "新建主题", "请输入主题名称") { name, onFailed ->
        viewModel.createTheme(name,
            onSuccess = { showThemeDialog.value = false },
            onFailed = { onFailed(it) }
        )
    }

}
