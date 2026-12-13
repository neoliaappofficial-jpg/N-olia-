package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CharacterDao {
    @Query("SELECT * FROM characters ORDER BY created_at ASC")
    fun observeAllCharacters(): Flow<List<CharacterEntity>>

    @Query("SELECT * FROM characters ORDER BY created_at ASC")
    suspend fun getAllCharactersOnce(): List<CharacterEntity>

    @Query("SELECT * FROM characters WHERE id = :id")
    fun observeCharacter(id: Long): Flow<CharacterEntity?>

    @Query("SELECT * FROM characters WHERE id = :id")
    suspend fun getCharacterById(id: Long): CharacterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCharacter(character: CharacterEntity): Long

    @Update
    suspend fun updateCharacter(character: CharacterEntity)

    @Query("UPDATE characters SET active_mode = :mode WHERE id = :characterId")
    suspend fun updateActiveMode(characterId: Long, mode: String)

    @Query("UPDATE characters SET relationship_level = :level WHERE id = :characterId")
    suspend fun updateRelationshipLevel(characterId: Long, level: Int)

    @Query("DELETE FROM characters WHERE id = :id")
    suspend fun deleteCharacter(id: Long)

    @Query("DELETE FROM characters")
    suspend fun deleteAllCharacters()
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE character_id = :characterId ORDER BY timestamp ASC, id ASC")
    fun observeMessagesForCharacter(characterId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE character_id = :characterId ORDER BY timestamp ASC, id ASC")
    suspend fun getMessagesForCharacterOnce(characterId: Long): List<MessageEntity>

    @Query("SELECT * FROM messages ORDER BY timestamp ASC, id ASC")
    fun observeAllMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages ORDER BY timestamp ASC, id ASC")
    suspend fun getAllMessagesOnce(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE character_id = :characterId ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentMessages(characterId: Long, limit: Int): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM messages WHERE character_id = :characterId")
    suspend fun getMessageCount(characterId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Update
    suspend fun updateMessage(message: MessageEntity)

    @Query("UPDATE messages SET content = :content WHERE id = :id")
    suspend fun updateMessageContent(id: Long, content: String)

    @Query("UPDATE messages SET is_pinned = :isPinned WHERE id = :id")
    suspend fun setMessagePinned(id: Long, isPinned: Boolean)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("DELETE FROM messages WHERE character_id = :characterId")
    suspend fun deleteMessagesForCharacter(characterId: Long)
}

@Dao
interface PermanentMemoryDao {
    @Query("SELECT * FROM permanent_memories WHERE character_id = :characterId ORDER BY created_at DESC, id DESC")
    fun observeMemoriesForCharacter(characterId: Long): Flow<List<PermanentMemoryEntity>>

    @Query("SELECT * FROM permanent_memories ORDER BY created_at DESC, id DESC")
    fun observeAllMemories(): Flow<List<PermanentMemoryEntity>>

    @Query("SELECT * FROM permanent_memories WHERE character_id = :characterId ORDER BY created_at ASC, id ASC")
    suspend fun getMemoriesForCharacterOnce(characterId: Long): List<PermanentMemoryEntity>

    @Query("SELECT * FROM permanent_memories ORDER BY created_at ASC, id ASC")
    suspend fun getAllMemoriesOnce(): List<PermanentMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: PermanentMemoryEntity): Long

    @Update
    suspend fun updateMemory(memory: PermanentMemoryEntity)

    @Query("DELETE FROM permanent_memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)
}

@Dao
interface ConversationSummaryDao {
    @Query("SELECT * FROM conversation_summaries WHERE character_id = :characterId")
    fun observeSummaryForCharacter(characterId: Long): Flow<ConversationSummaryEntity?>

    @Query("SELECT * FROM conversation_summaries")
    fun observeAllSummaries(): Flow<List<ConversationSummaryEntity>>

    @Query("SELECT * FROM conversation_summaries WHERE character_id = :characterId")
    suspend fun getSummaryForCharacterOnce(characterId: Long): ConversationSummaryEntity?

    @Query("SELECT * FROM conversation_summaries")
    suspend fun getAllSummariesOnce(): List<ConversationSummaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSummary(summary: ConversationSummaryEntity)
}
