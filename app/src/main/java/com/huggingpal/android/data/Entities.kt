package com.huggingpal.android.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "chats", indices = [Index("updatedAt")])
data class ChatEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "messages", indices = [Index("chatId"), Index("createdAt")])
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val role: String,
    val content: String,
    val createdAt: Long
)

@Entity(tableName = "models")
data class ModelEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val repoId: String,
    val fileName: String,
    val filePath: String,
    val sizeBytes: Long,
    val isDownloaded: Boolean,
    val isActive: Boolean,
    val downloadId: Long?,
    val downloadStatus: String,
    val systemPrompt: String,
    val contextSize: Int,
    val maxOutputTokens: Int,
    val temperature: Float,
    val topP: Float,
    val topK: Int,
    val createdAt: Long
)

@Entity(tableName = "pals")
data class PalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val systemPrompt: String,
    val modelId: String,
    val createdAt: Long
)
