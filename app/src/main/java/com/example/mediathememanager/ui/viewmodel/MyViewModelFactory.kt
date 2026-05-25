package com.example.mediathememanager.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.CreationExtras.Key
import com.example.mediathememanager.data.repository.ThemeRepository


class DetailPageViewModelFactory: ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val application = extras[APPLICATION_KEY]
        val repository = extras[REPO_KEY]
        val themeId = extras[THEME_ID_KEY]

        if (application == null || repository == null || themeId == null) {
            throw IllegalArgumentException("invalid class! " + modelClass.name)
        }

        if (modelClass.isAssignableFrom(ThemeDetailViewModel::class.java)) {
            return ThemeDetailViewModel(repository, application, themeId) as T
        }

        throw IllegalArgumentException("invalid class! " + modelClass.name)
    }

    companion object {
        @JvmField public val APPLICATION_KEY: Key<Application> = CreationExtras.Companion.Key()
        @JvmField public val REPO_KEY: Key<ThemeRepository> = CreationExtras.Companion.Key()
        @JvmField public val THEME_ID_KEY: Key<Long> = CreationExtras.Companion.Key()
    }
}