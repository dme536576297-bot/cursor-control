package com.cursorcontrol.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import okhttp3.Response
import okhttp3.ResponseBody
import java.io.BufferedReader
import java.io.InputStreamReader

class SseParser(private val json: Json) {
    fun parse(response: Response): Flow<StreamEvent> = flow {
        val body: ResponseBody = response.body ?: error("Empty SSE body")
        BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
            var eventType: String? = null
            val dataLines = mutableListOf<String>()

            while (true) {
                val line = reader.readLine() ?: break
                when {
                    line.isEmpty() -> {
                        if (eventType != null || dataLines.isNotEmpty()) {
                            val type = eventType ?: "message"
                            val data = dataLines.joinToString("\n")
                            eventType = null
                            dataLines.clear()
                            emit(decode(type, data))
                        }
                    }
                    line.startsWith(":") -> Unit
                    line.startsWith("event:") -> eventType = line.substringAfter("event:").trim()
                    line.startsWith("data:") -> dataLines += line.substringAfter("data:").trimStart()
                    line.startsWith("id:") -> Unit
                }
            }

            if (eventType != null || dataLines.isNotEmpty()) {
                val type = eventType ?: "message"
                val data = dataLines.joinToString("\n")
                emit(decode(type, data))
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun decode(type: String, data: String): StreamEvent {
        return try {
            when (type) {
                "status" -> {
                    val parsed = json.decodeFromString(StatusEvent.serializer(), data.ifBlank { "{}" })
                    StreamEvent.Status(parsed.status, parsed.runId, parsed.agentId)
                }
                "assistant" -> {
                    val parsed = json.decodeFromString(TextEvent.serializer(), data.ifBlank { "{}" })
                    StreamEvent.Assistant(parsed.text.orEmpty())
                }
                "thinking" -> {
                    val parsed = json.decodeFromString(TextEvent.serializer(), data.ifBlank { "{}" })
                    StreamEvent.Thinking(parsed.text.orEmpty())
                }
                "tool_call" -> {
                    val parsed = json.decodeFromString(ToolCallEvent.serializer(), data.ifBlank { "{}" })
                    StreamEvent.ToolCall(
                        callId = parsed.callId,
                        name = parsed.name,
                        status = parsed.status,
                        argsPreview = parsed.args?.toString()?.take(180),
                    )
                }
                "result" -> {
                    val parsed = json.decodeFromString(ResultEvent.serializer(), data.ifBlank { "{}" })
                    StreamEvent.Result(parsed.status, parsed.text, parsed.durationMs)
                }
                "error" -> {
                    val parsed = json.decodeFromString(ErrorEvent.serializer(), data.ifBlank { "{}" })
                    StreamEvent.Error(parsed.code, parsed.message)
                }
                "heartbeat" -> StreamEvent.Heartbeat
                "done" -> StreamEvent.Done
                else -> StreamEvent.Unknown(type, data)
            }
        } catch (e: Exception) {
            StreamEvent.Unknown(type, data.ifBlank { e.message.orEmpty() })
        }
    }
}
