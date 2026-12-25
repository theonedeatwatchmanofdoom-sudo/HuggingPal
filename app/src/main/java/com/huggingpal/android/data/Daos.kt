package com.huggingpal.android.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats ORDER BY updatedAt DESC") fun observeAll(): Flow<List<ChatEntity>>
    @Query("SELECT * FROM chats WHERE id = :id LIMIT 1") suspend fun find(id: String): ChatEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(chat: ChatEntity)
    @Query("UPDATE chats SET updatedAt = :updatedAt, title = CASE WHEN title = 'New chat' OR title = '' THEN :title ELSE title END WHERE id = :id") suspend fun touch(id: String, updatedAt: Long, title: String)
    @Query("DELETE FROM chats WHERE id = :id") suspend fun delete(id: String)
    @Query("DELETE FROM chats") suspend fun deleteAll()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt ASC") fun observeForChat(chatId: String): Flow<List<MessageEntity>>
    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY createdAt DESC LIMIT :limit") suspend fun latest(chatId: String, limit: Int): List<MessageEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insert(message: MessageEntity)
    @Query("DELETE FROM messages WHERE chatId = :chatId") suspend fun deleteForChat(chatId: String)
    @Query("DELETE FROM messages") suspend fun deleteAll()
}

@Dao
interface ModelDao {
    @Query("SELECT * FROM models ORDER BY createdAt DESC") fun observeAll(): Flow<List<ModelEntity>>
    @Query("SELECT * FROM models WHERE id = :id LIMIT 1") suspend fun find(id: String): ModelEntity?
    @Query("SELECT * FROM models WHERE isActive = 1 LIMIT 1") suspend fun active(): ModelEntity?
    @Query("SELECT * FROM models WHERE downloadId = :downloadId LIMIT 1") suspend fun findByDownloadId(downloadId: Long): ModelEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(model: ModelEntity)
    @Query("UPDATE models SET isActive = 0") suspend fun clearActive()
    @Query("UPDATE models SET isActive = 1 WHERE id = :id") suspend fun setActive(id: String)
    @Query("UPDATE models SET filePath = :path, isDownloaded = :downloaded, downloadStatus = :status, downloadId = :downloadId WHERE id = :id") suspend fun updateDownload(id: String, path: String, downloaded: Boolean, status: String, downloadId: Long?)
    @Query("DELETE FROM models WHERE id = :id") suspend fun delete(id: String)
}

@Dao
interface PalDao {
    @Query("SELECT * FROM pals ORDER BY createdAt DESC") fun observeAll(): Flow<List<PalEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(pal: PalEntity)
    @Query("DELETE FROM pals WHERE id = :id") suspend fun delete(id: String)
}
