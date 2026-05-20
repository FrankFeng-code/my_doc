package com.example.mediathememanager.ui.navigation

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
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.Theme
import com.example.mediathememanager.ui.components.*
import com.example.mediathememanager.ui.screen.HomeScreen
import com.example.mediathememanager.ui.screen.ThemeDetailScreen
import com.example.mediathememanager.ui.screen.ThemeListScreen
import com.example.mediathememanager.ui.viewmodel.ThemeViewModel

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    viewModel: ThemeViewModel = viewModel()
) {
    val commonThemes by viewModel.commonThemes.collectAsState()
    val allThemes by viewModel.allThemes.collectAsState()
    val currentTheme by viewModel.currentTheme.collectAsState()
    val currentNode by viewModel.currentNode.collectAsState()
    val nodeTree by viewModel.nodeTree.collectAsState()
    val childNodes by viewModel.childNodes.collectAsState()
    val expandedNodes by viewModel.expandedNodes.collectAsState()

    // Dialog states - using local state
    var showThemeDialog by remember { mutableStateOf(false) }
    var showNodeTypeDialog by remember { mutableStateOf(false) }
    var showTextDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editingTheme by remember { mutableStateOf<Theme?>(null) }
    var selectedParentNodeId by remember { mutableStateOf<Long?>(null) }
    var pendingNodeType by remember { mutableStateOf<NodeType?>(null) }
    var deleteTargetId by remember { mutableStateOf<Long?>(null) }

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
                pendingNodeType = type
                when (type) {
                    NodeType.FOLDER, NodeType.TEXT -> showTextDialog = true
                    else -> { /* Will open file picker in real implementation */ }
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
                    viewModel.deleteTheme(id)
                }
                showDeleteDialog = false
                deleteTargetId = null
            }
        )
    }
}
