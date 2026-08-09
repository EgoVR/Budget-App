package com.rgeovany.budgetapp.ui.lock

import androidx.lifecycle.ViewModel
import com.rgeovany.budgetapp.data.local.SettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class AppLockViewModel @Inject constructor(
    private val settingsStore: SettingsStore,
) : ViewModel() {
    val lockEnabled: Boolean get() = settingsStore.biometricLockEnabled
}
