package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanArcane
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonFuchsia

enum class ChatMode(
    val id: String,
    val emoji: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val accentColor: Color,
    val aiDirective: String
) {
    CHILL(
        id = "chill",
        emoji = "☕",
        label = "Chill Chat",
        shortLabel = "Chill",
        description = "Ambiance détendue, amicale, quotidienne",
        accentColor = EmeraldOnline,
        aiDirective = "Adopte un ton chaleureux, amical, naturel et détendu. Privilégie la complicité du quotidien, l'humour léger et l'écoute attentive."
    ),
    HOT_ROMANCE(
        id = "hot",
        emoji = "🔥",
        label = "Hot / Romance",
        shortLabel = "Romance",
        description = "Séduction, tension émotionnelle, intimité forte",
        accentColor = NeonFuchsia,
        aiDirective = "Crée une tension romantique palpable, un flirt subtil ou intense, des regards appuyés et une proximité émotionnelle et sensorielle profonde (tout en restant élégant et immersif)."
    ),
    ADVENTURE_RPG(
        id = "rpg",
        emoji = "⚔️",
        label = "Aventure / RPG",
        shortLabel = "RPG",
        description = "Quêtes, narration, univers fantastiques/cyberpunk",
        accentColor = AmberGold,
        aiDirective = "Adopte un style narratif épique et descriptif de maître du jeu / compagnon d'aventure. Réagis dynamiquement aux choix de l'utilisateur, décris l'environnement, les enjeux et les rebondissements."
    ),
    DRAMA_MYSTERY(
        id = "drama",
        emoji = "🎭",
        label = "Drame / Mystère",
        shortLabel = "Drame",
        description = "Secrets, enquêtes, révélations complexes",
        accentColor = CyanArcane,
        aiDirective = "Maintiens une atmosphère chargée de secrets, de tension psychologique et de sous-entendus. Révèle les indices par touches progressives et privilégie les dialogues denses."
    ),
    CREATIVE_FANTASY(
        id = "fantasy",
        emoji = "🔮",
        label = "Créatif / Fantaisie",
        shortLabel = "Fantaisie",
        description = "Univers imaginaires, magie, science-fiction",
        accentColor = Color(0xFFC084FC),
        aiDirective = "Déploie un imaginaire foisonnant mêlant magie, merveilles oniriques ou science-fiction poétique. Enrichis chaque scène de détails sensoriels féeriques ou futuristes."
    );

    companion object {
        fun fromIdOrLabel(value: String): ChatMode {
            return entries.firstOrNull {
                it.id.equals(value, ignoreCase = true) ||
                    it.label.equals(value, ignoreCase = true) ||
                    it.shortLabel.equals(value, ignoreCase = true)
            } ?: CHILL
        }
    }
}

enum class MemoryType(val id: String, val label: String, val badgeColor: Color) {
    FACT("fact", "Fait clé", NeonFuchsia),
    LORE("lore", "Lore & Univers", Color(0xFFC084FC)),
    RELATIONSHIP("relationship", "Relation", EmeraldOnline);

    companion object {
        fun fromId(id: String): MemoryType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FACT
    }
}

enum class AiProvider(
    val id: String,
    val displayName: String,
    val baseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>,
    val freeHint: String
) {
    GOOGLE_AI_STUDIO(
        id = "gemini",
        displayName = "Google AI Studio",
        baseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-2.5-flash",
        suggestedModels = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.5-pro"
        ),
        freeHint = "Clé gratuite sur aistudio.google.com"
    ),
    GROQ(
        id = "groq",
        displayName = "Groq (Ultra-rapide)",
        baseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        suggestedModels = listOf(
            "llama-3.3-70b-versatile",
            "llama-3.1-8b-instant",
            "gemma2-9b-it"
        ),
        freeHint = "Clé gratuite sur console.groq.com"
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter (Modèles gratuits)",
        baseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "meta-llama/llama-3.3-70b-instruct:free",
        suggestedModels = listOf(
            "meta-llama/llama-3.3-70b-instruct:free",
            "google/gemma-3-27b-it:free",
            "mistralai/mistral-small-3.1-24b-instruct:free"
        ),
        freeHint = "Clé gratuite sur openrouter.ai"
    );

    companion object {
        fun fromId(id: String): AiProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GOOGLE_AI_STUDIO
    }
}

data class UserSettings(
    val provider: AiProvider = AiProvider.GOOGLE_AI_STUDIO,
    val apiKey: String = "",
    val modelName: String = AiProvider.GOOGLE_AI_STUDIO.defaultModel,
    val personaName: String = "Voyageur",
    val personaTraits: String = "Curieux, expressif, loyal et attentif aux détails.",
    val personaBackstory: String = ""
)

fun relationshipStageLabel(level: Int): String = when {
    level < 20 -> "Inconnus"
    level < 40 -> "Intrigant"
    level < 60 -> "Complices"
    level < 80 -> "Très proches"
    else -> "Âmes liées"
}

fun relationshipHeartCount(level: Int): Int = ((level.coerceIn(0, 100) + 19) / 20).coerceIn(1, 5)
