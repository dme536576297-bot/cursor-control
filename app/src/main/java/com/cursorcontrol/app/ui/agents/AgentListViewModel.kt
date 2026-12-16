package com.cursorcontrol.app.ui.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cursorcontrol.app.data.AgentSummary
import com.cursorcontrol.app.data.CursorApiClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AgentListUiState(
    val agents: List<AgentSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
)

class AgentListViewModel(
    private val apiClient: CursorApiClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AgentListUiState(isLoading = true))
    val uiState: StateFlow<AgentListUiState> = _uiState.asStateFlow()

    init {
        refresh(initial = true)
    }

    fun refresh(initial: Boolean = false) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = initial,
                    isRefreshing = !initial,
                    error = null,
                )
            }
            try {
                val response = apiClient.listAgents()
                _uiState.update {
                    it.copy(
                        agents = response.items,
                        isLoading = false,
                        isRefreshing = false,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = e.message ?: "Failed to load agents",
                    )
                }
            }
        }
    }

    companion object {
        fun factory(apiClient: CursorApiClient) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AgentListViewModel(apiClient) as T
            }
        }
    }
}
