package com.huggingpal.android.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.huggingPalStore by preferencesDataStore(name = "huggingpal_settings")

class AppPreferences(private val context: Context) {
    private object Keys {
        val saveChats = booleanPreferencesKey("save_chats")
        val internetTools = booleanPreferencesKey("internet_tools")
        val deviceActions = booleanPreferencesKey("device_actions")
        val darkTheme = booleanPreferencesKey("dark_theme")
        val showReasoningSummary = booleanPreferencesKey("show_reasoning_summary")
        val apiBaseUrl = stringPreferencesKey("api_base_url")
        val apiModel = stringPreferencesKey("api_model")
        val globalSystemPrompt = stringPreferencesKey("global_system_prompt")
        val contextSize = intPreferencesKey("context_size")
        val maxTokens = intPreferencesKey("max_tokens")
        val temperature = floatPreferencesKey("temperature")
        val topP = floatPreferencesKey("top_p")
        val topK = intPreferencesKey("top_k")
    }

    val saveChats: Flow<Boolean> = context.huggingPalStore.data.map { it[Keys.saveChats] ?: true }
    val internetTools: Flow<Boolean> = context.huggingPalStore.data.map { it[Keys.internetTools] ?: false }
    val deviceActions: Flow<Boolean> = context.huggingPalStore.data.map { it[Keys.deviceActions] ?: false }
    val darkTheme: Flow<Boolean> = context.huggingPalStore.data.map { it[Keys.darkTheme] ?: false }
    val showReasoningSummary: Flow<Boolean> = context.huggingPalStore.data.map { it[Keys.showReasoningSummary] ?: false }
    val apiBaseUrl: Flow<String> = context.huggingPalStore.data.map { it[Keys.apiBaseUrl] ?: "https://api.openai.com/v1" }
    val apiModel: Flow<String> = context.huggingPalStore.data.map { it[Keys.apiModel] ?: "gpt-4o-mini" }
    val globalSystemPrompt: Flow<String> = context.huggingPalStore.data.map { it[Keys.globalSystemPrompt] ?: "You are HuggingPal, a helpful assistant." }
    val contextSize: Flow<Int> = context.huggingPalStore.data.map { it[Keys.contextSize] ?: 4096 }
    val maxTokens: Flow<Int> = context.huggingPalStore.data.map { it[Keys.maxTokens] ?: 512 }
    val temperature: Flow<Float> = context.huggingPalStore.data.map { it[Keys.temperature] ?: 0.7f }
    val topP: Flow<Float> = context.huggingPalStore.data.map { it[Keys.topP] ?: 0.9f }
    val topK: Flow<Int> = context.huggingPalStore.data.map { it[Keys.topK] ?: 40 }

    suspend fun setSaveChats(v: Boolean) = context.huggingPalStore.edit { it[Keys.saveChats] = v }
    suspend fun setInternetTools(v: Boolean) = context.huggingPalStore.edit { it[Keys.internetTools] = v }
    suspend fun setDeviceActions(v: Boolean) = context.huggingPalStore.edit { it[Keys.deviceActions] = v }
    suspend fun setDarkTheme(v: Boolean) = context.huggingPalStore.edit { it[Keys.darkTheme] = v }
    suspend fun setShowReasoningSummary(v: Boolean) = context.huggingPalStore.edit { it[Keys.showReasoningSummary] = v }
    suspend fun setApiBaseUrl(v: String) = context.huggingPalStore.edit { it[Keys.apiBaseUrl] = v.trim().trimEnd('/') }
    suspend fun setApiModel(v: String) = context.huggingPalStore.edit { it[Keys.apiModel] = v.trim() }
    suspend fun setGlobalSystemPrompt(v: String) = context.huggingPalStore.edit { it[Keys.globalSystemPrompt] = v }
    suspend fun setContextSize(v: Int) = context.huggingPalStore.edit { it[Keys.contextSize] = v.coerceIn(512, 32768) }
    suspend fun setMaxTokens(v: Int) = context.huggingPalStore.edit { it[Keys.maxTokens] = v.coerceIn(16, 8192) }
    suspend fun setTemperature(v: Float) = context.huggingPalStore.edit { it[Keys.temperature] = v.coerceIn(0f, 2f) }
    suspend fun setTopP(v: Float) = context.huggingPalStore.edit { it[Keys.topP] = v.coerceIn(0.05f, 1f) }
    suspend fun setTopK(v: Int) = context.huggingPalStore.edit { it[Keys.topK] = v.coerceIn(1, 200) }
}
