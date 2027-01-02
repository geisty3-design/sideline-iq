package com.sidelineiq.app.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.room.withTransaction
import com.sidelineiq.app.BuildConfig
import com.sidelineiq.app.data.local.SidelineIqDatabase
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.CustomSpreadsheetRowEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.local.entity.OcrCaptureAuditEntity
import com.sidelineiq.app.data.local.entity.OpponentDefensivePresetEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.data.local.entity.WebhookSyncCursorEntity
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.CoachPreferencesSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Serializable
data class SidelineFullBackupPayload(
    val backupFormatVersion: Int = 3,
    val roomDatabaseVersion: Int = 6,
    val exportedFromWave: Int = BuildConfig.CURRENT_WAVE,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val preferences: CoachPreferencesSnapshot = CoachPreferencesSnapshot(),
    val programs: List<CoachProgramEntity> = emptyList(),
    val gameSessions: List<GameSessionEntity> = emptyList(),
    val playCallLogs: List<PlayCallLogEntity> = emptyList(),
    val playbookCounters: List<PlaybookCounterNoteEntity> = emptyList(),
    val opponentDefensivePresets: List<OpponentDefensivePresetEntity> = emptyList(),
    val dynastyBudgets: List<DynastyBudgetEntity> = emptyList(),
    val nilValuations: List<NilValuationEntity> = emptyList(),
    val cfbRecruits: List<CfbRecruitEntity> = emptyList(),
    val maddenContracts: List<MaddenPlayerContractEntity> = emptyList(),
    val maddenDraftProspects: List<MaddenDraftProspectEntity> = emptyList(),
    val webhookCursors: List<WebhookSyncCursorEntity> = emptyList(),
    val ocrAudits: List<OcrCaptureAuditEntity> = emptyList(),
    val gamingCampaigns: List<GamingCampaignEntity> = emptyList(),
    val dynastySeasonRecords: List<DynastySeasonRecordEntity> = emptyList(),
    val playerStatLines: List<PlayerStatLineEntity> = emptyList(),
    val customSpreadsheetRows: List<CustomSpreadsheetRowEntity> = emptyList()
)

/**
 * Full 16-table Room database + DataStore JSON backup/restore + CSV Spreadsheet document intents
 * via Android 18 ACTION_CREATE_DOCUMENT / ACTION_OPEN_DOCUMENT with explicit URI permission grant flags.
 */
class SidelineDatabaseBackupManager(
    private val context: Context,
    private val database: SidelineIqDatabase,
    private val prefsRepo: CoachPreferencesRepository
) {
    companion object {
        val backupJsonCodec = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun defaultBackupFileName(nowMs: Long = System.currentTimeMillis()): String {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(nowMs))
            return "sideline-iq-wave%03d-%s.json".format(BuildConfig.CURRENT_WAVE, stamp)
        }

        fun defaultCsvFileName(sheetSlug: String, nowMs: Long = System.currentTimeMillis()): String {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(nowMs))
            return "sideline-iq-%s-%s.csv".format(sheetSlug.lowercase(Locale.US), stamp)
        }

        fun buildCreateBackupDocumentIntent(suggestedFileName: String = defaultBackupFileName()): Intent =
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                putExtra(Intent.EXTRA_TITLE, suggestedFileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }

        fun buildOpenBackupDocumentIntent(): Intent =
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/json"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

        fun buildCreateCsvDocumentIntent(suggestedFileName: String): Intent =
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/csv"
                putExtra(Intent.EXTRA_TITLE, suggestedFileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }

        fun buildOpenCsvDocumentIntent(): Intent =
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

        fun encodePayloadToJson(payload: SidelineFullBackupPayload): String =
            backupJsonCodec.encodeToString(payload)

        fun decodePayloadFromJson(rawJson: String): SidelineFullBackupPayload =
            backupJsonCodec.decodeFromString(rawJson)
    }

    suspend fun buildCurrentDatabasePayload(): SidelineFullBackupPayload = withContext(Dispatchers.IO) {
        val gd = database.gameDayDao()
        val dyn = database.dynastyDao()
        val fran = database.franchiseDao()
        val audit = database.syncAuditDao()
        val vault = database.careerVaultDao()

        SidelineFullBackupPayload(
            preferences = prefsRepo.exportSnapshot(),
            programs = gd.getAllPrograms(),
            gameSessions = gd.getAllSessions(),
            playCallLogs = gd.getAllPlayLogs(),
            playbookCounters = gd.getAllPlaybookCounters(),
            opponentDefensivePresets = gd.getAllOpponentDefensivePresets(),
            dynastyBudgets = dyn.getAllBudgets(),
            nilValuations = dyn.getAllNilValuations(),
            cfbRecruits = dyn.getAllRecruits(),
            maddenContracts = fran.getAllContracts(),
            maddenDraftProspects = fran.getAllDraftProspects(),
            webhookCursors = audit.getAllWebhookCursors(),
            ocrAudits = audit.getAllOcrAudits(),
            gamingCampaigns = vault.getAllCampaigns(),
            dynastySeasonRecords = vault.getAllSeasonRecords(),
            playerStatLines = vault.getAllPlayerStats(),
            customSpreadsheetRows = vault.getAllCustomSheetRows()
        )
    }

    suspend fun exportToDocumentUri(targetUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildCurrentDatabasePayload()
            val rawJson = encodePayloadToJson(payload)
            val stream = context.contentResolver.openOutputStream(targetUri, "wt")
                ?: context.contentResolver.openOutputStream(targetUri)
                ?: error("Unable to open output stream for selected Android 18 document URI")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(rawJson)
            }
            countPayloadRecords(payload)
        }
    }

    suspend fun writeRawCsvToDocumentUri(targetUri: Uri, csvContent: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openOutputStream(targetUri, "wt")
                ?: context.contentResolver.openOutputStream(targetUri)
                ?: error("Unable to open CSV output stream")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(csvContent)
            }
        }
    }

    suspend fun readRawTextFromDocumentUri(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(sourceUri)
                ?.bufferedReader(Charsets.UTF_8)
                ?.use { it.readText() }
                ?: error("Unable to read CSV file from selected Android 18 URI")
        }
    }

    suspend fun restoreFromDocumentUri(sourceUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = readRawTextFromDocumentUri(sourceUri).getOrThrow()
            val payload = decodePayloadFromJson(rawJson)
            restorePayload(payload)
        }
    }

    suspend fun restorePayload(payload: SidelineFullBackupPayload): Int = withContext(Dispatchers.IO) {
        val gd = database.gameDayDao()
        val dyn = database.dynastyDao()
        val fran = database.franchiseDao()
        val audit = database.syncAuditDao()
        val vault = database.careerVaultDao()

        database.withTransaction {
            database.clearAllTables()
            if (payload.programs.isNotEmpty()) gd.insertAllPrograms(payload.programs)
            if (payload.gameSessions.isNotEmpty()) gd.insertAllSessions(payload.gameSessions)
            if (payload.playCallLogs.isNotEmpty()) gd.insertAllPlayLogs(payload.playCallLogs)
            if (payload.playbookCounters.isNotEmpty()) gd.insertAllPlaybookCounters(payload.playbookCounters)
            if (payload.opponentDefensivePresets.isNotEmpty()) gd.insertAllOpponentDefensivePresets(payload.opponentDefensivePresets)
            if (payload.dynastyBudgets.isNotEmpty()) dyn.insertAllBudgets(payload.dynastyBudgets)
            if (payload.nilValuations.isNotEmpty()) dyn.insertAllNilValuations(payload.nilValuations)
            if (payload.cfbRecruits.isNotEmpty()) dyn.insertRecruits(payload.cfbRecruits)
            if (payload.maddenContracts.isNotEmpty()) fran.insertContracts(payload.maddenContracts)
            if (payload.maddenDraftProspects.isNotEmpty()) fran.insertDraftProspects(payload.maddenDraftProspects)
            if (payload.webhookCursors.isNotEmpty()) audit.insertAllWebhookCursors(payload.webhookCursors)
            if (payload.ocrAudits.isNotEmpty()) audit.insertAllOcrAudits(payload.ocrAudits)
            if (payload.gamingCampaigns.isNotEmpty()) vault.insertAllCampaigns(payload.gamingCampaigns)
            if (payload.dynastySeasonRecords.isNotEmpty()) vault.insertAllSeasonRecords(payload.dynastySeasonRecords)
            if (payload.playerStatLines.isNotEmpty()) vault.insertAllPlayerStats(payload.playerStatLines)
            if (payload.customSpreadsheetRows.isNotEmpty()) vault.insertAllCustomSheetRows(payload.customSpreadsheetRows)
        }
        prefsRepo.restoreSnapshot(payload.preferences)

        countPayloadRecords(payload)
    }

    private fun countPayloadRecords(payload: SidelineFullBackupPayload): Int =
        payload.programs.size +
            payload.gameSessions.size +
            payload.playCallLogs.size +
            payload.playbookCounters.size +
            payload.opponentDefensivePresets.size +
            payload.cfbRecruits.size +
            payload.maddenContracts.size +
            payload.maddenDraftProspects.size +
            payload.gamingCampaigns.size +
            payload.dynastySeasonRecords.size +
            payload.playerStatLines.size +
            payload.customSpreadsheetRows.size
}
