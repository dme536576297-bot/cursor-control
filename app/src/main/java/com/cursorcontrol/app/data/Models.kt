package com.cursorcontrol.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class MeResponse(
    val apiKeyName: String? = null,
    val userEmail: String? = null,
    val userFirstName: String? = null,
    val userLastName: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class AgentEnv(
    val type: String? = null,
    val name: String? = null,
)

@Serializable
data class AgentSummary(
    val id: String,
    val name: String? = null,
    val status: String? = null,
    val env: AgentEnv? = null,
    val url: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val latestRunId: String? = null,
)

@Serializable
data class AgentListResponse(
    val items: List<AgentSummary> = emptyList(),
    val nextCursor: String? = null,
)

@Serializable
data class AgentRepo(
    val url: String,
    val startingRef: String? = null,
    val prUrl: String? = null,
)

@Serializable
data class AgentDetail(
    val id: String,
    val name: String? = null,
    val status: String? = null,
    val env: AgentEnv? = null,
    val repos: List<AgentRepo> = emptyList(),
    val workOnCurrentBranch: Boolean? = null,
    val autoCreatePR: Boolean? = null,
    val url: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val latestRunId: String? = null,
)

@Serializable
data class GitBranch(
    val repoUrl: String? = null,
    val branch: String? = null,
    val prUrl: String? = null,
)

@Serializable
data class RunGit(
    val branches: List<GitBranch> = emptyList(),
)

@Serializable
data class AgentRun(
    val id: String,
    val agentId: String? = null,
    val status: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val durationMs: Long? = null,
    val result: String? = null,
    val git: RunGit? = null,
)

@Serializable
data class RunListResponse(
    val items: List<AgentRun> = emptyList(),
    val nextCursor: String? = null,
)

@Serializable
data class CreateAgentRequest(
    val prompt: PromptBody,
    val name: String? = null,
    val model: ModelSelection? = null,
    val env: AgentEnv? = null,
    val repos: List<AgentRepo>? = null,
    val autoCreatePR: Boolean? = null,
    val workOnCurrentBranch: Boolean? = null,
)

@Serializable
data class PromptBody(
    val text: String,
)

@Serializable
data class ModelSelection(
    val id: String,
    val params: List<ModelParam>? = null,
)

@Serializable
data class ModelParam(
    val id: String,
    val value: String,
)

@Serializable
data class CreateAgentResponse(
    val agent: AgentDetail,
    val run: AgentRun? = null,
)

@Serializable
data class CreateRunRequest(
    val prompt: PromptBody,
    val delivery: String? = null,
)

@Serializable
data class CreateRunResponse(
    val id: String? = null,
    val agentId: String? = null,
    val status: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

@Serializable
data class ModelInfo(
    val id: String,
    val displayName: String? = null,
    val description: String? = null,
)

@Serializable
data class ModelsResponse(
    val items: List<ModelInfo> = emptyList(),
)

@Serializable
data class RepositoryInfo(
    val url: String,
)

@Serializable
data class RepositoriesResponse(
    val items: List<RepositoryInfo> = emptyList(),
)

@Serializable
data class StatusEvent(
    val runId: String? = null,
    val agentId: String? = null,
    val status: String? = null,
)

@Serializable
data class TextEvent(
    val text: String? = null,
)

@Serializable
data class ToolCallEvent(
    val callId: String? = null,
    val name: String? = null,
    val status: String? = null,
    val args: JsonElement? = null,
    val result: JsonElement? = null,
)

@Serializable
data class ResultEvent(
    val runId: String? = null,
    val status: String? = null,
    val text: String? = null,
    val durationMs: Long? = null,
)

@Serializable
data class ErrorEvent(
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class ApiErrorBody(
    val error: String? = null,
    val message: String? = null,
    @SerialName("code") val code: String? = null,
)

sealed interface StreamEvent {
    data class Status(val status: String?, val runId: String?, val agentId: String?) : StreamEvent
    data class Assistant(val text: String) : StreamEvent
    data class Thinking(val text: String) : StreamEvent
    data class ToolCall(
        val callId: String?,
        val name: String?,
        val status: String?,
        val argsPreview: String?,
    ) : StreamEvent
    data class Result(val status: String?, val text: String?, val durationMs: Long?) : StreamEvent
    data class Error(val code: String?, val message: String?) : StreamEvent
    data object Heartbeat : StreamEvent
    data object Done : StreamEvent
    data class Unknown(val type: String, val raw: String) : StreamEvent
}

data class ChatLine(
    val id: String,
    val kind: ChatLineKind,
    val text: String,
    val meta: String? = null,
)

enum class ChatLineKind {
    USER,
    ASSISTANT,
    THINKING,
    TOOL,
    SYSTEM,
    ERROR,
}
