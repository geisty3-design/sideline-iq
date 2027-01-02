package com.sidelineiq.app.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.room.withTransaction
import com.sidelineiq.app.BuildConfig
import com.sidelineiq.app.core.media.SidelineMediaStore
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
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class SidelineFullBackupPayload(
    val backupFormatVersion: Int = 4,
    val roomDatabaseVersion: Int = 7,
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
 * [W015.7] Full 16-table Room v7 database + DataStore + internal WebP media archive (`.sidelinebackup`)
 * backup/restore manager (with transparent backward compatibility for legacy `.json` backups)
 * using Android 18 `ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT` with explicit URI permission grant flags.
 */
class SidelineDatabaseBackupManager(
    private val context: Context,
    private val database: SidelineIqDatabase,
    private val prefsRepo: CoachPreferencesRepository
) {
    companion object {
        private const val STREAM_CHUNK_BYTES: Int = 32 * 1024
        private const val PAYLOAD_ENTRY_NAME: String = "backup_payload.json"
        private const val MEDIA_ENTRY_PREFIX: String = "media/"

        val backupJsonCodec = Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun defaultBackupFileName(nowMs: Long = System.currentTimeMillis()): String {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(nowMs))
            return "sideline-iq-wave%03d-%s.sidelinebackup".format(BuildConfig.CURRENT_WAVE, stamp)
        }

        fun defaultCsvFileName(sheetSlug: String, nowMs: Long = System.currentTimeMillis()): String {
            val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(nowMs))
            return "sideline-iq-%s-%s.csv".format(sheetSlug.lowercase(Locale.US), stamp)
        }

        fun buildCreateBackupDocumentIntent(suggestedFileName: String = defaultBackupFileName()): Intent =
            Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_TITLE, suggestedFileName)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }

        fun buildOpenBackupDocumentIntent(): Intent =
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(
                    Intent.EXTRA_MIME_TYPES,
                    arrayOf("application/octet-stream", "application/zip", "application/json", "text/plain")
                )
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

        fun collectReferencedMediaFiles(payload: SidelineFullBackupPayload): List<File> {
            val rawPaths = buildList {
                payload.programs.forEach { prog ->
                    add(prog.teamLogoPath)
                    add(prog.stadiumBannerPath)
                    add(prog.wordmarkBannerPath)
                }
                payload.gameSessions.forEach { gs ->
                    addAll(SidelineMediaStore.decodePhotoPathList(gs.highlightPhotoPaths))
                }
                payload.gamingCampaigns.forEach { camp ->
                    add(camp.coverImagePath)
                }
                payload.playerStatLines.forEach { st ->
                    add(st.photoPath)
                }
            }
            return rawPaths
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .map { File(it) }
                .filter { it.exists() && it.isFile }
                .distinctBy { it.name }
        }

        /**
         * Streams `backup_payload.json` + all referenced WebP/JPEG media files in `32 KB` chunks
         * into a `.sidelinebackup` ZIP archive without buffering all photos in heap.
         */
        fun writeBackupArchiveToStream(
            payload: SidelineFullBackupPayload,
            outputStream: OutputStream
        ) {
            val mediaFiles = collectReferencedMediaFiles(payload)
            val buffer = ByteArray(STREAM_CHUNK_BYTES)

            ZipOutputStream(outputStream.buffered(STREAM_CHUNK_BYTES)).use { zos ->
                // 1. Primary Room + DataStore JSON manifest
                val jsonBytes = encodePayloadToJson(payload).toByteArray(Charsets.UTF_8)
                zos.putNextEntry(ZipEntry(PAYLOAD_ENTRY_NAME))
                zos.write(jsonBytes)
                zos.closeEntry()

                // 2. Streamed internal media assets under media/<basename>
                for (file in mediaFiles) {
                    val safeName = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    if (safeName.isBlank()) continue
                    zos.putNextEntry(ZipEntry("$MEDIA_ENTRY_PREFIX$safeName"))
                    FileInputStream(file).use { fis ->
                        while (true) {
                            val read = fis.read(buffer)
                            if (read <= 0) break
                            zos.write(buffer, 0, read)
                        }
                    }
                    zos.closeEntry()
                }
                zos.finish()
            }
        }

        /**
         * Transparently restores either a Wave 015+ `.sidelinebackup` ZIP archive (extracting `media/` entries
         * into `targetMediaDir` and remapping entity file paths) OR a legacy `.json` backup file.
         */
        fun readBackupArchiveOrLegacyJson(
            inputStream: InputStream,
            targetMediaDir: File
        ): SidelineFullBackupPayload {
            targetMediaDir.mkdirs()
            val buffered = BufferedInputStream(inputStream, STREAM_CHUNK_BYTES)
            buffered.mark(4)
            val header = ByteArray(2)
            val readHeader = buffered.read(header)
            buffered.reset()

            val isZipArchive = readHeader == 2 &&
                header[0] == 'P'.code.toByte() &&
                header[1] == 'K'.code.toByte()

            if (!isZipArchive) {
                val rawJson = buffered.bufferedReader(Charsets.UTF_8).use { it.readText() }
                return remapPayloadMediaPaths(decodePayloadFromJson(rawJson), targetMediaDir)
            }

            val buffer = ByteArray(STREAM_CHUNK_BYTES)
            var payloadJson: String? = null

            ZipInputStream(buffered).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory) {
                        when {
                            entry.name == PAYLOAD_ENTRY_NAME -> {
                                val baos = ByteArrayOutputStream(64 * 1024)
                                while (true) {
                                    val n = zis.read(buffer)
                                    if (n <= 0) break
                                    baos.write(buffer, 0, n)
                                }
                                payloadJson = baos.toString(Charsets.UTF_8.name())
                            }
                            entry.name.startsWith(MEDIA_ENTRY_PREFIX) -> {
                                // Sanitize basename to block path traversal
                                val cleanBaseName = File(entry.name).name
                                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                if (cleanBaseName.isNotBlank()) {
                                    val destFile = File(targetMediaDir, cleanBaseName)
                                    FileOutputStream(destFile).use { fos ->
                                        while (true) {
                                            val n = zis.read(buffer)
                                            if (n <= 0) break
                                            fos.write(buffer, 0, n)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }

            val jsonText = payloadJson ?: error("Archive missing $PAYLOAD_ENTRY_NAME")
            val decoded = decodePayloadFromJson(jsonText)
            return remapPayloadMediaPaths(decoded, targetMediaDir)
        }

        fun remapPayloadMediaPaths(
            payload: SidelineFullBackupPayload,
            targetMediaDir: File
        ): SidelineFullBackupPayload {
            fun remapSingle(oldPath: String): String {
                if (oldPath.isBlank()) return ""
                val cleanBase = File(oldPath).name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                val candidate = File(targetMediaDir, cleanBase)
                return if (candidate.exists()) candidate.absolutePath else oldPath
            }

            fun remapMulti(encodedPaths: String): String {
                val remapped = SidelineMediaStore.decodePhotoPathList(encodedPaths)
                    .map { remapSingle(it) }
                return SidelineMediaStore.encodePhotoPathList(remapped)
            }

            return payload.copy(
                programs = payload.programs.map { prog ->
                    prog.copy(
                        teamLogoPath = remapSingle(prog.teamLogoPath),
                        stadiumBannerPath = remapSingle(prog.stadiumBannerPath),
                        wordmarkBannerPath = remapSingle(prog.wordmarkBannerPath)
                    )
                },
                gameSessions = payload.gameSessions.map { gs ->
                    gs.copy(highlightPhotoPaths = remapMulti(gs.highlightPhotoPaths))
                },
                gamingCampaigns = payload.gamingCampaigns.map { camp ->
                    camp.copy(coverImagePath = remapSingle(camp.coverImagePath))
                },
                playerStatLines = payload.playerStatLines.map { st ->
                    st.copy(photoPath = remapSingle(st.photoPath))
                }
            )
        }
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
            val stream = context.contentResolver.openOutputStream(targetUri, "wt")
                ?: context.contentResolver.openOutputStream(targetUri)
                ?: error("Unable to open output stream for selected Android 18 document URI")
            stream.use { out ->
                writeBackupArchiveToStream(payload, out)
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
            val mediaDir = File(context.filesDir, "sideline_media").apply { mkdirs() }
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: error("Unable to open backup file from selected Android 18 URI")
            val payload = input.use { stream ->
                readBackupArchiveOrLegacyJson(stream, mediaDir)
            }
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
