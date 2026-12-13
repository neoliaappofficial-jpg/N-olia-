package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.CharacterEntity
import com.example.data.local.ConversationSummaryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NeoliaDatabase
import com.example.data.local.PermanentMemoryEntity
import com.example.data.local.SettingsPreferences
import com.example.data.model.AiProvider
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class NeoliaRepository(
    private val database: NeoliaDatabase,
    private val settingsPreferences: SettingsPreferences
) {
    private val characterDao = database.characterDao()
    private val messageDao = database.messageDao()
    private val memoryDao = database.permanentMemoryDao()
    private val summaryDao = database.conversationSummaryDao()

    val allCharacters: Flow<List<CharacterEntity>> = characterDao.observeAllCharacters()
    val allMessages: Flow<List<MessageEntity>> = messageDao.observeAllMessages()
    val allMemories: Flow<List<PermanentMemoryEntity>> = memoryDao.observeAllMemories()
    val allSummaries: Flow<List<ConversationSummaryEntity>> = summaryDao.observeAllSummaries()
    val userSettings: Flow<UserSettings> = settingsPreferences.settingsFlow

    fun observeCharacter(characterId: Long): Flow<CharacterEntity?> =
        characterDao.observeCharacter(characterId)

    fun observeMessages(characterId: Long): Flow<List<MessageEntity>> =
        messageDao.observeMessagesForCharacter(characterId)

    fun observeMemories(characterId: Long): Flow<List<PermanentMemoryEntity>> =
        memoryDao.observeMemoriesForCharacter(characterId)

    fun observeSummary(characterId: Long): Flow<ConversationSummaryEntity?> =
        summaryDao.observeSummaryForCharacter(characterId)

    suspend fun getCharacterOnce(characterId: Long): CharacterEntity? =
        characterDao.getCharacterById(characterId)

    suspend fun getMessagesOnce(characterId: Long): List<MessageEntity> =
        messageDao.getMessagesForCharacterOnce(characterId)

    suspend fun getRecentMessages(characterId: Long, limit: Int = 20): List<MessageEntity> =
        messageDao.getRecentMessages(characterId, limit).reversed()

    suspend fun getMemoriesOnce(characterId: Long): List<PermanentMemoryEntity> =
        memoryDao.getMemoriesForCharacterOnce(characterId)

    suspend fun getSummaryOnce(characterId: Long): ConversationSummaryEntity? =
        summaryDao.getSummaryForCharacterOnce(characterId)

    suspend fun getSettingsOnce(): UserSettings =
        settingsPreferences.getSettingsOnce()

    suspend fun saveCharacter(character: CharacterEntity): Long {
        return if (character.id == 0L) {
            val newId = characterDao.insertCharacter(character)
            if (character.firstMessage.isNotBlank()) {
                messageDao.insertMessage(
                    MessageEntity(
                        characterId = newId,
                        role = "assistant",
                        content = character.firstMessage.trim(),
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
            newId
        } else {
            characterDao.updateCharacter(character)
            character.id
        }
    }

    suspend fun deleteCharacter(characterId: Long) = characterDao.deleteCharacter(characterId)

    suspend fun updateActiveMode(characterId: Long, modeId: String) =
        characterDao.updateActiveMode(characterId, modeId)

    suspend fun updateRelationshipLevel(characterId: Long, level: Int) =
        characterDao.updateRelationshipLevel(characterId, level.coerceIn(1, 100))

    suspend fun insertMessage(message: MessageEntity): Long =
        messageDao.insertMessage(message)

    suspend fun updateMessageContent(messageId: Long, content: String) =
        messageDao.updateMessageContent(messageId, content)

    suspend fun togglePinMessage(message: MessageEntity): Boolean {
        val newPinned = !message.isPinned
        messageDao.setMessagePinned(message.id, newPinned)
        if (newPinned) {
            val existing = memoryDao.getMemoriesForCharacterOnce(message.characterId)
            val snippet = message.content
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(220)
            val alreadyExists = existing.any { it.content == snippet }
            if (!alreadyExists && snippet.isNotBlank()) {
                memoryDao.insertMemory(
                    PermanentMemoryEntity(
                        characterId = message.characterId,
                        memoryType = if (message.role == "user") "fact" else "lore",
                        content = snippet
                    )
                )
            }
        }
        return newPinned
    }

    suspend fun deleteMessage(messageId: Long) = messageDao.deleteMessage(messageId)

    suspend fun resetConversation(character: CharacterEntity) {
        messageDao.deleteMessagesForCharacter(character.id)
        if (character.firstMessage.isNotBlank()) {
            messageDao.insertMessage(
                MessageEntity(
                    characterId = character.id,
                    role = "assistant",
                    content = character.firstMessage,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun addMemory(characterId: Long, type: String, content: String): Long =
        memoryDao.insertMemory(
            PermanentMemoryEntity(
                characterId = characterId,
                memoryType = type,
                content = content.trim()
            )
        )

    suspend fun updateMemory(memory: PermanentMemoryEntity) = memoryDao.updateMemory(memory)

    suspend fun deleteMemory(memoryId: Long) = memoryDao.deleteMemory(memoryId)

    suspend fun upsertSummary(characterId: Long, summary: String, summarizedCount: Int) {
        summaryDao.upsertSummary(
            ConversationSummaryEntity(
                characterId = characterId,
                summary = summary.trim(),
                summarizedMessageCount = summarizedCount,
                lastUpdatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun updateApiConfig(provider: AiProvider, apiKey: String, modelName: String) =
        settingsPreferences.updateApiConfig(provider, apiKey, modelName)

    suspend fun updatePersona(name: String, traits: String, backstory: String) =
        settingsPreferences.updatePersona(name, traits, backstory)

    suspend fun exportAllDataAsJson(): String {
        val characters = characterDao.getAllCharactersOnce()
        val messages = messageDao.getAllMessagesOnce()
        val memories = memoryDao.getAllMemoriesOnce()
        val summaries = summaryDao.getAllSummariesOnce()
        val settings = settingsPreferences.getSettingsOnce()

        val root = JSONObject()
        root.put("app", "Neolia")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("provider", settings.provider.id)
            put("modelName", settings.modelName)
            put("personaName", settings.personaName)
            put("personaTraits", settings.personaTraits)
            put("personaBackstory", settings.personaBackstory)
        }
        root.put("settings", settingsObj)

        val charsArr = JSONArray()
        characters.forEach { c ->
            charsArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("tagline", c.tagline)
                put("personality", c.personality)
                put("scenario", c.scenario)
                put("firstMessage", c.firstMessage)
                put("avatarColor", c.avatarColor)
                put("avatarResName", c.avatarResName)
                put("voiceStyle", c.voiceStyle)
                put("relationshipLevel", c.relationshipLevel)
                put("category", c.category)
                put("activeMode", c.activeMode)
                put("createdAt", c.createdAt)
            })
        }
        root.put("characters", charsArr)

        val msgsArr = JSONArray()
        messages.forEach { m ->
            msgsArr.put(JSONObject().apply {
                put("characterId", m.characterId)
                put("role", m.role)
                put("content", m.content)
                put("isPinned", m.isPinned)
                put("timestamp", m.timestamp)
            })
        }
        root.put("messages", msgsArr)

        val memsArr = JSONArray()
        memories.forEach { mem ->
            memsArr.put(JSONObject().apply {
                put("characterId", mem.characterId)
                put("memoryType", mem.memoryType)
                put("content", mem.content)
                put("createdAt", mem.createdAt)
            })
        }
        root.put("permanentMemories", memsArr)

        val sumsArr = JSONArray()
        summaries.forEach { s ->
            sumsArr.put(JSONObject().apply {
                put("characterId", s.characterId)
                put("summary", s.summary)
                put("summarizedMessageCount", s.summarizedMessageCount)
                put("lastUpdatedAt", s.lastUpdatedAt)
            })
        }
        root.put("conversationSummaries", sumsArr)

        return root.toString(2)
    }

    suspend fun importAllDataFromJson(jsonText: String): Int {
        val root = JSONObject(jsonText)
        val charsArr = root.optJSONArray("characters") ?: JSONArray()
        val msgsArr = root.optJSONArray("messages") ?: JSONArray()
        val memsArr = root.optJSONArray("permanentMemories") ?: JSONArray()
        val sumsArr = root.optJSONArray("conversationSummaries") ?: JSONArray()

        root.optJSONObject("settings")?.let { s ->
            val current = settingsPreferences.getSettingsOnce()
            val provider = AiProvider.fromId(s.optString("provider", current.provider.id))
            settingsPreferences.importAllSettings(
                UserSettings(
                    provider = provider,
                    apiKey = current.apiKey, // Never overwrite local API key with empty export
                    modelName = s.optString("modelName", provider.defaultModel),
                    personaName = s.optString("personaName", current.personaName),
                    personaTraits = s.optString("personaTraits", current.personaTraits),
                    personaBackstory = s.optString("personaBackstory", current.personaBackstory)
                )
            )
        }

        var importedCount = 0
        database.withTransaction {
            characterDao.deleteAllCharacters()
            val idMap = mutableMapOf<Long, Long>()

            for (i in 0 until charsArr.length()) {
                val o = charsArr.getJSONObject(i)
                val oldId = o.optLong("id", (i + 1).toLong())
                val newId = characterDao.insertCharacter(
                    CharacterEntity(
                        name = o.getString("name"),
                        tagline = o.optString("tagline", ""),
                        personality = o.optString("personality", ""),
                        scenario = o.optString("scenario", ""),
                        firstMessage = o.optString("firstMessage", ""),
                        avatarColor = o.optString("avatarColor", "#FF2D65"),
                        avatarResName = o.optString("avatarResName", ""),
                        voiceStyle = o.optString("voiceStyle", "Chaleureuse"),
                        relationshipLevel = o.optInt("relationshipLevel", 25),
                        category = o.optString("category", "chill"),
                        activeMode = o.optString("activeMode", o.optString("category", "chill")),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
                idMap[oldId] = newId
                importedCount++
            }

            for (i in 0 until msgsArr.length()) {
                val o = msgsArr.getJSONObject(i)
                val newCharId = idMap[o.optLong("characterId")] ?: continue
                messageDao.insertMessage(
                    MessageEntity(
                        characterId = newCharId,
                        role = o.optString("role", "assistant"),
                        content = o.getString("content"),
                        isPinned = o.optBoolean("isPinned", false),
                        timestamp = o.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until memsArr.length()) {
                val o = memsArr.getJSONObject(i)
                val newCharId = idMap[o.optLong("characterId")] ?: continue
                memoryDao.insertMemory(
                    PermanentMemoryEntity(
                        characterId = newCharId,
                        memoryType = o.optString("memoryType", "fact"),
                        content = o.getString("content"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            for (i in 0 until sumsArr.length()) {
                val o = sumsArr.getJSONObject(i)
                val newCharId = idMap[o.optLong("characterId")] ?: continue
                summaryDao.upsertSummary(
                    ConversationSummaryEntity(
                        characterId = newCharId,
                        summary = o.optString("summary", ""),
                        summarizedMessageCount = o.optInt("summarizedMessageCount", 0),
                        lastUpdatedAt = o.optLong("lastUpdatedAt", System.currentTimeMillis())
                    )
                )
            }
        }
        return importedCount
    }
}
