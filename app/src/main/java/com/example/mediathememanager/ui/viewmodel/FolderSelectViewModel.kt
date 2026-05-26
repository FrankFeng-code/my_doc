package com.example.mediathememanager.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediathememanager.MediaThemeApp
import com.example.mediathememanager.data.model.NodeWithChildren
import com.example.mediathememanager.data.model.Theme
import com.example.mediathememanager.data.repository.ThemeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FolderSelectViewModel(application: Application) : AndroidViewModel(application) {
    val repository = getApplication<MediaThemeApp>().repository
    private val viewModelHelper = ViewModelHelper(repository)

    private val _allThemeTrees = mutableStateOf<Map<Long, NodeWithChildren?>>(emptyMap())
    val allThemeTrees: State<Map<Long, NodeWithChildren?>> = _allThemeTrees

    private var _allThemes = mutableStateOf<List<Theme>>(emptyList())
    val allThemes: State<List<Theme>> = _allThemes

    private var _isLoading = mutableStateOf( false)
    private val isLoading: State<Boolean> = _isLoading

    fun loadAllThemeTrees() {
        _isLoading.value = true
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                _allThemes.value = repository.getAllThemes2()
                _allThemes.value.forEach { theme ->
                    val tree = repository.buildNodeTree2(theme.id)
                    _allThemeTrees.value += (theme.id to tree)
                }
            }
            _isLoading.value = false
        }
    }

    fun createFolder(themeId: Long?, parentId: Long?, name: String, onFailed: (err: String) -> Unit) {
        viewModelScope.launch {
            val id = viewModelHelper.createFolderWithCheck(themeId, parentId, name)
            if (id == 0L) {
                onFailed("文件夹已经存在")
            } else {
                loadAllThemeTrees()
            }
        }
    }

    fun createTheme(name: String, onFailed: (err: String) -> Unit) {
        viewModelScope.launch {
            val id = viewModelHelper.createThemeWithCheck(name)
            if (id == 0L) {
                onFailed("主题已经存在")
            } else {
                loadAllThemeTrees()
            }
        }

    }
}