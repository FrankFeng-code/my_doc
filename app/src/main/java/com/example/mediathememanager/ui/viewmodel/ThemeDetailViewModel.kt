package com.example.mediathememanager.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.NodeWithChildren
import com.example.mediathememanager.data.model.Theme
import com.example.mediathememanager.data.repository.ThemeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ThemeDetailViewModel(
    private val repository: ThemeRepository,
    private val application: Application,
    val themeId: Long
) : ViewModel() {

    private val viewModelHelper = ViewModelHelper(repository)
    private var _theme: Theme? = null
    val theme: Theme?
            get() = _theme

    private val _nodeTree = MutableStateFlow<NodeWithChildren?>(null)
    val nodeTree: StateFlow<NodeWithChildren?> = _nodeTree.asStateFlow()

    private var _currentNode: MutableStateFlow<NodeWithChildren?> = MutableStateFlow(null)
    val currentNode: StateFlow<NodeWithChildren?> = _currentNode.asStateFlow()

    val expandedNodes: MutableStateFlow<Set<Long>> = MutableStateFlow(emptySet())

    val showEditDialog: MutableState<Boolean> = mutableStateOf(false)

    private val _nodeIdForMove = MutableStateFlow<Long?>(null)
    val nodeIdForMove: StateFlow<Long?> = _nodeIdForMove.asStateFlow()

    fun setNodeIdForMove(nodeId: Long) {
        _nodeIdForMove.value = nodeId
    }

    fun clearNodeIdForMove() {
        _nodeIdForMove.value = null
    }

    fun loadTheme(themeId: Long, onFinish: (() -> Unit)?) {
        viewModelScope.launch {
            _theme = repository.getThemeById(themeId)
            val nodeTree = repository.buildNodeTree(themeId)
            _nodeTree.value = nodeTree

            // update current
            _currentNode.value?.let {
                setCurrentNode(it.node.id)
            }

            onFinish?.invoke()
        }
    }

    fun refresh() {
        loadTheme(themeId, null)
    }

    fun toggleExpanded(nodeId: Long) {
        expandedNodes.value = if (expandedNodes.value.contains(nodeId)) {
            expandedNodes.value - nodeId
        } else {
            expandedNodes.value + nodeId
        }
    }

    fun setCurrentNode(node: NodeWithChildren?) {
        Log.d("ThemeDetailScreen", "viewModel: $this")
        _currentNode.value = node
    }

    suspend fun setCurrentNode(nodeId: Long) {
        val node = repository.getNodeById(nodeId) ?: return
        _currentNode.value = NodeWithChildren(node, emptyList())
    }

    fun createThemeEditModel(): ThemeEditViewModel {
        return ThemeEditViewModel(repository)
    }

    fun addFolder(themeId: Long, parentId: Long?, name: String, content: String? = null) {
        viewModelScope.launch {
            val id = repository.addChildNode(
                themeId, parentId, name, NodeType.FOLDER, null, content) ?: return@launch
            setCurrentNode(id)
            loadTheme(themeId, null)
        }
    }

    fun addTextNode(themeId: Long, parentId: Long?, title: String, content: String?) {
        viewModelScope.launch {
            val id = repository.addChildNode(
                themeId, parentId, title, NodeType.TEXT, null, content) ?: return@launch
            setCurrentNode(id)
            loadTheme(themeId, null)
        }
    }

    fun addFileNode(themeId: Long, parentId: Long?, name: String?,
                    type: NodeType, uri: Uri, content: String? = null) {
        viewModelScope.launch {
            // 获得授权
            application.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

            val newName = name ?: getFileNameFromUri(application,  uri)
            val id = repository.addChildNode(
                themeId, parentId, newName, type, uri, content) ?: return@launch
            setCurrentNode(id)
            loadTheme(themeId, null)
        }
    }

    fun deleteNode(nodeId: Long) {
        viewModelScope.launch {
            repository.deleteNode(nodeId)
            refresh()
        }
    }

    /**
     * 移动节点到指定位置
     * @param nodeId 要移动的节点ID
     * @param newParentId 新的父节点ID（如果是根节点则传根节点的ID）
     * @param newThemeId 新的主题ID（如果跨主题移动）
     */
    fun moveNode(nodeId: Long, newParentId: Long?, newThemeId: Long) {
        viewModelScope.launch {
            repository.moveNode(nodeId, newParentId, newThemeId)
            refresh()
        }
    }

    /**
     * 添加文件节点（保留原文件，只引用 URI）
     */
    fun addFileNode(parentId: Long, type: NodeType, uri: Uri) {
        viewModelScope.launch {
            val fileName = getFileNameFromUri(application, uri)
            repository.addChildNode(null, parentId, fileName, type, uri, null)
            // Refresh tree
            refresh()
        }
    }

    /**
     * 从 URI 获取文件名
     */
    private fun getFileNameFromUri(context: Context, uri: Uri): String {
        var name = "未知文件"
        context.contentResolver.query(uri, null, null,
            null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(
                android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                name = cursor.getString(nameIndex)
            }
        }
        return name
    }
}