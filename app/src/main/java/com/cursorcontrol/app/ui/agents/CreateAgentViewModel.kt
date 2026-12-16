package com.cursorcontrol.app.ui.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cursorcontrol.app.data.AgentEnv
import com.cursorcontrol.app.data.AgentRepo
import com.cursorcontrol.app.data.CreateAgentRequest
import com.cursorcontrol.app.data.CursorApiClient
import com.cursorcontrol.app.data.ModelSelection
import com.cursorcontrol.app.data.PromptBody
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EnvTarget {
    CLOUD,
    MACHINE,
}

data class CreateAgentUiState(
    val prompt: String = "",
    val name: String = "",
    val repoUrl: String = "",
    val startingRef: String = "main",
    val envTarget: EnvTarget = EnvTarget.CLOUD,
    val machineName: String = "",
    val modelId: String = "",
    val autoCreatePr: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val createdAgentId: String? = null,
)

class CreateAgentViewModel(
    private val apiClient: CursorApiClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(CreateAgentUiState())
    val uiState: StateFlow<CreateAgentUiState> = _uiState.asStateFlow()

    fun update(transform: (CreateAgentUiState) -> CreateAgentUiState) {
        _uiState.update { transform(it).copy(error = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.prompt.isBlank()) {
            _uiState.update { it.copy(error = "Prompt is required.") }
            return
        }
        if (state.envTarget == EnvTarget.MACHINE && state.machineName.isBlank()) {
            _uiState.update { it.copy(error = "Machine name is required for My Machine.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            try {
                val env = when (state.envTarget) {
                    EnvTarget.CLOUD -> AgentEnv(type = "cloud")
                    EnvTarget.MACHINE -> AgentEnv(type = "machine", name = state.machineName.trim())
                }
                val repos = state.repoUrl.trim().takeIf { it.isNotEmpty() }?.let {
                    listOf(
                        AgentRepo(
                            url = it,
                            startingRef = state.startingRef.trim().ifBlank { null },
                        ),
                    )
                }
                val request = CreateAgentRequest(
                    prompt = PromptBody(state.prompt.trim()),
                    name = state.name.trim().ifBlank { null },
                    model = state.modelId.trim().ifBlank { null }?.let { ModelSelection(id = it) },
                    env = env,
                    repos = repos,
                    autoCreatePR = state.autoCreatePr,
                )
                val response = apiClient.createAgent(request)
                _uiState.update {
                    it.copy(isSubmitting = false, createdAgentId = response.agent.id)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSubmitting = false, error = e.message ?: "Create failed")
                }
            }
        }
    }

    companion object {
        fun factory(apiClient: CursorApiClient) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CreateAgentViewModel(apiClient) as T
            }
        }
    }
}
