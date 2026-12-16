package com.cursorcontrol.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cursorcontrol.app.data.ApiKeyStore
import com.cursorcontrol.app.data.CursorApiClient
import com.cursorcontrol.app.data.CursorApiException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val apiKeyInput: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val signedInEmail: String? = null,
    val isAuthenticated: Boolean = false,
)

class AuthViewModel(
    private val apiKeyStore: ApiKeyStore,
    private val apiClient: CursorApiClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        val existing = apiKeyStore.getApiKey()
        if (existing != null) {
            _uiState.update { it.copy(apiKeyInput = existing, isLoading = true) }
            validateAndPersist(existing, persist = false)
        }
    }

    fun onApiKeyChange(value: String) {
        _uiState.update { it.copy(apiKeyInput = value, error = null) }
    }

    fun signIn() {
        val key = _uiState.value.apiKeyInput.trim()
        if (key.isBlank()) {
            _uiState.update { it.copy(error = "Paste your Cursor API key.") }
            return
        }
        validateAndPersist(key, persist = true)
    }

    fun signOut() {
        apiKeyStore.clear()
        _uiState.value = AuthUiState()
    }

    private fun validateAndPersist(key: String, persist: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val me = apiClient.validateKey(key)
                if (persist) apiKeyStore.setApiKey(key)
                val label = me.userEmail
                    ?: listOfNotNull(me.userFirstName, me.userLastName).joinToString(" ").ifBlank { null }
                    ?: me.apiKeyName
                    ?: "Signed in"
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = true,
                        signedInEmail = label,
                        apiKeyInput = key,
                    )
                }
            } catch (e: Exception) {
                if (!persist) apiKeyStore.clear()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        error = (e as? CursorApiException)?.message ?: e.message ?: "Sign-in failed",
                    )
                }
            }
        }
    }

    companion object {
        fun factory(apiKeyStore: ApiKeyStore, apiClient: CursorApiClient) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(apiKeyStore, apiClient) as T
                }
            }
    }
}
