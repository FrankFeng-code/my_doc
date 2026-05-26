package com.frank_feng.mydoc.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.frank_feng.mydoc.MediaThemeApp
import com.frank_feng.mydoc.data.model.Node
import com.frank_feng.mydoc.data.model.NodeType
import com.frank_feng.mydoc.data.model.NodeWithChildren
import com.frank_feng.mydoc.data.model.Theme
import com.frank_feng.mydoc.data.repository.ThemeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * 文件选择器模式
 */
enum class PickerMode { MOVE, SHARE }

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    val repository = (application as MediaThemeApp).repository
    val commonThemes: StateFlow<List<Theme>> = repository.getCommonThemes()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allThemes: StateFlow<List<Theme>> = repository.getAllThemes()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _currentTheme = MutableStateFlow<Theme?>(null)
    val currentTheme: StateFlow<Theme?> = _currentTheme.asStateFlow()

    private val _currentNode = MutableStateFlow<Node?>(null)
    val currentNode: StateFlow<Node?> = _currentNode.asStateFlow()

    private val _expandedNodes = MutableStateFlow<Set<Long>>(emptySet())
    val expandedNodes: StateFlow<Set<Long>> = _expandedNodes.asStateFlow()

    // 待处理的文件 Uri（支持多选）
    val pendingFileUris = MutableStateFlow<List<Uri>>(emptyList())

    // === 文件选择器（Picker）相关状态 ===
    private val _pickerMode = MutableStateFlow<PickerMode?>(null)
    val pickerMode: StateFlow<PickerMode?> = _pickerMode.asStateFlow()

    private val _movingNodeForPicker = MutableStateFlow<Node?>(null)
    val movingNodeForPicker: StateFlow<Node?> = _movingNodeForPicker.asStateFlow()

    private val _shareUriForPicker = MutableStateFlow<Uri?>(null)
    val shareUriForPicker: StateFlow<Uri?> = _shareUriForPicker.asStateFlow()

    private val _shareTypeForPicker = MutableStateFlow<NodeType?>(null)
    val shareTypeForPicker: StateFlow<NodeType?> = _shareTypeForPicker.asStateFlow()

    // 所有主题的节点树（picker 页面用）
    private val _allThemeTrees = MutableStateFlow<Map<Long, NodeWithChildren?>>(emptyMap())
    val allThemeTrees: StateFlow<Map<Long, NodeWithChildren?>> = _allThemeTrees.asStateFlow()

    // picker 完成回调
    private val _pickerResult = MutableStateFlow<Pair<PickerMode, Long>?>(null)
    val pickerResult: StateFlow<Pair<PickerMode, Long>?> = _pickerResult.asStateFlow()

    fun createTheme(name: String, icon: String = "📁",
                    onSuccess: (Long) -> Unit = {},
                    onFailed: (String) -> Unit = {}) {
        viewModelScope.launch {
            if (repository.isThemeNameDuplicate(name)) {
                onFailed("主题已存在")
                return@launch
            }
            val themeId = repository.createTheme(name, icon)
            onSuccess(themeId)
        }
    }

    fun createViewModel(themeId: Long): ThemeDetailViewModel {
        return ThemeDetailViewModel(repository, getApplication(), themeId)
    }

    // === 文件选择器（Picker）相关方法 ===

    /**
     * 准备移动场景的 picker
     */
    fun preparePickerForMove(node: Node) {
        _pickerMode.value = PickerMode.MOVE
        _movingNodeForPicker.value = node
        _shareUriForPicker.value = null
        _shareTypeForPicker.value = null
        loadAllThemeTrees()
    }

    /**
     * 准备分享场景的 picker
     */
    fun preparePickerForShare(uri: Uri, type: NodeType) {
        _pickerMode.value = PickerMode.SHARE
        _movingNodeForPicker.value = null
        _shareUriForPicker.value = uri
        _shareTypeForPicker.value = type
        loadAllThemeTrees()
    }

    /**
     * 清除 picker 状态
     */
    fun clearPicker() {
        _pickerMode.value = null
        _movingNodeForPicker.value = null
        _shareUriForPicker.value = null
        _shareTypeForPicker.value = null
        _allThemeTrees.value = emptyMap()
        _pickerResult.value = null
    }

    /**
     * 加载所有主题的节点树
     */
    fun loadAllThemeTrees() {
        viewModelScope.launch {
            allThemes.value.forEach { theme ->
                val tree = repository.buildNodeTree(theme.id)
                _allThemeTrees.value = _allThemeTrees.value + (theme.id to tree)
            }
        }
    }

    /**
     * 确认 picker 选择
     * @param themeId 选中的主题 ID
     * @param folderId 选中的文件夹节点 ID
     */
//    fun confirmPickerTarget(themeId: Long, folderId: Long?) {
//        when (_pickerMode.value) {
//            PickerMode.MOVE -> {
//                val movingNode = _movingNodeForPicker.value ?: return
//                val isCrossTheme = movingNode.themeId != themeId
//                moveNode(
//                    nodeId = movingNode.id,
//                    newParentId = folderId,
//                    newThemeId = if (isCrossTheme) themeId else null
//                )
//            }
//            PickerMode.SHARE -> {
//                val uri = _shareUriForPicker.value ?: return
//                val type = _shareTypeForPicker.value ?: return
//                // ToDo addFileNode(folderId, type, uri)
//            }
//            null -> return
//        }
//        clearPicker()
//    }



    /**
     * 将 URI 指向的文件复制到应用私有目录
     */
//    private suspend fun copyUriToAppDirectory(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
//        try {
//            val fileName = getFileNameFromUri(context, uri)
//            val destDir = File(context.filesDir, "media")
//            if (!destDir.exists()) destDir.mkdirs()
//
//            val destFile = File(destDir, "${System.currentTimeMillis()}_$fileName")
//
//            context.contentResolver.openInputStream(uri)?.use { input ->
//                FileOutputStream(destFile).use { output ->
//                    input.copyTo(output)
//                }
//            }
//
//            destFile.absolutePath
//        } catch (e: Exception) {
//            e.printStackTrace()
//            null
//        }
//    }
}
