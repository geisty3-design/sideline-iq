package com.sidelineiq.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sidelineiq.app.core.model.GameTitle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sidelineDataStore by preferencesDataStore(name = "sideline_iq_prefs")

class CoachPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_GAME = stringPreferencesKey("active_game_title")
        val DEFAULT_TV_ZOOM = floatPreferencesKey("default_tv_optical_zoom")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_helium_api_key")
        val AUTO_WAVE_OTA_ENABLED = booleanPreferencesKey("auto_wave_ota_enabled")
    }

    val activeGameFlow: Flow<GameTitle> = context.sidelineDataStore.data.map { prefs ->
        val raw = prefs[Keys.ACTIVE_GAME]
        GameTitle.entries.firstOrNull { it.name == raw } ?: GameTitle.CFB_27
    }

    val preferredTvZoomFlow: Flow<Float> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_TV_ZOOM] ?: 5.0f // Pixel 10 Pro XL 48 MP 5x optical telephoto default
    }

    val geminiApiKeyFlow: Flow<String> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.GEMINI_API_KEY].orEmpty()
    }

    /** Automatically checks GitHub Releases on launch and pre-downloads newer Wave APKs when true. */
    val autoWaveOtaEnabledFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.AUTO_WAVE_OTA_ENABLED] ?: true
    }

    suspend fun setActiveGame(gameTitle: GameTitle) {
        context.sidelineDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_GAME] = gameTitle.name
        }
    }

    suspend fun setPreferredTvZoom(zoomRatio: Float) {
        context.sidelineDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_TV_ZOOM] = zoomRatio
        }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.sidelineDataStore.edit { prefs ->
            prefs[Keys.GEMINI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setAutoWaveOtaEnabled(enabled: Boolean) {
        context.sidelineDataStore.edit { prefs ->
            prefs[Keys.AUTO_WAVE_OTA_ENABLED] = enabled
        }
    }
}
