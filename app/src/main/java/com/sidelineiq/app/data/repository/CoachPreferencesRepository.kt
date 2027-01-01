package com.sidelineiq.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sidelineiq.app.core.model.GameTitle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.sidelineDataStore by preferencesDataStore(name = "sideline_iq_prefs")

class CoachPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_GAME = stringPreferencesKey("active_game_title")
        val DEFAULT_TV_ZOOM = floatPreferencesKey("default_tv_optical_zoom")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_helium_api_key")
        val AUTO_WAVE_OTA_ENABLED = booleanPreferencesKey("auto_wave_ota_enabled")

        // Clean-slate one-time purge flag so Wave 000 premade sample rows are cleared once on upgrade to Wave 001
        val WAVE1_PREMADE_DATA_PURGED = booleanPreferencesKey("wave1_premade_data_purged")

        // User-entered Madden 27 Franchise base cap space ($M)
        val MADDEN_BASE_CAP_MILLIONS = doublePreferencesKey("madden_base_cap_millions")

        // Wave 001 Improvements: Left/Right thumb mirroring, Rapid-Snap 64dp mode, Theater Dimming, & Tab Persistence
        val LEFT_HANDED_GRIP = booleanPreferencesKey("wave001_left_handed_grip")
        val RAPID_SNAP_64DP_MODE = booleanPreferencesKey("wave001_rapid_snap_64dp")
        val AUTO_THEATER_DIMMING = booleanPreferencesKey("wave001_auto_theater_dimming")
        val LAST_GAMEDAY_TAB = stringPreferencesKey("wave001_last_gameday_tab")
        val LAST_CFB_TAB = stringPreferencesKey("wave001_last_cfb_tab")
        val LAST_MADDEN_TAB = stringPreferencesKey("wave001_last_madden_tab")
    }

    val activeGameFlow: Flow<GameTitle> = context.sidelineDataStore.data.map { prefs ->
        val raw = prefs[Keys.ACTIVE_GAME]
        GameTitle.entries.firstOrNull { it.name == raw } ?: GameTitle.CFB_27
    }

    val preferredTvZoomFlow: Flow<Float> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_TV_ZOOM] ?: 5.0f
    }

    val geminiApiKeyFlow: Flow<String> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.GEMINI_API_KEY].orEmpty()
    }

    val autoWaveOtaEnabledFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.AUTO_WAVE_OTA_ENABLED] ?: true
    }

    val maddenBaseCapMillionsFlow: Flow<Double> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.MADDEN_BASE_CAP_MILLIONS] ?: 0.0
    }

    val leftHandedGripFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.LEFT_HANDED_GRIP] ?: false
    }

    val rapidSnap64DpModeFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.RAPID_SNAP_64DP_MODE] ?: false
    }

    val autoTheaterDimmingFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.AUTO_THEATER_DIMMING] ?: true
    }

    val lastGameDayTabFlow: Flow<String?> = context.sidelineDataStore.data.map { it[Keys.LAST_GAMEDAY_TAB] }
    val lastCfbTabFlow: Flow<String?> = context.sidelineDataStore.data.map { it[Keys.LAST_CFB_TAB] }
    val lastMaddenTabFlow: Flow<String?> = context.sidelineDataStore.data.map { it[Keys.LAST_MADDEN_TAB] }

    suspend fun shouldPurgeWave0PremadeDataOnce(): Boolean {
        val alreadyPurged = context.sidelineDataStore.data.first()[Keys.WAVE1_PREMADE_DATA_PURGED] ?: false
        return !alreadyPurged
    }

    suspend fun markWave0PremadeDataPurged() {
        context.sidelineDataStore.edit { prefs ->
            prefs[Keys.WAVE1_PREMADE_DATA_PURGED] = true
        }
    }

    suspend fun setActiveGame(gameTitle: GameTitle) {
        context.sidelineDataStore.edit { it[Keys.ACTIVE_GAME] = gameTitle.name }
    }

    suspend fun setPreferredTvZoom(zoomRatio: Float) {
        context.sidelineDataStore.edit { it[Keys.DEFAULT_TV_ZOOM] = zoomRatio }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.sidelineDataStore.edit { it[Keys.GEMINI_API_KEY] = apiKey.trim() }
    }

    suspend fun setAutoWaveOtaEnabled(enabled: Boolean) {
        context.sidelineDataStore.edit { it[Keys.AUTO_WAVE_OTA_ENABLED] = enabled }
    }

    suspend fun setMaddenBaseCapMillions(capMillions: Double) {
        context.sidelineDataStore.edit { it[Keys.MADDEN_BASE_CAP_MILLIONS] = capMillions }
    }

    suspend fun setLeftHandedGrip(leftHanded: Boolean) {
        context.sidelineDataStore.edit { it[Keys.LEFT_HANDED_GRIP] = leftHanded }
    }

    suspend fun setRapidSnap64DpMode(enabled: Boolean) {
        context.sidelineDataStore.edit { it[Keys.RAPID_SNAP_64DP_MODE] = enabled }
    }

    suspend fun setAutoTheaterDimming(enabled: Boolean) {
        context.sidelineDataStore.edit { it[Keys.AUTO_THEATER_DIMMING] = enabled }
    }

    suspend fun setLastGameDayTab(tabName: String) {
        context.sidelineDataStore.edit { it[Keys.LAST_GAMEDAY_TAB] = tabName }
    }

    suspend fun setLastCfbTab(tabName: String) {
        context.sidelineDataStore.edit { it[Keys.LAST_CFB_TAB] = tabName }
    }

    suspend fun setLastMaddenTab(tabName: String) {
        context.sidelineDataStore.edit { it[Keys.LAST_MADDEN_TAB] = tabName }
    }
}
