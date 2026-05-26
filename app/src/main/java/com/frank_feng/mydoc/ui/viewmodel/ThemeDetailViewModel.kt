package com.frank_feng.mydoc.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frank_feng.mydoc.data.model.NodeType
import com.frank_feng.mydoc.data.model.NodeWithChildren
import com.frank_feng.mydoc.data.model.Theme
import com.frank_feng.mydoc.data.repository.ThemeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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
            // 尝试获得持久化 URI 权限（通过 SAF 选择的文件可以成功，外部分享的文件会失败）
            val resolvedUri = try {
                application.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                uri
            } catch (e: SecurityException) {
                Log.w("ThemeDetailVM", "无法获取持久化 URI 权限，复制到本地目录: $uri")
                copyUriToAppStorage(uri)
            }

            val finalUri = resolvedUri ?: return@launch
            val newName = name ?: getFileNameFromUri(application, finalUri)
            val id = repository.addChildNode(
                themeId, parentId, newName, type, finalUri, content) ?: return@launch
            setCurrentNode(id)
            loadTheme(themeId, null)
        }
    }

    /**
     * 将外部 URI 指向的文件复制到应用私有目录，返回本地文件 URI
     */
    private suspend fun copyUriToAppStorage(uri: Uri): Uri? = withContext(Dispatchers.IO) {
        try {
            val fileName = getFileNameFromUri(application, uri)
            val destDir = File(application.filesDir, "shared_media")
            if (!destDir.exists()) destDir.mkdirs()

            val destFile = File(destDir, "${System.currentTimeMillis()}_$fileName")

            application.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            Log.i("ThemeDetailVM", "文件已复制到: ${destFile.absolutePath}")
            Uri.fromFile(destFile)
        } catch (e: Exception) {
            Log.e("ThemeDetailVM", "复制文件失败: $uri", e)
            null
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