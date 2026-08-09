package com.rgeovany.budgetapp.ui.theme

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.SettingsStore
import com.rgeovany.budgetapp.data.local.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(settingsStore: SettingsStore) : ViewModel() {
    val themeMode: StateFlow<ThemeMode> = settingsStore.observeThemeMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), settingsStore.themeMode)
}
