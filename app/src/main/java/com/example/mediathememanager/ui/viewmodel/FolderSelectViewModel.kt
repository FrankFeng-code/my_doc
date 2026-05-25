package com.example.mediathememanager.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediathememanager.MediaThemeApp
import com.example.mediathememanager.data.model.Node
import com.example.mediathememanager.data.model.NodeWithChildren
import com.example.mediathememanager.data.model.Theme
import com.example.mediathememanager.data.repository.ThemeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FolderSelectViewModel(val repository: ThemeRepository) : ViewModel() {
    private val viewModelHelper = ViewModelHelper(repository)

    private val _allThemeTrees = MutableStateFlow<Map<Long, NodeWithChildren?>>(emptyMap())
    val allThemeTrees: StateFlow<Map<Long, NodeWithChildren?>> = _allThemeTrees.asStateFlow()

    val allThemes: StateFlow<List<Theme>> = repository.getAllThemes()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _currentTheme = MutableStateFlow<Theme?>(null)
    val currentTheme: StateFlow<Theme?> = _currentTheme.asStateFlow()

    fun loadAllThemeTrees() {
        viewModelScope.launch {
            allThemes.value.forEach { theme ->
                val tree = repository.buildNodeTree(theme.id)
                _allThemeTrees.value += (theme.id to tree)
            }
        }
    }

    fun createFolder(themeId: Long?, parentId: Long?, name: String, onFailed: (err: String) -> Unit) {
        viewModelScope.launch {
            val id = viewModelHelper.createFolderWithCheck(themeId, parentId, name)
            if (id == 0L) {
                onFailed("文件夹已经存在")
            }
        }
    }

    fun createTheme(name: String, onFailed: (err: String) -> Unit) {
        viewModelScope.launch {
            val id = viewModelHelper.createThemeWithCheck(name)
            if (id == 0L) {
                onFailed("主题已经存在")
            }
        }

    }
}