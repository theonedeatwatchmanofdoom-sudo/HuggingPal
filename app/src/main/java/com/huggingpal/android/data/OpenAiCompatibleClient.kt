package com.huggingpal.android.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatTurn(val role: String, val content: String)

class OpenAiCompatibleClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun reply(
        baseUrl: String,
        model: String,
        apiKey: String,
        messages: List<ChatTurn>,
        maxTokens: Int,
        temperature: Float,
        topP: Float
    ): String = withContext(Dispatchers.IO) {
        require(baseUrl.startsWith("https://")) { "Use an HTTPS API endpoint." }
        require(model.isNotBlank()) { "Enter the API model name in Settings." }
        require(apiKey.isNotBlank()) { "Add your API key in Settings." }
        val jsonMessages = JSONArray()
        messages.forEach { jsonMessages.put(JSONObject().put("role", it.role).put("content", it.content)) }
        val payload = JSONObject()
            .put("model", model)
            .put("messages", jsonMessages)
            .put("max_tokens", maxTokens.coerceIn(16, 8192))
            .put("temperature", temperature.coerceIn(0f, 2f).toDouble())
            .put("top_p", topP.coerceIn(0.05f, 1f).toDouble())
        val body = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(baseUrl.trimEnd('/') + "/chat/completions")
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(body)
            .build()
        client.newCall(request).execute().use { response ->
            val responseText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val details = runCatching { JSONObject(responseText).optJSONObject("error")?.optString("message") }.getOrNull()
                throw IllegalStateException(details?.takeIf(String::isNotBlank) ?: "API request failed (${response.code}). Check the endpoint, key and model name.")
            }
            val choices = JSONObject(responseText).optJSONArray("choices")
            val message = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
            message?.takeIf(String::isNotBlank) ?: throw IllegalStateException("The API returned an empty response.")
        }
    }
}
