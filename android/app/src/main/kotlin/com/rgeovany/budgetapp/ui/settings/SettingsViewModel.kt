package com.rgeovany.budgetapp.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.local.SettingsStore
import com.rgeovany.budgetapp.data.local.ThemeMode
import com.rgeovany.budgetapp.data.repository.PlaidSyncRepository
import com.rgeovany.budgetapp.work.SyncScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

data class SettingsUiState(
    val budgetAlertThresholdPercent: Int,
    val syncIntervalHours: Int,
    val unusualTransactionThresholdCents: Long,
    val biometricLockEnabled: Boolean,
    val isBankLinked: Boolean,
    val themeMode: ThemeMode,
)

/** AndroidViewModel (not plain ViewModel) so SyncScheduler.schedule(context, ...) has an Application context to reschedule with. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val settingsStore: SettingsStore,
    private val plaidSyncRepository: PlaidSyncRepository,
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(currentState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private fun currentState() = SettingsUiState(
        budgetAlertThresholdPercent = settingsStore.budgetAlertThresholdPercent,
        syncIntervalHours = settingsStore.syncIntervalHours,
        unusualTransactionThresholdCents = settingsStore.unusualTransactionThresholdCents,
        biometricLockEnabled = settingsStore.biometricLockEnabled,
        isBankLinked = plaidSyncRepository.isLinked,
        themeMode = settingsStore.themeMode,
    )

    fun setThemeMode(mode: ThemeMode) {
        settingsStore.themeMode = mode
        _uiState.value = currentState()
    }

    fun setBudgetAlertThreshold(percent: Int) {
        settingsStore.budgetAlertThresholdPercent = percent
        _uiState.value = currentState()
    }

    fun setSyncIntervalHours(hours: Int) {
        settingsStore.syncIntervalHours = hours
        SyncScheduler.schedule(getApplication(), hours)
        _uiState.value = currentState()
    }

    /** Returns an error message, or null on success. */
    fun setUnusualTransactionThresholdDollars(text: String): String? {
        val amount = try {
            BigDecimal(text)
        } catch (e: NumberFormatException) {
            return "Enter a valid amount"
        }
        if (amount <= BigDecimal.ZERO) return "Enter a valid amount"

        settingsStore.unusualTransactionThresholdCents =
            amount.setScale(2, RoundingMode.HALF_UP).movePointRight(2).toLong()
        _uiState.value = currentState()
        return null
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        settingsStore.biometricLockEnabled = enabled
        _uiState.value = currentState()
    }

    fun unlinkBankAccount() {
        viewModelScope.launch {
            plaidSyncRepository.unlink()
            _uiState.value = currentState()
        }
    }
}
