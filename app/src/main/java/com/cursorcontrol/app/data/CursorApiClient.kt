package com.cursorcontrol.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

class CursorApiException(
    val statusCode: Int,
    message: String,
) : Exception(message)

class CursorApiClient(
    private val apiKeyProvider: () -> String?,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
    }

    private val sseParser = SseParser(json)

    private val streamClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private val shortClient = streamClient.newBuilder()
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build()

    private val mediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun validateKey(apiKey: String): MeResponse = withContext(Dispatchers.IO) {
        get("/v1/me", MeResponse.serializer(), apiKeyOverride = apiKey)
    }

    suspend fun listAgents(
        limit: Int = 50,
        includeArchived: Boolean = false,
    ): AgentListResponse = withContext(Dispatchers.IO) {
        get(
            "/v1/agents?limit=$limit&includeArchived=$includeArchived",
            AgentListResponse.serializer(),
        )
    }

    suspend fun getAgent(agentId: String): AgentDetail = withContext(Dispatchers.IO) {
        get("/v1/agents/$agentId", AgentDetail.serializer())
    }

    suspend fun listRuns(agentId: String, limit: Int = 30): RunListResponse =
        withContext(Dispatchers.IO) {
            get("/v1/agents/$agentId/runs?limit=$limit", RunListResponse.serializer())
        }

    suspend fun getRun(agentId: String, runId: String): AgentRun =
        withContext(Dispatchers.IO) {
            get("/v1/agents/$agentId/runs/$runId", AgentRun.serializer())
        }

    suspend fun createAgent(request: CreateAgentRequest): CreateAgentResponse =
        withContext(Dispatchers.IO) {
            val payload = json.encodeToString(request)
            postJson("/v1/agents", payload, CreateAgentResponse.serializer())
        }

    suspend fun createRun(
        agentId: String,
        text: String,
        steer: Boolean = false,
    ): CreateRunResponse = withContext(Dispatchers.IO) {
        val body = CreateRunRequest(
            prompt = PromptBody(text),
            delivery = if (steer) "steer" else null,
        )
        val payload = json.encodeToString(body)
        postJson("/v1/agents/$agentId/runs", payload, CreateRunResponse.serializer())
    }

    suspend fun cancelRun(agentId: String, runId: String) = withContext(Dispatchers.IO) {
        postEmpty("/v1/agents/$agentId/runs/$runId/cancel")
    }

    suspend fun archiveAgent(agentId: String) = withContext(Dispatchers.IO) {
        postEmpty("/v1/agents/$agentId/archive")
    }

    suspend fun listModels(): ModelsResponse = withContext(Dispatchers.IO) {
        get("/v1/models", ModelsResponse.serializer())
    }

    fun streamAgent(agentId: String): Flow<StreamEvent> {
        val request = authorizedRequestBuilder("/v1/agents/$agentId/stream")
            .header("Accept", "text/event-stream")
            .get()
            .build()
        val response = streamClient.newCall(request).execute()
        if (!response.isSuccessful) {
            val message = response.body?.string().orEmpty()
            response.close()
            throw CursorApiException(response.code, friendlyError(response.code, message))
        }
        return sseParser.parse(response)
    }

    fun streamRun(agentId: String, runId: String): Flow<StreamEvent> {
        val request = authorizedRequestBuilder("/v1/agents/$agentId/runs/$runId/stream")
            .header("Accept", "text/event-stream")
            .get()
            .build()
        val response = streamClient.newCall(request).execute()
        if (!response.isSuccessful) {
            val message = response.body?.string().orEmpty()
            response.close()
            throw CursorApiException(response.code, friendlyError(response.code, message))
        }
        return sseParser.parse(response)
    }

    private fun <T> get(
        path: String,
        deserializer: DeserializationStrategy<T>,
        apiKeyOverride: String? = null,
    ): T {
        val request = authorizedRequestBuilder(path, apiKeyOverride).get().build()
        return execute(request, deserializer)
    }

    private fun <T> postJson(
        path: String,
        payload: String,
        deserializer: DeserializationStrategy<T>,
    ): T {
        val request = authorizedRequestBuilder(path)
            .post(payload.toRequestBody(mediaType))
            .build()
        return execute(request, deserializer)
    }

    private fun postEmpty(path: String) {
        val request = authorizedRequestBuilder(path)
            .post("{}".toRequestBody(mediaType))
            .build()
        shortClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw CursorApiException(
                    response.code,
                    friendlyError(response.code, response.body?.string().orEmpty()),
                )
            }
        }
    }

    private fun <T> execute(
        request: Request,
        deserializer: DeserializationStrategy<T>,
    ): T {
        shortClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw CursorApiException(response.code, friendlyError(response.code, raw))
            }
            return json.decodeFromString(deserializer, raw.ifBlank { "{}" })
        }
    }

    private fun authorizedRequestBuilder(
        path: String,
        apiKeyOverride: String? = null,
    ): Request.Builder {
        val apiKey = apiKeyOverride ?: apiKeyProvider()
            ?: throw CursorApiException(401, "API key missing. Sign in again.")
        return Request.Builder()
            .url(BASE_URL + path)
            .header("Authorization", Credentials.basic(apiKey, ""))
            .header("Accept", "application/json")
    }

    private fun friendlyError(code: Int, raw: String): String {
        val parsed = runCatching {
            json.decodeFromString(ApiErrorBody.serializer(), raw)
        }.getOrNull()
        val detail = listOfNotNull(parsed?.message, parsed?.error, parsed?.code)
            .firstOrNull()
            ?.takeIf { it.isNotBlank() }
        return when {
            detail != null -> "HTTP $code: $detail"
            raw.isNotBlank() -> "HTTP $code: ${raw.take(240)}"
            else -> "HTTP $code"
        }
    }

    companion object {
        const val BASE_URL = "https://api.cursor.com"
    }
}
