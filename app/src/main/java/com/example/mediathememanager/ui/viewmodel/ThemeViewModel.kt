package com.example.mediathememanager.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediathememanager.MediaThemeApp
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.model.NodeWithChildren
import com.example.mediathememanager.data.model.Theme
import com.example.mediathememanager.data.repository.ThemeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ThemeViewModel(application: Application) : AndroidViewModel(application) {

    private val database = (application as MediaThemeApp).database
    private val repository = ThemeRepository(database.themeDao(), database.nodeDao())

    val commonThemes: StateFlow<List<Theme>> = repository.getCommonThemes()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allThemes: StateFlow<List<Theme>> = repository.getAllThemes()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _currentTheme = MutableStateFlow<Theme?>(null)
    val currentTheme: StateFlow<Theme?> = _currentTheme.asStateFlow()

    private val _currentNode = MutableStateFlow<Node?>(null)
    val currentNode: StateFlow<Node?> = _currentNode.asStateFlow()

    private val _nodeTree = MutableStateFlow<NodeWithChildren?>(null)
    val nodeTree: StateFlow<NodeWithChildren?> = _nodeTree.asStateFlow()

    private val _childNodes = MutableStateFlow<List<Node>>(emptyList())
    val childNodes: StateFlow<List<Node>> = _childNodes.asStateFlow()

    private val _expandedNodes = MutableStateFlow<Set<Long>>(emptySet())
    val expandedNodes: StateFlow<Set<Long>> = _expandedNodes.asStateFlow()

    // 待处理的文件 Uri（支持多选）
    val pendingFileUris = MutableStateFlow<List<Uri>>(emptyList())

    fun loadTheme(themeId: Long) {
        viewModelScope.launch {
            val theme = repository.getThemeById(themeId)
            _currentTheme.value = theme

            theme?.let {
                repository.getNodesByThemeId(it.id).collect { nodes ->
                    val rootNode = nodes.find { n -> n.parentId == null }
                    rootNode?.let { root ->
                        _nodeTree.value = repository.buildNodeTree(it.id)
                        _currentNode.value = root
                        loadChildNodes(root.id)
                        _expandedNodes.value = _expandedNodes.value + root.id
                    }
                }
            }
        }
    }

    fun selectNode(node: Node) {
        _currentNode.value = node
        if (node.type == NodeType.FOLDER) {
            loadChildNodes(node.id)
        }
    }

    private fun loadChildNodes(parentId: Long) {
        viewModelScope.launch {
            _childNodes.value = repository.getChildNodes(parentId)
        }
    }

    fun toggleExpanded(nodeId: Long) {
        _expandedNodes.value = if (nodeId in _expandedNodes.value) {
            _expandedNodes.value - nodeId
        } else {
            _expandedNodes.value + nodeId
        }
    }

    fun createTheme(name: String, icon: String = "📁", onSuccess: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val themeId = repository.createTheme(name, icon)
            onSuccess(themeId)
        }
    }

    fun updateTheme(theme: Theme) {
        viewModelScope.launch {
            repository.updateTheme(theme)
            _currentTheme.value = theme
        }
    }

    fun deleteTheme(themeId: Long) {
        viewModelScope.launch {
            repository.deleteTheme(themeId)
        }
    }

    fun addNode(parentId: Long, name: String, type: NodeType, uri: Uri? = null, content: String? = null) {
        viewModelScope.launch {
            repository.addChildNode(parentId, name, type, uri, content)
            // Refresh tree
            _currentTheme.value?.let { loadTheme(it.id) }
        }
    }

    fun updateNode(node: Node) {
        viewModelScope.launch {
            repository.updateNode(node)
            // Refresh
            _currentTheme.value?.let { loadTheme(it.id) }
        }
    }

    fun deleteNode(nodeId: Long) {
        viewModelScope.launch {
            repository.deleteNode(nodeId)
            // If deleted current node, go to parent
            if (_currentNode.value?.id == nodeId) {
                _currentNode.value?.parentId?.let { parentId ->
                    repository.getNodeById(parentId)?.let { selectNode(it) }
                }
            }
            // Refresh
            _currentTheme.value?.let { loadTheme(it.id) }
        }
    }

    /**
     * 移动节点到指定位置
     * @param nodeId 要移动的节点ID
     * @param newParentId 新的父节点ID（如果是根节点则传根节点的ID）
     * @param newThemeId 新的主题ID（如果跨主题移动）
     */
    fun moveNode(nodeId: Long, newParentId: Long?, newThemeId: Long?) {
        viewModelScope.launch {
            repository.moveNode(nodeId, newParentId, newThemeId)
            // Refresh
            _currentTheme.value?.let { loadTheme(it.id) }
        }
    }

    /**
     * 添加文件节点（保留原文件，只引用 URI）
     */
    fun addFileNode(parentId: Long, type: NodeType, uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val fileName = getFileNameFromUri(context, uri)
            repository.addChildNode(parentId, fileName, type, uri, null)
            // Refresh tree
            _currentTheme.value?.let { loadTheme(it.id) }
        }
    }

    /**
     * 导入文件（复制到应用目录，可选择是否删除原文件）
     */
    fun importFileWithDelete(parentId: Long, type: NodeType, uri: Uri) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val fileName = getFileNameFromUri(context, uri)
            repository.addChildNode(parentId, fileName, type, uri, null)
            
            // Refresh tree
            _currentTheme.value?.let { loadTheme(it.id) }
        }
    }

    /**
     * 从 URI 获取文件名
     */
    private fun getFileNameFromUri(context: Context, uri: Uri): String {
        var name = "未知文件"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                name = cursor.getString(nameIndex)
            }
        }
        return name
    }

    /**
     * 将 URI 指向的文件复制到应用私有目录
     */
    private suspend fun copyUriToAppDirectory(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val fileName = getFileNameFromUri(context, uri)
            val destDir = File(context.filesDir, "media")
            if (!destDir.exists()) destDir.mkdirs()

            val destFile = File(destDir, "${System.currentTimeMillis()}_$fileName")

            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }

            destFile.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
