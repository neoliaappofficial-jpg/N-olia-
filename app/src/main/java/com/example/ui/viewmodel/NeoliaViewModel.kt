package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiService
import com.example.data.ai.MissingApiKeyException
import com.example.data.local.CharacterEntity
import com.example.data.local.ConversationSummaryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NeoliaDatabase
import com.example.data.local.PermanentMemoryEntity
import com.example.data.local.SettingsPreferences
import com.example.data.model.AiProvider
import com.example.data.model.ChatMode
import com.example.data.model.UserSettings
import com.example.data.repository.NeoliaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NeoliaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = NeoliaDatabase.getInstance(application)
    private val settingsPrefs = SettingsPreferences(application)
    private val repository = NeoliaRepository(database, settingsPrefs)
    private val aiService = AiService(application)

    val characters: StateFlow<List<CharacterEntity>> = repository.allCharacters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMessages: StateFlow<List<MessageEntity>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allMemories: StateFlow<List<PermanentMemoryEntity>> = repository.allMemories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSummaries: StateFlow<List<ConversationSummaryEntity>> = repository.allSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userSettings: StateFlow<UserSettings> = repository.userSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _streamingCharacterId = MutableStateFlow<Long?>(null)
    val streamingCharacterId: StateFlow<Long?> = _streamingCharacterId.asStateFlow()

    private val _streamingMessageId = MutableStateFlow<Long?>(null)
    val streamingMessageId: StateFlow<Long?> = _streamingMessageId.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    private val _needsApiKey = MutableStateFlow(false)
    val needsApiKey: StateFlow<Boolean> = _needsApiKey.asStateFlow()

    private val _connectionTestState = MutableStateFlow<String?>(null)
    val connectionTestState: StateFlow<String?> = _connectionTestState.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    private val _isSummarizing = MutableStateFlow(false)
    val isSummarizing: StateFlow<Boolean> = _isSummarizing.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var activeStreamJob: Job? = null

    fun observeCharacter(characterId: Long): Flow<CharacterEntity?> =
        repository.observeCharacter(characterId)

    fun observeMessages(characterId: Long): Flow<List<MessageEntity>> =
        repository.observeMessages(characterId)

    fun observeMemories(characterId: Long): Flow<List<PermanentMemoryEntity>> =
        repository.observeMemories(characterId)

    fun observeSummary(characterId: Long): Flow<ConversationSummaryEntity?> =
        repository.observeSummary(characterId)

    fun clearChatError() {
        _chatError.value = null
        _needsApiKey.value = false
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun sendMessage(characterId: Long, rawText: String, imageUri: String? = null) {
        val text = rawText.trim()
        if (text.isBlank() && imageUri.isNullOrBlank()) return
        if (_streamingCharacterId.value != null) return

        viewModelScope.launch {
            _chatError.value = null
            _needsApiKey.value = false
            val userMsgContent = text.ifBlank { "*partage une image*" }
            repository.insertMessage(
                MessageEntity(
                    characterId = characterId,
                    role = "user",
                    content = userMsgContent,
                    imageUri = imageUri,
                    timestamp = System.currentTimeMillis()
                )
            )
            streamAssistantReply(characterId)
        }
    }

    fun regenerateLastReply(characterId: Long) {
        if (_streamingCharacterId.value != null) return
        viewModelScope.launch {
            _chatError.value = null
            _needsApiKey.value = false
            val messages = repository.getMessagesOnce(characterId)
            val last = messages.lastOrNull()
            if (last != null && last.role == "assistant" && messages.size > 1) {
                repository.deleteMessage(last.id)
            }
            streamAssistantReply(characterId)
        }
    }

    fun stopStreaming() {
        activeStreamJob?.cancel()
        activeStreamJob = null
        _streamingCharacterId.value = null
        _streamingMessageId.value = null
    }

    private fun streamAssistantReply(characterId: Long) {
        activeStreamJob?.cancel()
        activeStreamJob = viewModelScope.launch {
            val character = repository.getCharacterOnce(characterId) ?: return@launch
            val settings = repository.getSettingsOnce()
            if (settings.apiKey.isBlank()) {
                _needsApiKey.value = true
                _chatError.value = "Ajoute une clé API gratuite (Google AI Studio, Groq ou OpenRouter) dans Profil pour discuter."
                return@launch
            }

            val memories = repository.getMemoriesOnce(characterId)
            val summary = repository.getSummaryOnce(characterId)
            val recent = repository.getRecentMessages(characterId, limit = 20)

            val assistantMsgId = repository.insertMessage(
                MessageEntity(
                    characterId = characterId,
                    role = "assistant",
                    content = "",
                    timestamp = System.currentTimeMillis()
                )
            )

            _streamingCharacterId.value = characterId
            _streamingMessageId.value = assistantMsgId

            val buffer = StringBuilder()
            try {
                aiService.streamChatReply(
                    settings = settings,
                    character = character,
                    memories = memories,
                    summary = summary,
                    recentMessages = recent
                ).collect { chunk ->
                    buffer.append(chunk)
                    repository.updateMessageContent(assistantMsgId, buffer.toString())
                }

                if (buffer.isBlank()) {
                    repository.deleteMessage(assistantMsgId)
                    _chatError.value = "Aucune réponse reçue du modèle. Vérifie ta clé ou ton modèle."
                } else {
                    // Gently grow relationship intimacy every turn up to 100
                    val bump = if (ChatMode.fromIdOrLabel(character.activeMode) == ChatMode.HOT_ROMANCE) 2 else 1
                    repository.updateRelationshipLevel(
                        characterId,
                        (character.relationshipLevel + bump).coerceAtMost(100)
                    )
                    maybeTriggerAutoSummary(character, settings)
                }
            } catch (e: MissingApiKeyException) {
                repository.deleteMessage(assistantMsgId)
                _needsApiKey.value = true
                _chatError.value = e.message
            } catch (e: Exception) {
                if (buffer.isBlank()) {
                    repository.deleteMessage(assistantMsgId)
                }
                _chatError.value = e.message ?: "Erreur lors de la connexion à l'IA."
            } finally {
                _streamingCharacterId.value = null
                _streamingMessageId.value = null
            }
        }
    }

    private fun maybeTriggerAutoSummary(character: CharacterEntity, settings: UserSettings) {
        viewModelScope.launch {
            val allMsgs = repository.getMessagesOnce(character.id)
            val existingSummary = repository.getSummaryOnce(character.id)
            val lastCount = existingSummary?.summarizedMessageCount ?: 0
            if (allMsgs.size >= 24 && (allMsgs.size - lastCount) >= 10) {
                val sliceEnd = (allMsgs.size - 16).coerceAtLeast(0)
                val toCondense = allMsgs.subList(lastCount.coerceAtMost(sliceEnd), sliceEnd)
                if (toCondense.isNotEmpty()) {
                    val result = aiService.generateSummaryAndFacts(
                        settings = settings,
                        character = character,
                        existingSummary = existingSummary?.summary.orEmpty(),
                        messagesToCondense = toCondense
                    )
                    if (result != null) {
                        repository.upsertSummary(character.id, result.summary, sliceEnd)
                        result.newFacts.forEach { fact ->
                            repository.addMemory(character.id, "fact", fact)
                        }
                    }
                }
            }
        }
    }

    fun summarizeNow(characterId: Long) {
        if (_isSummarizing.value) return
        viewModelScope.launch {
            _isSummarizing.value = true
            try {
                val character = repository.getCharacterOnce(characterId) ?: return@launch
                val settings = repository.getSettingsOnce()
                if (settings.apiKey.isBlank()) {
                    _statusBanner.value = "Configure une clé API dans Profil pour résumer automatiquement."
                    return@launch
                }
                val msgs = repository.getMessagesOnce(characterId)
                val existing = repository.getSummaryOnce(characterId)
                val result = aiService.generateSummaryAndFacts(
                    settings = settings,
                    character = character,
                    existingSummary = existing?.summary.orEmpty(),
                    messagesToCondense = msgs.takeLast(30)
                )
                if (result != null) {
                    repository.upsertSummary(characterId, result.summary, msgs.size)
                    result.newFacts.forEach { fact ->
                        repository.addMemory(characterId, "fact", fact)
                    }
                    _statusBanner.value = "Résumé et souvenirs mis à jour !"
                } else {
                    _statusBanner.value = "Impossible de générer le résumé pour le moment."
                }
            } catch (e: Exception) {
                _statusBanner.value = e.message ?: "Erreur lors du résumé."
            } finally {
                _isSummarizing.value = false
            }
        }
    }

    fun togglePinMessage(message: MessageEntity) {
        viewModelScope.launch {
            val pinned = repository.togglePinMessage(message)
            _statusBanner.value = if (pinned) {
                "Épinglé dans la mémoire permanente !"
            } else {
                "Message désépinglé."
            }
        }
    }

    fun deleteMessage(messageId: Long) {
        viewModelScope.launch { repository.deleteMessage(messageId) }
    }

    fun resetConversation(character: CharacterEntity) {
        viewModelScope.launch {
            repository.resetConversation(character)
            _statusBanner.value = "Conversation réinitialisée (les souvenirs permanents sont conservés)."
        }
    }

    fun updateActiveMode(characterId: Long, mode: ChatMode) {
        viewModelScope.launch {
            repository.updateActiveMode(characterId, mode.id)
            _statusBanner.value = "Mode changé : ${mode.emoji} ${mode.label}"
        }
    }

    fun updateRelationshipLevel(characterId: Long, level: Int) {
        viewModelScope.launch {
            repository.updateRelationshipLevel(characterId, level)
        }
    }

    fun addMemory(characterId: Long, type: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.addMemory(characterId, type, content)
            _statusBanner.value = "Souvenir ajouté à la mémoire permanente."
        }
    }

    fun updateMemory(memory: PermanentMemoryEntity, newContent: String, newType: String) {
        if (newContent.isBlank()) return
        viewModelScope.launch {
            repository.updateMemory(memory.copy(content = newContent.trim(), memoryType = newType))
        }
    }

    fun deleteMemory(memoryId: Long) {
        viewModelScope.launch { repository.deleteMemory(memoryId) }
    }

    fun saveSummary(characterId: Long, summaryText: String) {
        viewModelScope.launch {
            val count = repository.getMessagesOnce(characterId).size
            repository.upsertSummary(characterId, summaryText, count)
            _statusBanner.value = "Résumé de l'histoire enregistré."
        }
    }

    fun saveCharacter(character: CharacterEntity, onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.saveCharacter(character)
            _statusBanner.value = "Personnage « ${character.name} » sauvegardé !"
            onSaved(id)
        }
    }

    fun deleteCharacter(characterId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCharacter(characterId)
            onDeleted()
        }
    }

    fun saveApiConfig(provider: AiProvider, apiKey: String, modelName: String) {
        viewModelScope.launch {
            repository.updateApiConfig(provider, apiKey, modelName)
            _needsApiKey.value = false
            _statusBanner.value = "Configuration API enregistrée en local."
        }
    }

    fun testConnection(provider: AiProvider, apiKey: String, modelName: String) {
        viewModelScope.launch {
            _isTestingConnection.value = true
            _connectionTestState.value = null
            val testSettings = UserSettings(
                provider = provider,
                apiKey = apiKey,
                modelName = modelName.ifBlank { provider.defaultModel }
            )
            val result = aiService.testConnection(testSettings)
            _connectionTestState.value = result.fold(
                onSuccess = { msg -> "✓ $msg" },
                onFailure = { err -> "✕ ${err.message ?: "Échec de connexion"}" }
            )
            _isTestingConnection.value = false
        }
    }

    fun clearConnectionTestState() {
        _connectionTestState.value = null
    }

    fun savePersona(name: String, traits: String, backstory: String) {
        viewModelScope.launch {
            repository.updatePersona(name, traits, backstory)
            _statusBanner.value = "Persona utilisateur mis à jour."
        }
    }

    suspend fun exportBackupJson(): String = repository.exportAllDataAsJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            try {
                val count = repository.importAllDataFromJson(json)
                _statusBanner.value = "Import réussi : $count personnages et leurs souvenirs restaurés !"
            } catch (e: Exception) {
                _statusBanner.value = "Fichier JSON invalide : ${e.message}"
            }
        }
    }
}
