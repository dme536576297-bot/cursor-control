package com.cursorcontrol.app.ui.agents

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cursorcontrol.app.data.AgentDetail
import com.cursorcontrol.app.data.AgentRun
import com.cursorcontrol.app.data.ChatLine
import com.cursorcontrol.app.data.ChatLineKind
import com.cursorcontrol.app.data.CursorApiClient
import com.cursorcontrol.app.data.StreamEvent
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class AgentDetailUiState(
    val agent: AgentDetail? = null,
    val runs: List<AgentRun> = emptyList(),
    val lines: List<ChatLine> = emptyList(),
    val draft: String = "",
    val runStatus: String? = null,
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val isStreaming: Boolean = false,
    val isCancelling: Boolean = false,
    val error: String? = null,
)

class AgentDetailViewModel(
    private val agentId: String,
    private val apiClient: CursorApiClient,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AgentDetailUiState())
    val uiState: StateFlow<AgentDetailUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null
    private var assistantBufferId: String? = null

    init {
        reload()
    }

    fun onDraftChange(value: String) {
        _uiState.update { it.copy(draft = value, error = null) }
    }

    fun reload() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val agent = apiClient.getAgent(agentId)
                val runs = apiClient.listRuns(agentId).items
                val history = runs.asReversed().flatMap { run ->
                    buildList {
                        add(
                            ChatLine(
                                id = "run-${run.id}-meta",
                                kind = ChatLineKind.SYSTEM,
                                text = "Run ${run.id.takeLast(8)} · ${run.status ?: "UNKNOWN"}",
                                meta = run.createdAt,
                            ),
                        )
                        run.result?.takeIf { it.isNotBlank() }?.let { result ->
                            add(
                                ChatLine(
                                    id = "run-${run.id}-result",
                                    kind = ChatLineKind.ASSISTANT,
                                    text = result,
                                ),
                            )
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        agent = agent,
                        runs = runs,
                        lines = history,
                        runStatus = agent.status,
                        isLoading = false,
                    )
                }
                startStream()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.message ?: "Failed to load agent")
                }
            }
        }
    }

    fun sendFollowUp(steer: Boolean = false) {
        val text = _uiState.value.draft.trim()
        if (text.isBlank()) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSending = true,
                    error = null,
                    draft = "",
                    lines = it.lines + ChatLine(
                        id = UUID.randomUUID().toString(),
                        kind = ChatLineKind.USER,
                        text = text,
                    ),
                )
            }
            try {
                val run = apiClient.createRun(agentId, text, steer = steer)
                assistantBufferId = null
                _uiState.update {
                    it.copy(
                        isSending = false,
                        runStatus = run.status ?: "RUNNING",
                        lines = it.lines + ChatLine(
                            id = UUID.randomUUID().toString(),
                            kind = ChatLineKind.SYSTEM,
                            text = if (steer) "Steered current run" else "Follow-up sent · ${run.id ?: ""}",
                        ),
                    )
                }
                if (!_uiState.value.isStreaming) startStream()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSending = false,
                        error = e.message ?: "Failed to send",
                        draft = text,
                    )
                }
            }
        }
    }

    fun cancelActiveRun() {
        val runId = _uiState.value.agent?.latestRunId
            ?: _uiState.value.runs.firstOrNull()?.id
            ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isCancelling = true, error = null) }
            try {
                apiClient.cancelRun(agentId, runId)
                _uiState.update {
                    it.copy(
                        isCancelling = false,
                        runStatus = "CANCELLED",
                        lines = it.lines + ChatLine(
                            id = UUID.randomUUID().toString(),
                            kind = ChatLineKind.SYSTEM,
                            text = "Cancelled $runId",
                        ),
                    )
                }
                refreshAgent()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isCancelling = false, error = e.message ?: "Cancel failed")
                }
            }
        }
    }

    fun archive() {
        viewModelScope.launch {
            try {
                apiClient.archiveAgent(agentId)
                stopStream()
                _uiState.update {
                    it.copy(
                        runStatus = "ARCHIVED",
                        lines = it.lines + ChatLine(
                            id = UUID.randomUUID().toString(),
                            kind = ChatLineKind.SYSTEM,
                            text = "Agent archived",
                        ),
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message ?: "Archive failed") }
            }
        }
    }

    private fun refreshAgent() {
        viewModelScope.launch {
            runCatching {
                val agent = apiClient.getAgent(agentId)
                val runs = apiClient.listRuns(agentId).items
                _uiState.update {
                    it.copy(agent = agent, runs = runs, runStatus = agent.status)
                }
            }
        }
    }

    private fun startStream() {
        stopStream()
        streamJob = viewModelScope.launch {
            _uiState.update { it.copy(isStreaming = true) }
            try {
                apiClient.streamAgent(agentId).collect { event ->
                    handleStreamEvent(event)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isStreaming = false,
                        error = e.message ?: "Stream disconnected",
                    )
                }
            } finally {
                _uiState.update { it.copy(isStreaming = false) }
            }
        }
    }

    private fun stopStream() {
        streamJob?.cancel()
        streamJob = null
        assistantBufferId = null
    }

    private fun handleStreamEvent(event: StreamEvent) {
        when (event) {
            is StreamEvent.Status -> {
                _uiState.update { it.copy(runStatus = event.status ?: it.runStatus) }
            }
            is StreamEvent.Assistant -> appendAssistant(event.text)
            is StreamEvent.Thinking -> {
                _uiState.update {
                    it.copy(
                        lines = it.lines + ChatLine(
                            id = UUID.randomUUID().toString(),
                            kind = ChatLineKind.THINKING,
                            text = event.text,
                        ),
                    )
                }
            }
            is StreamEvent.ToolCall -> {
                val label = buildString {
                    append(event.name ?: "tool")
                    append(" · ")
                    append(event.status ?: "running")
                    event.argsPreview?.let { append(" · ").append(it) }
                }
                _uiState.update {
                    it.copy(
                        lines = it.lines + ChatLine(
                            id = event.callId ?: UUID.randomUUID().toString(),
                            kind = ChatLineKind.TOOL,
                            text = label,
                        ),
                    )
                }
            }
            is StreamEvent.Result -> {
                assistantBufferId = null
                event.text?.takeIf { it.isNotBlank() }?.let { text ->
                    _uiState.update {
                        it.copy(
                            runStatus = event.status ?: it.runStatus,
                            lines = it.lines + ChatLine(
                                id = UUID.randomUUID().toString(),
                                kind = ChatLineKind.ASSISTANT,
                                text = text,
                                meta = event.durationMs?.let { ms -> "${ms}ms" },
                            ),
                        )
                    }
                } ?: _uiState.update { it.copy(runStatus = event.status ?: it.runStatus) }
                refreshAgent()
            }
            is StreamEvent.Error -> {
                _uiState.update {
                    it.copy(
                        lines = it.lines + ChatLine(
                            id = UUID.randomUUID().toString(),
                            kind = ChatLineKind.ERROR,
                            text = listOfNotNull(event.code, event.message).joinToString(": "),
                        ),
                    )
                }
            }
            StreamEvent.Done -> {
                assistantBufferId = null
                refreshAgent()
            }
            StreamEvent.Heartbeat -> Unit
            is StreamEvent.Unknown -> Unit
        }
    }

    private fun appendAssistant(delta: String) {
        if (delta.isEmpty()) return
        _uiState.update { state ->
            val bufferId = assistantBufferId
            if (bufferId != null) {
                val updated = state.lines.map { line ->
                    if (line.id == bufferId) line.copy(text = line.text + delta) else line
                }
                state.copy(lines = updated)
            } else {
                val id = UUID.randomUUID().toString()
                assistantBufferId = id
                state.copy(
                    lines = state.lines + ChatLine(
                        id = id,
                        kind = ChatLineKind.ASSISTANT,
                        text = delta,
                    ),
                )
            }
        }
    }

    override fun onCleared() {
        stopStream()
        super.onCleared()
    }

    companion object {
        fun factory(agentId: String, apiClient: CursorApiClient) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AgentDetailViewModel(agentId, apiClient) as T
                }
            }
    }
}
