package com.example.mediathememanager.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object ThemeList : Screen("theme_list")
    object ThemeFilePicker : Screen("theme_file_picker")
    object ThemeDetail : Screen("theme/{themeId}") {
        fun createRoute(themeId: Long) = "theme/$themeId"
    }
}
