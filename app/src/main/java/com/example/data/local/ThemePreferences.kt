package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.example.data.model.AiProviderPriority
import com.example.data.model.AiSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "finance_preferences")

private fun buildConfigStringOrEmpty(fieldName: String): String =
    runCatching { BuildConfig::class.java.getField(fieldName).get(null) as? String }
        .getOrNull()
        ?.trim()
        .orEmpty()

class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")
    private val initializedKey = booleanPreferencesKey("demo_initialized")

    private val geminiApiKeyKey = stringPreferencesKey("ai_gemini_api_key")
    private val geminiModelsCsvKey = stringPreferencesKey("ai_gemini_models_csv")
    private val backupBaseUrlKey = stringPreferencesKey("ai_backup_base_url")
    private val backupApiKeyKey = stringPreferencesKey("ai_backup_api_key")
    private val backupModelKey = stringPreferencesKey("ai_backup_model")
    private val aiPriorityKey = stringPreferencesKey("ai_provider_priority")

    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val isDemoInitialized: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[initializedKey] ?: false
    }

    val aiSettings: Flow<AiSettings> = context.dataStore.data.map { prefs ->
        val defaultGeminiKey = buildConfigStringOrEmpty("GEMINI_API_KEY")
        val defaultBackupBaseUrl = buildConfigStringOrEmpty("BACKUP_API_BASE_URL")
            .ifEmpty { AiSettings.DEFAULT_BACKUP_BASE_URL }
        val defaultBackupKey = buildConfigStringOrEmpty("BACKUP_API_KEY")
        val defaultBackupModel = buildConfigStringOrEmpty("BACKUP_API_MODEL")
            .ifEmpty { AiSettings.DEFAULT_BACKUP_MODEL }

        AiSettings(
            geminiApiKey = prefs[geminiApiKeyKey]?.takeIf { it.isNotBlank() } ?: defaultGeminiKey,
            geminiModelsCsv = prefs[geminiModelsCsvKey] ?: AiSettings.DEFAULT_GEMINI_MODELS_CSV,
            backupBaseUrl = prefs[backupBaseUrlKey]?.takeIf { it.isNotBlank() } ?: defaultBackupBaseUrl,
            backupApiKey = prefs[backupApiKeyKey]?.takeIf { it.isNotBlank() } ?: defaultBackupKey,
            backupModel = prefs[backupModelKey]?.takeIf { it.isNotBlank() } ?: defaultBackupModel,
            priority = AiProviderPriority.fromKey(prefs[aiPriorityKey])
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun markDemoInitialized() {
        context.dataStore.edit { prefs ->
            prefs[initializedKey] = true
        }
    }

    suspend fun saveAiSettings(settings: AiSettings) {
        context.dataStore.edit { prefs ->
            prefs[geminiApiKeyKey] = settings.geminiApiKey.trim()
            prefs[geminiModelsCsvKey] = settings.geminiModelsCsv.trim().ifEmpty { AiSettings.DEFAULT_GEMINI_MODELS_CSV }
            prefs[backupBaseUrlKey] = settings.backupBaseUrl.trim()
            prefs[backupApiKeyKey] = settings.backupApiKey.trim()
            prefs[backupModelKey] = settings.backupModel.trim()
            prefs[aiPriorityKey] = settings.priority.key
        }
    }
}
