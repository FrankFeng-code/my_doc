package com.example.mediathememanager.ui.navigation

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object ThemeList : Screen("theme_list")
    object ThemeDetail : Screen("theme/{themeId}") {
        fun createRoute(themeId: Long) = "theme/$themeId"
    }
}
