package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "characters")
data class CharacterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val tagline: String,
    val personality: String,
    val scenario: String,
    @ColumnInfo(name = "first_message") val firstMessage: String,
    @ColumnInfo(name = "avatar_color") val avatarColor: String,
    @ColumnInfo(name = "avatar_res_name") val avatarResName: String = "",
    @ColumnInfo(name = "voice_style") val voiceStyle: String = "Expressive & Chaleureuse",
    @ColumnInfo(name = "relationship_level") val relationshipLevel: Int = 25,
    val category: String,
    @ColumnInfo(name = "active_mode") val activeMode: String = category,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["character_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["character_id"])]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "character_id") val characterId: Long,
    val role: String, // "user" or "assistant"
    val content: String,
    @ColumnInfo(name = "image_uri") val imageUri: String? = null,
    @ColumnInfo(name = "is_pinned") val isPinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "permanent_memories",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["character_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["character_id"])]
)
data class PermanentMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "character_id") val characterId: Long,
    @ColumnInfo(name = "memory_type") val memoryType: String, // "fact", "lore", "relationship"
    val content: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "conversation_summaries",
    foreignKeys = [
        ForeignKey(
            entity = CharacterEntity::class,
            parentColumns = ["id"],
            childColumns = ["character_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ConversationSummaryEntity(
    @PrimaryKey @ColumnInfo(name = "character_id") val characterId: Long,
    val summary: String,
    @ColumnInfo(name = "summarized_message_count") val summarizedMessageCount: Int = 0,
    @ColumnInfo(name = "last_updated_at") val lastUpdatedAt: Long = System.currentTimeMillis()
)
