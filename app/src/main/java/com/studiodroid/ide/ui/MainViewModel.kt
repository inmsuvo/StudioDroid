package com.studiodroid.ide.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.studiodroid.ide.data.AppContainer
import com.studiodroid.ide.data.local.entity.ProjectEntity
import com.studiodroid.ide.data.preferences.ThemeMode
import com.studiodroid.ide.data.preferences.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val container: AppContainer,
) : ViewModel() {

    val settings: StateFlow<UserSettings> = container.preferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserSettings(),
        )

    val projects: StateFlow<List<ProjectEntity>> = container.database.projectDao()
        .observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setThemeMode(mode)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setDynamicColor(enabled)
        }
    }

    fun setEditorFontSizeSp(sizeSp: Int) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setEditorFontSizeSp(sizeSp)
        }
    }

    fun setWordWrap(enabled: Boolean) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setWordWrap(enabled)
        }
    }

    fun setAutosaveEnabled(enabled: Boolean) {
        viewModelScope.launch(container.dispatchers.io) {
            container.preferences.setAutosaveEnabled(enabled)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                return MainViewModel(container) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
