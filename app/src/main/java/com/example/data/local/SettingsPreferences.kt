package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiProvider
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "neolia_settings")

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val PROVIDER = stringPreferencesKey("ai_provider")
        val API_KEY = stringPreferencesKey("api_key")
        val MODEL_NAME = stringPreferencesKey("model_name")
        val PERSONA_NAME = stringPreferencesKey("persona_name")
        val PERSONA_TRAITS = stringPreferencesKey("persona_traits")
        val PERSONA_BACKSTORY = stringPreferencesKey("persona_backstory")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val provider = AiProvider.fromId(prefs[Keys.PROVIDER] ?: AiProvider.GOOGLE_AI_STUDIO.id)
        UserSettings(
            provider = provider,
            apiKey = prefs[Keys.API_KEY] ?: "",
            modelName = prefs[Keys.MODEL_NAME]?.takeIf { it.isNotBlank() } ?: provider.defaultModel,
            personaName = prefs[Keys.PERSONA_NAME]?.takeIf { it.isNotBlank() } ?: "Voyageur",
            personaTraits = prefs[Keys.PERSONA_TRAITS]
                ?: "Curieux, expressif, loyal et attentif aux détails.",
            personaBackstory = prefs[Keys.PERSONA_BACKSTORY] ?: ""
        )
    }

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun updateApiConfig(provider: AiProvider, apiKey: String, modelName: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROVIDER] = provider.id
            prefs[Keys.API_KEY] = apiKey.trim()
            prefs[Keys.MODEL_NAME] = modelName.trim().ifBlank { provider.defaultModel }
        }
    }

    suspend fun updatePersona(name: String, traits: String, backstory: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PERSONA_NAME] = name.trim().ifBlank { "Voyageur" }
            prefs[Keys.PERSONA_TRAITS] = traits.trim()
            prefs[Keys.PERSONA_BACKSTORY] = backstory.trim()
        }
    }

    suspend fun importAllSettings(settings: UserSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PROVIDER] = settings.provider.id
            prefs[Keys.API_KEY] = settings.apiKey
            prefs[Keys.MODEL_NAME] = settings.modelName
            prefs[Keys.PERSONA_NAME] = settings.personaName
            prefs[Keys.PERSONA_TRAITS] = settings.personaTraits
            prefs[Keys.PERSONA_BACKSTORY] = settings.personaBackstory
        }
    }
}
