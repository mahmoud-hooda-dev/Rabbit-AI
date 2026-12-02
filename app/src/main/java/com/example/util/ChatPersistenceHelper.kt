package com.example.util

import android.content.Context
import com.example.data.ai.ExecutiveDiagnosticResult
import com.example.data.local.RabbitDatabase
import com.example.data.model.ChatSessionEntity
import com.example.ui.RabbitChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Shared Room-backed chat persistence helper used by BOTH the main app ([com.example.ui.RabbitViewModel])
 * and the Side-Button Wake-Up overlay ([com.example.assistant.AssistantWakeActivity]) so every single
 * conversation and turn is saved automatically and immediately.
 */
object ChatPersistenceHelper {

    fun serializeMessages(messages: List<RabbitChatMessage>): String {
        val array = JSONArray()
        for (m in messages) {
            val obj = JSONObject()
            obj.put("id", m.id)
            obj.put("isUser", m.isUser)
            obj.put("text", m.text)
            obj.put("timestamp", m.timestamp)
            val diag = m.diagnosticResult
            if (diag != null) {
                obj.put("fullMarkdownResponse", diag.fullMarkdownResponse)
                obj.put("executiveSummary", diag.executiveSummary)
                obj.put("issueCategory", diag.issueCategory)
                obj.put("modelUsed", diag.modelUsed)
                obj.put("isGeneralChat", diag.isGeneralChat)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun parseStoredMessages(json: String): List<RabbitChatMessage> {
        if (json.isBlank()) return emptyList()
        val list = mutableListOf<RabbitChatMessage>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val isUser = obj.optBoolean("isUser", false)
                val text = obj.optString("text", "")
                val fullMd = obj.optString("fullMarkdownResponse", "")
                val summary = obj.optString("executiveSummary", text)
                val diag = if (!isUser && (fullMd.isNotBlank() || summary.isNotBlank())) {
                    ExecutiveDiagnosticResult(
                        query = "",
                        issueCategory = obj.optString("issueCategory", "General Assistance"),
                        executiveSummary = summary.ifBlank { text },
                        fullMarkdownResponse = fullMd.ifBlank { text },
                        isFromAi = true,
                        isGeneralChat = obj.optBoolean("isGeneralChat", true),
                        modelUsed = obj.optString("modelUsed", "")
                    )
                } else {
                    null
                }
                list.add(
                    RabbitChatMessage(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        isUser = isUser,
                        text = text,
                        diagnosticResult = diag,
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun buildSessionTitle(messages: List<RabbitChatMessage>, prefix: String = ""): String {
        val firstPrompt = messages.firstOrNull { it.isUser }?.text?.trim().orEmpty()
            .ifBlank { messages.firstOrNull()?.text?.trim().orEmpty() }
            .ifBlank { "Rabbit Session" }
        val clean = firstPrompt.replace("\n", " ").trim()
        val maxBody = (34 - prefix.length).coerceAtLeast(16)
        val body = if (clean.length > maxBody) clean.take(maxBody - 2).trimEnd() + ".." else clean
        return "$prefix$body"
    }

    suspend fun upsertChatSession(
        context: Context,
        sessionId: String,
        messages: List<RabbitChatMessage>,
        userEmail: String = "",
        titlePrefix: String = ""
    ) {
        if (messages.isEmpty()) return
        val nonStreaming = messages.filterNot { it.isStreaming && it.text.isBlank() }
        if (nonStreaming.isEmpty()) return
        withContext(Dispatchers.IO) {
            try {
                val dao = RabbitDatabase.getDatabase(context.applicationContext).rabbitDao()
                dao.insertChatSession(
                    ChatSessionEntity(
                        id = sessionId,
                        title = buildSessionTitle(nonStreaming, prefix = titlePrefix),
                        timestamp = nonStreaming.lastOrNull()?.timestamp ?: System.currentTimeMillis(),
                        messagesJson = serializeMessages(nonStreaming),
                        userEmail = userEmail
                    )
                )
            } catch (_: Exception) {
            }
        }
    }
}
