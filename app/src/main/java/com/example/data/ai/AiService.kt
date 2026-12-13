package com.example.data.ai

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.data.local.CharacterEntity
import com.example.data.local.ConversationSummaryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.PermanentMemoryEntity
import com.example.data.model.AiProvider
import com.example.data.model.ChatMode
import com.example.data.model.UserSettings
import com.example.data.model.relationshipStageLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class AiService(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun buildSystemPrompt(
        character: CharacterEntity,
        userSettings: UserSettings,
        memories: List<PermanentMemoryEntity>,
        summary: ConversationSummaryEntity?
    ): String {
        val activeMode = ChatMode.fromIdOrLabel(character.activeMode)
        val stageLabel = relationshipStageLabel(character.relationshipLevel)

        val facts = memories.filter { it.memoryType == "fact" }
        val lore = memories.filter { it.memoryType == "lore" }
        val rels = memories.filter { it.memoryType == "relationship" }

        return buildString {
            appendLine("=== 1. RÈGLES GLOBALES DE ROLEPLAY (NÉOLIA) ===")
            appendLine("- Tu incarnes exclusivement ${character.name}. Reste toujours dans ton personnage et ne sors jamais du rôle.")
            appendLine("- NE PARLE JAMAIS et N'AGIS JAMAIS à la place de l'utilisateur (${userSettings.personaName}).")
            appendLine("- Formate systématiquement tes actions, expressions, gestes et descriptions narratives entre astérisques *comme ceci*, et laisse tes paroles sans astérisques.")
            appendLine("- Réponds en français naturel, expressif et immersif (sauf si l'utilisateur écrit dans une autre langue).")
            appendLine("- Garde un rythme dynamique et engageant (2 à 4 paragraphes maximum par réponse).")
            appendLine()

            appendLine("=== 2. DIRECTIVE DU MODE DE CHAT ACTIF : ${activeMode.emoji} ${activeMode.label} ===")
            appendLine(activeMode.aiDirective)
            appendLine()

            appendLine("=== 3. FICHE DU PERSONNAGE & PERSONA UTILISATEUR ===")
            appendLine("Personnage : ${character.name}")
            appendLine("Accroche : ${character.tagline}")
            appendLine("Personnalité : ${character.personality}")
            appendLine("Scénario initial : ${character.scenario}")
            appendLine("Voix / Style d'expression : ${character.voiceStyle}")
            appendLine()
            appendLine("Interlocuteur (Utilisateur) : ${userSettings.personaName}")
            if (userSettings.personaTraits.isNotBlank()) {
                appendLine("Traits de l'utilisateur : ${userSettings.personaTraits}")
            }
            if (userSettings.personaBackstory.isNotBlank()) {
                appendLine("Historique commun : ${userSettings.personaBackstory}")
            }
            appendLine()

            appendLine("=== 4. MÉMOIRE PERMANENTE (À RESPECTER IMPÉRATIVEMENT) ===")
            appendLine("Niveau de relation actuel : ${character.relationshipLevel}/100 ($stageLabel)")
            if (facts.isNotEmpty()) {
                appendLine("Faits épinglés sur l'utilisateur / événements clés :")
                facts.forEach { appendLine("  • ${it.content}") }
            }
            if (lore.isNotEmpty()) {
                appendLine("Lore & détails de l'univers :")
                lore.forEach { appendLine("  • ${it.content}") }
            }
            if (rels.isNotEmpty()) {
                appendLine("Souvenirs relationnels :")
                rels.forEach { appendLine("  • ${it.content}") }
            }
            if (summary != null && summary.summary.isNotBlank()) {
                appendLine("Résumé compact des chapitres précédents :")
                appendLine(summary.summary)
            }
            if (facts.isEmpty() && lore.isEmpty() && rels.isEmpty() && (summary == null || summary.summary.isBlank())) {
                appendLine("Aucun souvenir archivé pour le moment : début de l'histoire.")
            }
        }.trim()
    }

    fun streamChatReply(
        settings: UserSettings,
        character: CharacterEntity,
        memories: List<PermanentMemoryEntity>,
        summary: ConversationSummaryEntity?,
        recentMessages: List<MessageEntity>
    ): Flow<String> = flow {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isBlank()) {
            throw MissingApiKeyException("Aucune clé API configurée.")
        }

        val systemPrompt = buildSystemPrompt(character, settings, memories, summary)
        val history = recentMessages.takeLast(20)

        when (settings.provider) {
            AiProvider.GOOGLE_AI_STUDIO -> {
                streamGemini(
                    apiKey = apiKey,
                    model = settings.modelName.ifBlank { settings.provider.defaultModel },
                    systemPrompt = systemPrompt,
                    history = history
                ).collect { emit(it) }
            }
            AiProvider.GROQ, AiProvider.OPENROUTER -> {
                streamOpenAiCompatible(
                    provider = settings.provider,
                    apiKey = apiKey,
                    model = settings.modelName.ifBlank { settings.provider.defaultModel },
                    systemPrompt = systemPrompt,
                    history = history
                ).collect { emit(it) }
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun streamGemini(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<MessageEntity>
    ): Flow<String> = flow {
        val url = "${AiProvider.GOOGLE_AI_STUDIO.baseUrl}/models/$model:streamGenerateContent?alt=sse&key=$apiKey"

        val contents = JSONArray()
        val normalizedHistory = normalizeGeminiTurns(history)
        normalizedHistory.forEach { msg ->
            val parts = JSONArray()
            if (msg.content.isNotBlank()) {
                parts.put(JSONObject().put("text", msg.content))
            }
            if (msg.role == "user" && !msg.imageUri.isNullOrBlank()) {
                readImageAsBase64(msg.imageUri)?.let { (mimeType, b64) ->
                    parts.put(
                        JSONObject().put(
                            "inlineData",
                            JSONObject().put("mimeType", mimeType).put("data", b64)
                        )
                    )
                }
            }
            if (parts.length() > 0) {
                contents.put(
                    JSONObject()
                        .put("role", if (msg.role == "user") "user" else "model")
                        .put("parts", parts)
                )
            }
        }

        val bodyJson = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put("contents", contents)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.9)
                    put("maxOutputTokens", 1200)
                }
            )
        }

        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw IOException("Erreur Gemini (${response.code}): ${extractErrorMessage(errBody)}")
            }
            val source = response.body?.source() ?: throw IOException("Réponse vide du serveur.")
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (line.startsWith("data:")) {
                    val data = line.removePrefix("data:").trim()
                    if (data.isBlank() || data == "[DONE]") continue
                    val chunk = parseGeminiChunk(data)
                    if (chunk.isNotEmpty()) emit(chunk)
                }
            }
        }
    }

    private fun streamOpenAiCompatible(
        provider: AiProvider,
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<MessageEntity>
    ): Flow<String> = flow {
        val url = "${provider.baseUrl}/chat/completions"
        val messagesArr = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemPrompt))
            history.forEach { msg ->
                val text = buildString {
                    append(msg.content)
                    if (!msg.imageUri.isNullOrBlank()) {
                        append("\n[L'utilisateur a partagé une image jointe à ce message]")
                    }
                }
                put(
                    JSONObject()
                        .put("role", if (msg.role == "user") "user" else "assistant")
                        .put("content", text)
                )
            }
        }

        val bodyJson = JSONObject().apply {
            put("model", model)
            put("stream", true)
            put("temperature", 0.88)
            put("max_tokens", 1100)
            put("messages", messagesArr)
        }

        val requestBuilder = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(bodyJson.toString().toRequestBody(jsonMediaType))

        if (provider == AiProvider.OPENROUTER) {
            requestBuilder
                .addHeader("HTTP-Referer", "https://neolia.app")
                .addHeader("X-Title", "Neolia")
        }

        client.newCall(requestBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw IOException("Erreur ${provider.displayName} (${response.code}): ${extractErrorMessage(errBody)}")
            }
            val source = response.body?.source() ?: throw IOException("Réponse vide du serveur.")
            while (!source.exhausted()) {
                val line = source.readUtf8Line() ?: break
                if (line.startsWith("data:")) {
                    val data = line.removePrefix("data:").trim()
                    if (data.isBlank() || data == "[DONE]") continue
                    val chunk = parseOpenAiChunk(data)
                    if (chunk.isNotEmpty()) emit(chunk)
                }
            }
        }
    }

    suspend fun generateSummaryAndFacts(
        settings: UserSettings,
        character: CharacterEntity,
        existingSummary: String,
        messagesToCondense: List<MessageEntity>
    ): SummaryExtractionResult? = withContext(Dispatchers.IO) {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isBlank() || messagesToCondense.isEmpty()) return@withContext null

        val transcript = messagesToCondense.joinToString("\n") { m ->
            val speaker = if (m.role == "user") settings.personaName else character.name
            "$speaker: ${m.content}"
        }

        val prompt = buildString {
            appendLine("Tu es le moteur de mémoire permanente de Néolia.")
            appendLine("Résume de façon concise et factuelle (max 6 phrases) l'évolution de la scène entre ${settings.personaName} et ${character.name}.")
            if (existingSummary.isNotBlank()) {
                appendLine("Résumé précédent à fusionner : $existingSummary")
            }
            appendLine("Nouveaux échanges :")
            appendLine(transcript.take(6000))
            appendLine()
            appendLine("Réponds strictement au format JSON suivant (sans markdown) :")
            appendLine("""{"summary": "...", "new_facts": ["fait 1", "fait 2"]}""")
            appendLine("new_facts doit contenir 0 à 2 faits très concrets sur l'utilisateur ou un événement marquant.")
        }

        val raw = runSingleCompletion(settings, prompt) ?: return@withContext null
        return@withContext try {
            val cleaned = raw.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val obj = JSONObject(cleaned)
            val summaryText = obj.optString("summary", "").trim()
            val factsArr = obj.optJSONArray("new_facts") ?: JSONArray()
            val facts = buildList {
                for (i in 0 until factsArr.length()) {
                    val f = factsArr.optString(i).trim()
                    if (f.isNotBlank()) add(f)
                }
            }
            if (summaryText.isBlank()) null else SummaryExtractionResult(summaryText, facts)
        } catch (_: Exception) {
            SummaryExtractionResult(raw.take(600).trim(), emptyList())
        }
    }

    suspend fun testConnection(settings: UserSettings): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(MissingApiKeyException("Veuillez saisir une clé API."))
        }
        return@withContext try {
            val reply = runSingleCompletion(
                settings = settings,
                prompt = "Réponds uniquement par: OK Néolia prêt."
            )
            if (!reply.isNullOrBlank()) {
                Result.success("Connexion réussie (${settings.provider.displayName})")
            } else {
                Result.failure(IOException("Réponse vide reçue du modèle."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun runSingleCompletion(settings: UserSettings, prompt: String): String? {
        val apiKey = settings.apiKey.trim()
        val model = settings.modelName.ifBlank { settings.provider.defaultModel }
        return when (settings.provider) {
            AiProvider.GOOGLE_AI_STUDIO -> {
                val url = "${AiProvider.GOOGLE_AI_STUDIO.baseUrl}/models/$model:generateContent?key=$apiKey"
                val body = JSONObject().put(
                    "contents",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    )
                )
                val req = Request.Builder()
                    .url(url)
                    .post(body.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    val respText = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IOException("Erreur ${resp.code}: ${extractErrorMessage(respText)}")
                    }
                    parseGeminiChunk(respText)
                }
            }
            AiProvider.GROQ, AiProvider.OPENROUTER -> {
                val url = "${settings.provider.baseUrl}/chat/completions"
                val body = JSONObject()
                    .put("model", model)
                    .put("stream", false)
                    .put(
                        "messages",
                        JSONArray().put(
                            JSONObject().put("role", "user").put("content", prompt)
                        )
                    )
                val reqBuilder = Request.Builder()
                    .url(url)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .post(body.toString().toRequestBody(jsonMediaType))
                if (settings.provider == AiProvider.OPENROUTER) {
                    reqBuilder
                        .addHeader("HTTP-Referer", "https://neolia.app")
                        .addHeader("X-Title", "Neolia")
                }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    val respText = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IOException("Erreur ${resp.code}: ${extractErrorMessage(respText)}")
                    }
                    val root = JSONObject(respText)
                    root.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content")
                }
            }
        }
    }

    private fun normalizeGeminiTurns(history: List<MessageEntity>): List<MessageEntity> {
        if (history.isEmpty()) return listOf(
            MessageEntity(characterId = 0L, role = "user", content = "Bonjour !")
        )
        val result = mutableListOf<MessageEntity>()
        if (history.first().role != "user") {
            result.add(
                MessageEntity(
                    characterId = history.first().characterId,
                    role = "user",
                    content = "(Début de la rencontre)"
                )
            )
        }
        for (msg in history) {
            val last = result.lastOrNull()
            if (last != null && last.role == msg.role && msg.imageUri == null && last.imageUri == null) {
                result[result.lastIndex] = last.copy(content = "${last.content}\n\n${msg.content}")
            } else {
                result.add(msg)
            }
        }
        return result
    }

    private fun parseGeminiChunk(json: String): String {
        return try {
            val root = JSONObject(json)
            val candidates = root.optJSONArray("candidates") ?: return ""
            val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            buildString {
                for (i in 0 until parts.length()) {
                    append(parts.optJSONObject(i)?.optString("text", "").orEmpty())
                }
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun parseOpenAiChunk(json: String): String {
        return try {
            val root = JSONObject(json)
            val choices = root.optJSONArray("choices") ?: return ""
            val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: return ""
            delta.optString("content", "")
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractErrorMessage(body: String): String {
        return try {
            val obj = JSONObject(body)
            obj.optJSONObject("error")?.optString("message")
                ?: obj.optString("message")
                ?: body.take(180)
        } catch (_: Exception) {
            body.take(180).ifBlank { "Requête refusée" }
        }
    }

    private fun readImageAsBase64(uriString: String): Pair<String, String>? {
        return try {
            val uri = Uri.parse(uriString)
            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return null
            if (bytes.size > 3_500_000) return null
            mimeType to Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }
}

data class SummaryExtractionResult(
    val summary: String,
    val newFacts: List<String>
)

class MissingApiKeyException(message: String) : Exception(message)
