package com.rgeovany.budgetapp.ui.link

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rgeovany.budgetapp.data.repository.PlaidSyncRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LinkUiState {
    data object Idle : LinkUiState
    data object FetchingLinkToken : LinkUiState
    data class ReadyToOpen(val linkToken: String) : LinkUiState
    data object ExchangingToken : LinkUiState
    data class Linked(val transactionsSynced: Int) : LinkUiState
    data class Error(val message: String) : LinkUiState
}

@HiltViewModel
class LinkAccountViewModel @Inject constructor(
    private val plaidSyncRepository: PlaidSyncRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<LinkUiState>(LinkUiState.Idle)
    val uiState: StateFlow<LinkUiState> = _uiState.asStateFlow()

    fun startLink() {
        _uiState.value = LinkUiState.FetchingLinkToken
        viewModelScope.launch {
            runCatching { plaidSyncRepository.createLinkToken() }
                .onSuccess { token -> _uiState.value = LinkUiState.ReadyToOpen(token) }
                .onFailure { err -> _uiState.value = LinkUiState.Error(err.message ?: "Couldn't start Plaid Link") }
        }
    }

    fun onPublicToken(publicToken: String) {
        _uiState.value = LinkUiState.ExchangingToken
        viewModelScope.launch {
            plaidSyncRepository.linkAndSync(publicToken)
                .onSuccess { result -> _uiState.value = LinkUiState.Linked(result.touched) }
                .onFailure { err -> _uiState.value = LinkUiState.Error(err.message ?: "Couldn't finish linking") }
        }
    }

    fun onLinkCancelledOrFailed(message: String?) {
        _uiState.value = if (message != null) LinkUiState.Error(message) else LinkUiState.Idle
    }
}
