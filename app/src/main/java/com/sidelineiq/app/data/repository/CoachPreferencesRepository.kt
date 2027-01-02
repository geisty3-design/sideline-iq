package com.sidelineiq.app.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sidelineiq.app.core.model.AcceleratedClockRunoff
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.WindVectorAxis
import com.sidelineiq.app.core.security.HardwareKeystoreApiKeyVault
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.sidelineDataStore by preferencesDataStore(name = "sideline_iq_prefs")

@Serializable
data class CoachPreferencesSnapshot(
    val activeGame: GameTitle = GameTitle.CFB_27,
    val preferredTvZoom: Float = 5.0f,
    val autoWaveOtaEnabled: Boolean = true,
    val maddenBaseCapMillions: Double = 0.0,
    val leftHandedGrip: Boolean = false,
    val rapidSnap64Dp: Boolean = false,
    val autoTheaterDimming: Boolean = true,
    val kickerKpw: Int = 90,
    val stadiumWindMph: Int = 0,
    val windAxis: WindVectorAxis = WindVectorAxis.HEAD_OR_TAIL,
    val isPostseasonRules: Boolean = false,
    val accelClockRunoff: AcceleratedClockRunoff = AcceleratedClockRunoff.OFF,
    val ltpoAdaptive120Hz: Boolean = true,
    val offlineWifiCloudReparseEnabled: Boolean = true,
    val googleSheetWorkbookUrl: String = "https://docs.google.com/spreadsheets/d/1vCyTJLC_o0TSHcE-Mrp7CRHXvUk3Zhz-onqA4t1GqR0/edit"
)

class CoachPreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_GAME = stringPreferencesKey("active_game_title")
        val DEFAULT_TV_ZOOM = floatPreferencesKey("default_tv_optical_zoom")
        // Legacy plaintext key — migrated & wiped into HardwareKeystoreApiKeyVault [W009.2]
        val LEGACY_PLAINTEXT_GEMINI_API_KEY = stringPreferencesKey("gemini_helium_api_key")
        val HAS_KEYSTORE_GEMINI_KEY = booleanPreferencesKey("wave009_has_keystore_gemini_key")
        val OFFLINE_WIFI_CLOUD_REPARSE = booleanPreferencesKey("wave009_offline_wifi_cloud_reparse")
        val AUTO_WAVE_OTA_ENABLED = booleanPreferencesKey("auto_wave_ota_enabled")

        // Clean-slate one-time purge flag so Wave 000 premade sample rows are cleared once on upgrade to Wave 001
        val WAVE1_PREMADE_DATA_PURGED = booleanPreferencesKey("wave1_premade_data_purged")

        // User-entered Madden 27 Franchise base cap space (in millions)
        val MADDEN_BASE_CAP_MILLIONS = doublePreferencesKey("madden_base_cap_millions")

        // Wave 001 Improvements: Left/Right thumb mirroring, Rapid-Snap 64dp mode, Theater Dimming, & Tab Persistence
        val LEFT_HANDED_GRIP = booleanPreferencesKey("wave001_left_handed_grip")
        val RAPID_SNAP_64DP_MODE = booleanPreferencesKey("wave001_rapid_snap_64dp")
        val AUTO_THEATER_DIMMING = booleanPreferencesKey("wave001_auto_theater_dimming")
        val LAST_GAMEDAY_TAB = stringPreferencesKey("wave001_last_gameday_tab")
        val LAST_CFB_TAB = stringPreferencesKey("wave001_last_cfb_tab")
        val LAST_MADDEN_TAB = stringPreferencesKey("wave001_last_madden_tab")
        val LAST_CAREER_TAB = stringPreferencesKey("career_vault_last_tab")
        val GOOGLE_SHEET_WORKBOOK_URL = stringPreferencesKey("master_google_sheet_workbook_url")

        // Wave 002 Improvements: Kicker KPW (70..99), Wind (-20..+20 mph + axis), Postseason OT rules
        val KICKER_KPW = intPreferencesKey("wave002_kicker_kpw")
        val STADIUM_WIND_MPH = intPreferencesKey("wave002_stadium_wind_mph")
        val STADIUM_WIND_AXIS = stringPreferencesKey("wave002_stadium_wind_axis")
        val POSTSEASON_OT_RULES = booleanPreferencesKey("wave002_postseason_ot_rules")

        // Wave 003 Improvements: Accelerated Clock Runoff (10s / 15s / 20s / Off)
        val ACCEL_CLOCK_RUNOFF = stringPreferencesKey("wave003_accel_clock_runoff")

        // Wave 005 [MAJOR UPGRADE #01]: LTPO 10Hz Idle / 120Hz Thumb Adaptive Frame Pacing
        val LTPO_ADAPTIVE_120HZ = booleanPreferencesKey("wave005_ltpo_adaptive_10_120hz")

        // Apple Sports / ESPN Clean Light vs Sleeper Midnight Slate Theme + Custom Team Color Override
        val LIGHT_SPORTS_THEME = booleanPreferencesKey("sports_clean_light_theme")
        val CUSTOM_TEAM_COLOR_HEX = longPreferencesKey("custom_team_color_hex")
    }

    // [W004.4] distinctUntilChanged() guards on every preference pipeline prevent redundant Top 40% HUD recompositions
    val activeGameFlow: Flow<GameTitle> = context.sidelineDataStore.data.map { prefs ->
        val raw = prefs[Keys.ACTIVE_GAME]
        GameTitle.entries.firstOrNull { it.name == raw } ?: GameTitle.CFB_27
    }.distinctUntilChanged()

    val preferredTvZoomFlow: Flow<Float> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_TV_ZOOM] ?: 5.0f
    }.distinctUntilChanged()

    // [W009.2] Decrypts optional API key exclusively from Android Keystore AES-256-GCM Vault
    val geminiApiKeyFlow: Flow<String> = context.sidelineDataStore.data.map { prefs ->
        val legacyPlain = prefs[Keys.LEGACY_PLAINTEXT_GEMINI_API_KEY].orEmpty()
        if (legacyPlain.isNotBlank()) {
            HardwareKeystoreApiKeyVault.saveApiKey(context, legacyPlain)
        }
        HardwareKeystoreApiKeyVault.readApiKey(context)
    }.distinctUntilChanged()

    val hasKeystoreGeminiKeyFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        (prefs[Keys.HAS_KEYSTORE_GEMINI_KEY] ?: false) || HardwareKeystoreApiKeyVault.hasConfiguredKey(context)
    }.distinctUntilChanged()

    val offlineWifiCloudReparseFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.OFFLINE_WIFI_CLOUD_REPARSE] ?: true
    }.distinctUntilChanged()

    val autoWaveOtaEnabledFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.AUTO_WAVE_OTA_ENABLED] ?: true
    }.distinctUntilChanged()

    val maddenBaseCapMillionsFlow: Flow<Double> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.MADDEN_BASE_CAP_MILLIONS] ?: 0.0
    }.distinctUntilChanged()

    val leftHandedGripFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.LEFT_HANDED_GRIP] ?: false
    }.distinctUntilChanged()

    val rapidSnap64DpModeFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.RAPID_SNAP_64DP_MODE] ?: false
    }.distinctUntilChanged()

    val autoTheaterDimmingFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.AUTO_THEATER_DIMMING] ?: true
    }.distinctUntilChanged()

    val kickerKpwFlow: Flow<Int> = context.sidelineDataStore.data.map { prefs ->
        (prefs[Keys.KICKER_KPW] ?: 90).coerceIn(70, 99)
    }.distinctUntilChanged()

    val stadiumWindMphFlow: Flow<Int> = context.sidelineDataStore.data.map { prefs ->
        (prefs[Keys.STADIUM_WIND_MPH] ?: 0).coerceIn(-20, 20)
    }.distinctUntilChanged()

    val windAxisFlow: Flow<WindVectorAxis> = context.sidelineDataStore.data.map { prefs ->
        val raw = prefs[Keys.STADIUM_WIND_AXIS]
        WindVectorAxis.entries.firstOrNull { it.name == raw } ?: WindVectorAxis.HEAD_OR_TAIL
    }.distinctUntilChanged()

    val isPostseasonRulesFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.POSTSEASON_OT_RULES] ?: false
    }.distinctUntilChanged()

    val accelClockRunoffFlow: Flow<AcceleratedClockRunoff> = context.sidelineDataStore.data.map { prefs ->
        val raw = prefs[Keys.ACCEL_CLOCK_RUNOFF]
        AcceleratedClockRunoff.entries.firstOrNull { it.name == raw } ?: AcceleratedClockRunoff.OFF
    }.distinctUntilChanged()

    val ltpoAdaptive120HzFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.LTPO_ADAPTIVE_120HZ] ?: true
    }.distinctUntilChanged()

    val lastGameDayTabFlow: Flow<String?> = context.sidelineDataStore.data.map { it[Keys.LAST_GAMEDAY_TAB] }.distinctUntilChanged()
    val lastCfbTabFlow: Flow<String?> = context.sidelineDataStore.data.map { it[Keys.LAST_CFB_TAB] }.distinctUntilChanged()
    val lastMaddenTabFlow: Flow<String?> = context.sidelineDataStore.data.map { it[Keys.LAST_MADDEN_TAB] }.distinctUntilChanged()
    val lastCareerTabFlow: Flow<String?> = context.sidelineDataStore.data.map { it[Keys.LAST_CAREER_TAB] }.distinctUntilChanged()

    val googleSheetWorkbookUrlFlow: Flow<String> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.GOOGLE_SHEET_WORKBOOK_URL]
            ?.takeIf { it.isNotBlank() }
            ?: "https://docs.google.com/spreadsheets/d/1vCyTJLC_o0TSHcE-Mrp7CRHXvUk3Zhz-onqA4t1GqR0/edit"
    }.distinctUntilChanged()

    suspend fun exportSnapshot(): CoachPreferencesSnapshot {
        val prefs = context.sidelineDataStore.data.first()
        return CoachPreferencesSnapshot(
            activeGame = GameTitle.entries.firstOrNull { it.name == prefs[Keys.ACTIVE_GAME] } ?: GameTitle.CFB_27,
            preferredTvZoom = prefs[Keys.DEFAULT_TV_ZOOM] ?: 5.0f,
            autoWaveOtaEnabled = prefs[Keys.AUTO_WAVE_OTA_ENABLED] ?: true,
            maddenBaseCapMillions = prefs[Keys.MADDEN_BASE_CAP_MILLIONS] ?: 0.0,
            leftHandedGrip = prefs[Keys.LEFT_HANDED_GRIP] ?: false,
            rapidSnap64Dp = prefs[Keys.RAPID_SNAP_64DP_MODE] ?: false,
            autoTheaterDimming = prefs[Keys.AUTO_THEATER_DIMMING] ?: true,
            kickerKpw = (prefs[Keys.KICKER_KPW] ?: 90).coerceIn(70, 99),
            stadiumWindMph = (prefs[Keys.STADIUM_WIND_MPH] ?: 0).coerceIn(-20, 20),
            windAxis = WindVectorAxis.entries.firstOrNull { it.name == prefs[Keys.STADIUM_WIND_AXIS] } ?: WindVectorAxis.HEAD_OR_TAIL,
            isPostseasonRules = prefs[Keys.POSTSEASON_OT_RULES] ?: false,
            accelClockRunoff = AcceleratedClockRunoff.entries.firstOrNull { it.name == prefs[Keys.ACCEL_CLOCK_RUNOFF] } ?: AcceleratedClockRunoff.OFF,
            ltpoAdaptive120Hz = prefs[Keys.LTPO_ADAPTIVE_120HZ] ?: true,
            offlineWifiCloudReparseEnabled = prefs[Keys.OFFLINE_WIFI_CLOUD_REPARSE] ?: true,
            googleSheetWorkbookUrl = prefs[Keys.GOOGLE_SHEET_WORKBOOK_URL]
                ?.takeIf { it.isNotBlank() }
                ?: "https://docs.google.com/spreadsheets/d/1vCyTJLC_o0TSHcE-Mrp7CRHXvUk3Zhz-onqA4t1GqR0/edit"
        )
    }

    suspend fun restoreSnapshot(snapshot: CoachPreferencesSnapshot) {
        context.sidelineDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_GAME] = snapshot.activeGame.name
            prefs[Keys.DEFAULT_TV_ZOOM] = snapshot.preferredTvZoom
            prefs[Keys.AUTO_WAVE_OTA_ENABLED] = snapshot.autoWaveOtaEnabled
            prefs[Keys.MADDEN_BASE_CAP_MILLIONS] = snapshot.maddenBaseCapMillions
            prefs[Keys.LEFT_HANDED_GRIP] = snapshot.leftHandedGrip
            prefs[Keys.RAPID_SNAP_64DP_MODE] = snapshot.rapidSnap64Dp
            prefs[Keys.AUTO_THEATER_DIMMING] = snapshot.autoTheaterDimming
            prefs[Keys.KICKER_KPW] = snapshot.kickerKpw.coerceIn(70, 99)
            prefs[Keys.STADIUM_WIND_MPH] = snapshot.stadiumWindMph.coerceIn(-20, 20)
            prefs[Keys.STADIUM_WIND_AXIS] = snapshot.windAxis.name
            prefs[Keys.POSTSEASON_OT_RULES] = snapshot.isPostseasonRules
            prefs[Keys.ACCEL_CLOCK_RUNOFF] = snapshot.accelClockRunoff.name
            prefs[Keys.LTPO_ADAPTIVE_120HZ] = snapshot.ltpoAdaptive120Hz
            prefs[Keys.OFFLINE_WIFI_CLOUD_REPARSE] = snapshot.offlineWifiCloudReparseEnabled
            prefs[Keys.GOOGLE_SHEET_WORKBOOK_URL] = snapshot.googleSheetWorkbookUrl
            prefs[Keys.WAVE1_PREMADE_DATA_PURGED] = true
        }
    }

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

    /**
     * [W009.2] Stores optional `gemini-helium` API key exclusively in hardware-backed Android Keystore
     * AES-256-GCM vault and purges any legacy plaintext DataStore entry.
     */
    suspend fun setGeminiApiKey(apiKey: String) {
        val trimmed = apiKey.trim()
        HardwareKeystoreApiKeyVault.saveApiKey(context, trimmed)
        context.sidelineDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_PLAINTEXT_GEMINI_API_KEY)
            prefs[Keys.HAS_KEYSTORE_GEMINI_KEY] = trimmed.isNotBlank()
        }
    }

    suspend fun setOfflineWifiCloudReparse(enabled: Boolean) {
        context.sidelineDataStore.edit { it[Keys.OFFLINE_WIFI_CLOUD_REPARSE] = enabled }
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

    suspend fun setKickerKpw(kpw: Int) {
        context.sidelineDataStore.edit { it[Keys.KICKER_KPW] = kpw.coerceIn(70, 99) }
    }

    suspend fun setStadiumWindMph(windMph: Int) {
        context.sidelineDataStore.edit { it[Keys.STADIUM_WIND_MPH] = windMph.coerceIn(-20, 20) }
    }

    suspend fun setWindAxis(axis: WindVectorAxis) {
        context.sidelineDataStore.edit { it[Keys.STADIUM_WIND_AXIS] = axis.name }
    }

    suspend fun setPostseasonRules(isPostseason: Boolean) {
        context.sidelineDataStore.edit { it[Keys.POSTSEASON_OT_RULES] = isPostseason }
    }

    suspend fun setAccelClockRunoff(runoff: AcceleratedClockRunoff) {
        context.sidelineDataStore.edit { it[Keys.ACCEL_CLOCK_RUNOFF] = runoff.name }
    }

    suspend fun setLtpoAdaptive120Hz(enabled: Boolean) {
        context.sidelineDataStore.edit { it[Keys.LTPO_ADAPTIVE_120HZ] = enabled }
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

    suspend fun setLastCareerTab(tabName: String) {
        context.sidelineDataStore.edit { it[Keys.LAST_CAREER_TAB] = tabName }
    }

    val lightSportsThemeFlow: Flow<Boolean> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.LIGHT_SPORTS_THEME] ?: true
    }.distinctUntilChanged()

    val customTeamColorHexFlow: Flow<Long> = context.sidelineDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_TEAM_COLOR_HEX] ?: 0L
    }.distinctUntilChanged()

    suspend fun setLightSportsTheme(isLight: Boolean) {
        context.sidelineDataStore.edit { it[Keys.LIGHT_SPORTS_THEME] = isLight }
    }

    suspend fun setCustomTeamColorHex(hex: Long) {
        context.sidelineDataStore.edit { it[Keys.CUSTOM_TEAM_COLOR_HEX] = hex }
    }

    suspend fun setGoogleSheetWorkbookUrl(url: String) {
        context.sidelineDataStore.edit { it[Keys.GOOGLE_SHEET_WORKBOOK_URL] = url.trim() }
    }
}
