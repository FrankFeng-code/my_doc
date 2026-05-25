package com.example.mediathememanager.ui.viewmodel

import com.example.mediathememanager.data.model.NodeType
import com.example.mediathememanager.data.repository.ThemeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ViewModelHelper(
    private val repository: ThemeRepository
) {
    /**
     * 检查主题名是否重复（用于 picker 中的新建主题）
     */
    suspend fun createThemeWithCheck(
        name: String
    ): Long {
        return withContext(Dispatchers.IO) {
            if (repository.isThemeNameDuplicate(name)) {
                0
            } else {
                repository.createTheme(name)
            }
        }
    }

    /**
     * 检查文件夹名在同级是否重复（用于 picker 中的新建文件夹）
     */
    suspend fun createFolderWithCheck(
        themeId: Long?, parentId: Long?, name: String
    ): Long {
        return withContext(Dispatchers.IO) {
            if (parentId != null && repository.isFolderNameDuplicate(parentId, name)) {
                -1L
            } else {
                repository.addChildNode(themeId, parentId, name, NodeType.FOLDER) ?: -1L
            }
        }
    }
}