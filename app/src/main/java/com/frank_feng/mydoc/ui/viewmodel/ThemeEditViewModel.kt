package com.frank_feng.mydoc.ui.viewmodel

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.frank_feng.mydoc.data.model.Theme
import com.frank_feng.mydoc.data.repository.ThemeRepository
import com.frank_feng.mydoc.ui.components.ThemeEditDialog
import com.frank_feng.mydoc.ui.navigation.Screen
import kotlinx.coroutines.launch

class ThemeEditViewModel(private val repository: ThemeRepository) : ViewModel() {
    fun createTheme(name: String, icon: String = "📁", onSuccess: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val themeId = repository.createTheme(name, icon)
            onSuccess(themeId)
        }
    }

    fun updateTheme(theme: Theme) {
        viewModelScope.launch {
            repository.updateTheme(theme)
        }
    }

    fun deleteTheme(themeId: Long) {
        viewModelScope.launch {
            repository.deleteTheme(themeId)
        }
    }

    fun loadTheme(themeId: Long) {
        viewModelScope.launch {
            val theme = repository.getThemeById(themeId)
        }
    }
}

@Composable
fun ThemeEditDialogWrapper(viewModel: ThemeEditViewModel, theme: Theme?, onClose: () -> Unit) {
    ThemeEditDialog(
        theme = theme,
        onDismiss = onClose,
        onConfirm = { name, icon ->
            if (theme != null) {
                viewModel.updateTheme(theme.copy(name = name, icon = icon))
            } else {
                viewModel.createTheme(name, icon)
            }
            onClose()
        }
    )
}
