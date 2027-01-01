package com.sidelineiq.app.feature.tvocr

import android.content.Context
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.memory.BitmapLifecycleGuard
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.core.model.OcrScreenTarget
import com.sidelineiq.app.core.model.RecruitActionRecommendation
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.dao.SyncAuditDao
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.OcrCaptureAuditEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.data.ocr.Android18PhotoPickerCompat
import com.sidelineiq.app.data.ocr.EaSportsMenuSpatialParser
import com.sidelineiq.app.data.ocr.OcrExtractedFieldRow
import com.sidelineiq.app.data.ocr.StructuredTvOcrResult
import com.sidelineiq.app.data.ocr.TvScreenStructuredExtractor
import com.sidelineiq.app.data.repository.CareerVaultRepository
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.DynastyRepository
import com.sidelineiq.app.data.repository.GameDayRepository
import com.sidelineiq.app.data.repository.MaddenFranchiseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

enum class TvCaptureSourceMode(val label: String) {
    CAMERAX_5X_TELEPHOTO("5× Telephoto Live"),
    ANDROID18_EMBEDDED_PICKER("Android 18 Picker / PS5·Xbox")
}

@Immutable
data class TvOcrUiState(
    val selectedTarget: OcrScreenTarget = OcrScreenTarget.RECRUIT_BOARD,
    val captureSourceMode: TvCaptureSourceMode = TvCaptureSourceMode.CAMERAX_5X_TELEPHOTO,
    val opticalZoomRatio: Float = 5.0f,
    val isProcessing: Boolean = false,
    val batchMultiSnapEnabled: Boolean = true, // [W007.7] Snap Page 1 -> Scroll TV -> Snap Page 2 -> Commit All
    val queuedPageCount: Int = 0,
    val android18InlineCameraTileSupported: Boolean = Android18PhotoPickerCompat.isAndroid18OrPreview(),
    val stagedRows: List<OcrExtractedFieldRow> = emptyList(),
    val boxScoreSummary: EaSportsMenuSpatialParser.QuarterBoxScoreSummary? = null,
    val lastEngineBadge: String = "READY (5× TELE + SPATIAL ALIGN + STORE=FALSE)",
    val lastTokenLatencyBadge: String = "0 tok • 0 ms • Bezel Crop Ready",
    val glareWarningBanner: String? = null,
    val hasKeystoreGeminiKey: Boolean = false,
    val offlineWifiCloudReparseEnabled: Boolean = true,
    val pendingOfflineQueueCount: Int = 0,
    val memoryHealth: BitmapLifecycleGuard.MemoryHealthSnapshot = BitmapLifecycleGuard.MemoryHealthSnapshot(),
    val statusBanner: String? = null
)

class TvOcrViewModel(
    private val prefsRepo: CoachPreferencesRepository,
    private val gameDayDao: GameDayDao,
    private val gameDayRepo: GameDayRepository,
    private val dynastyRepo: DynastyRepository,
    private val franchiseRepo: MaddenFranchiseRepository,
    private val careerRepo: CareerVaultRepository,
    private val syncAuditDao: SyncAuditDao,
    private val extractor: TvScreenStructuredExtractor = TvScreenStructuredExtractor()
) : ViewModel() {

    private val targetFlow = MutableStateFlow(OcrScreenTarget.RECRUIT_BOARD)
    private val sourceModeFlow = MutableStateFlow(TvCaptureSourceMode.CAMERAX_5X_TELEPHOTO)
    private val processingFlow = MutableStateFlow(false)
    private val batchQueueEnabledFlow = MutableStateFlow(true)
    private val queuedPagesFlow = MutableStateFlow(0)
    private val stagedRowsFlow = MutableStateFlow<List<OcrExtractedFieldRow>>(emptyList())
    private val boxScoreSummaryFlow = MutableStateFlow<EaSportsMenuSpatialParser.QuarterBoxScoreSummary?>(null)
    private val engineBadgeFlow = MutableStateFlow("READY (5× PERISCOPE + SPATIAL + KEYSTORE)")
    private val tokenLatencyBadgeFlow = MutableStateFlow("Local Tensor G5 / Helium Stream (store=false)")
    private val glareWarningFlow = MutableStateFlow<String?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    private data class ModeAndQueueBundle(
        val target: OcrScreenTarget,
        val sourceMode: TvCaptureSourceMode,
        val zoom: Float,
        val busy: Boolean,
        val batchEnabled: Boolean,
        val pageCount: Int
    )

    private data class TelemetryAndKeystoreBundle(
        val engineBadge: String,
        val tokenLatencyBadge: String,
        val glareWarning: String?,
        val hasKeystoreKey: Boolean,
        val offlineReparseEnabled: Boolean,
        val pendingOfflineCount: Int,
        val mem: BitmapLifecycleGuard.MemoryHealthSnapshot,
        val status: String?
    )

    private val modeBundleFlow = combine(
        combine(targetFlow, sourceModeFlow, prefsRepo.preferredTvZoomFlow) { t, sm, z -> Triple(t, sm, z) },
        combine(processingFlow, batchQueueEnabledFlow, queuedPagesFlow) { busy, batch, pages -> Triple(busy, batch, pages) }
    ) { (t, sm, z), (busy, batch, pages) ->
        ModeAndQueueBundle(t, sm, z, busy, batch, pages)
    }.distinctUntilChanged()

    private val telemetryBundleFlow = combine(
        combine(engineBadgeFlow, tokenLatencyBadgeFlow, glareWarningFlow) { e, tl, g -> Triple(e, tl, g) },
        combine(
            prefsRepo.hasKeystoreGeminiKeyFlow,
            prefsRepo.offlineWifiCloudReparseFlow,
            syncAuditDao.observePendingOfflineCount()
        ) { hasKey, offEnabled, pendCount -> Triple(hasKey, offEnabled, pendCount) },
        BitmapLifecycleGuard.health,
        statusFlow
    ) { (e, tl, g), (hasKey, offEnabled, pendCount), mem, status ->
        TelemetryAndKeystoreBundle(e, tl, g, hasKey, offEnabled, pendCount, mem, status)
    }.distinctUntilChanged()

    val uiState: StateFlow<TvOcrUiState> = combine(
        modeBundleFlow,
        stagedRowsFlow,
        boxScoreSummaryFlow,
        telemetryBundleFlow
    ) { mode, rows, boxSummary, meta ->
        TvOcrUiState(
            selectedTarget = mode.target,
            captureSourceMode = mode.sourceMode,
            opticalZoomRatio = mode.zoom,
            isProcessing = mode.busy,
            batchMultiSnapEnabled = mode.batchEnabled,
            queuedPageCount = mode.pageCount,
            stagedRows = rows,
            boxScoreSummary = boxSummary,
            lastEngineBadge = meta.engineBadge,
            lastTokenLatencyBadge = meta.tokenLatencyBadge,
            glareWarningBanner = meta.glareWarning,
            hasKeystoreGeminiKey = meta.hasKeystoreKey,
            offlineWifiCloudReparseEnabled = meta.offlineReparseEnabled,
            pendingOfflineQueueCount = meta.pendingOfflineCount,
            memoryHealth = meta.mem,
            statusBanner = meta.status
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TvOcrUiState()
        )

    fun selectTarget(target: OcrScreenTarget) {
        if (targetFlow.value != target) {
            targetFlow.value = target
            clearBatchQueue()
        }
    }

    fun selectCaptureSourceMode(mode: TvCaptureSourceMode) {
        sourceModeFlow.value = mode
        if (mode == TvCaptureSourceMode.CAMERAX_5X_TELEPHOTO && uiState.value.opticalZoomRatio < 4.5f) {
            setOpticalZoom(5.0f)
        }
    }

    fun toggleBatchMultiSnap() {
        batchQueueEnabledFlow.value = !batchQueueEnabledFlow.value
    }

    fun clearBatchQueue() {
        stagedRowsFlow.value = emptyList()
        boxScoreSummaryFlow.value = null
        queuedPagesFlow.value = 0
    }

    fun setOpticalZoom(zoomRatio: Float) {
        val clamped = ((zoomRatio.coerceIn(1.0f, 6.5f) * 10f).roundToInt()) / 10f
        viewModelScope.launch {
            prefsRepo.setPreferredTvZoom(clamped)
        }
    }

    fun saveKeystoreGeminiApiKey(rawKey: String) {
        viewModelScope.launch {
            prefsRepo.setGeminiApiKey(rawKey)
            statusFlow.value = if (rawKey.isBlank()) {
                "Cleared Hardware Keystore gemini-helium API key (100% offline Tensor G5 ML Kit active)."
            } else {
                "Encrypted & saved gemini-helium API key in Pixel Hardware Keystore (AES-256-GCM • store=false)."
            }
        }
    }

    fun setOfflineWifiCloudReparse(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setOfflineWifiCloudReparse(enabled)
        }
    }

    fun onSheetDismissed(cacheDir: File?) {
        BitmapLifecycleGuard.sweepExpiredOcrCacheFiles(cacheDir)
    }

    fun processCameraXCapture(context: Context, imageProxy: ImageProxy) {
        processingFlow.value = true
        val baselineRows = if (batchQueueEnabledFlow.value) stagedRowsFlow.value else emptyList()
        viewModelScope.launch {
            val target = targetFlow.value
            val zoom = uiState.value.opticalZoomRatio
            val apiKey = prefsRepo.geminiApiKeyFlow.first()
            val queueOffline = prefsRepo.offlineWifiCloudReparseFlow.first()

            runCatching {
                extractor.extractFromImageProxy(
                    imageProxy = imageProxy,
                    target = target,
                    geminiApiKey = apiKey,
                    cacheDir = context.cacheDir,
                    offlineQueueDir = File(context.filesDir, "tv_ocr_offline_queue"),
                    queueOfflineCloudReparse = queueOffline,
                    onPartialRows = { partial ->
                        // [W009.4] Live step.delta partial row preview as rows decode!
                        stagedRowsFlow.value = baselineRows + partial
                    }
                )
            }.onSuccess { result ->
                applyExtractionResult(baselineRows, result, target, zoom)
            }.onFailure { err ->
                statusFlow.value = "Capture OCR failed: ${err.message}"
            }
            processingFlow.value = false
        }
    }

    fun processPhotoPickerUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        processingFlow.value = true
        viewModelScope.launch {
            val target = targetFlow.value
            val zoom = uiState.value.opticalZoomRatio
            val apiKey = prefsRepo.geminiApiKeyFlow.first()
            val queueOffline = prefsRepo.offlineWifiCloudReparseFlow.first()

            var runningRows = if (batchQueueEnabledFlow.value) stagedRowsFlow.value else emptyList()
            for (uri in uris) {
                runCatching {
                    extractor.extractFromPhotoPickerUri(
                        context = context,
                        uri = uri,
                        target = target,
                        geminiApiKey = apiKey,
                        queueOfflineCloudReparse = queueOffline,
                        onPartialRows = { partial ->
                            stagedRowsFlow.value = runningRows + partial
                        }
                    )
                }.onSuccess { result ->
                    applyExtractionResult(runningRows, result, target, zoom)
                    runningRows = stagedRowsFlow.value
                }.onFailure { err ->
                    statusFlow.value = "Photo Picker OCR failed: ${err.message}"
                }
            }
            processingFlow.value = false
        }
    }

    /**
     * [W009.6] Re-parses metadata-hashed offline captures over `gemini-helium` once Wi-Fi reconnects.
     */
    fun reparsePendingOfflineQueueOnWifi(context: Context) {
        processingFlow.value = true
        viewModelScope.launch {
            val apiKey = prefsRepo.geminiApiKeyFlow.first()
            if (apiKey.isBlank()) {
                statusFlow.value = "Add your optional gemini-helium key in the Hardware Keystore drawer first to run cloud Wi-Fi re-parse."
                processingFlow.value = false
                return@launch
            }
            val pending = syncAuditDao.getPendingOfflineCloudAudits()
            if (pending.isEmpty()) {
                statusFlow.value = "Offline cloud re-parse queue is already empty."
                processingFlow.value = false
                return@launch
            }
            var reparsedCount = 0
            val accumulatedRows = stagedRowsFlow.value.toMutableList()
            for (audit in pending) {
                val file = File(audit.queuedFramePath)
                val res = extractor.reparseOfflineQueuedFileWithHelium(file, audit.screenTarget, apiKey)
                if (res != null) {
                    reparsedCount++
                    targetFlow.value = audit.screenTarget
                    accumulatedRows += res.rows
                    tokenLatencyBadgeFlow.value = "${res.estimatedTokens} tok • ${res.latencyMs} ms • Wi-Fi Re-Parsed (store=false)"
                    syncAuditDao.markOfflineAuditReparsed(audit.id, res.engineUsed)
                }
            }
            stagedRowsFlow.value = accumulatedRows
            statusFlow.value = if (reparsedCount > 0) {
                "Re-parsed $reparsedCount queued offline capture(s) via gemini-helium!"
            } else {
                "Wi-Fi re-parse timed out (>3.5s) — offline frames kept safely in queue."
            }
            processingFlow.value = false
        }
    }

    private suspend fun applyExtractionResult(
        baselineRows: List<OcrExtractedFieldRow>,
        result: StructuredTvOcrResult,
        target: OcrScreenTarget,
        zoom: Float
    ) {
        val combined = baselineRows + result.rows
        stagedRowsFlow.value = combined
        queuedPagesFlow.value = if (batchQueueEnabledFlow.value) queuedPagesFlow.value + 1 else 1
        if (result.boxScoreSummary != null) {
            boxScoreSummaryFlow.value = result.boxScoreSummary
        }
        glareWarningFlow.value = result.glareWarning
        engineBadgeFlow.value = "${result.engineUsed} • ${result.mediaSourceBadge} • Freed ${result.releasedBitmapBytes / 1024} KB"

        val tokBadge = if (result.estimatedTokens > 0) {
            "${result.estimatedTokens} tok"
        } else {
            "0 cloud tok (On-Device)"
        }
        val bezelNote = if (result.bezelTrimSavedPct > 0) " • −${result.bezelTrimSavedPct}% bezel" else ""
        val shaNote = if (result.frameSha256.isNotBlank()) " • #${result.frameSha256.take(6)}" else ""
        tokenLatencyBadgeFlow.value = "$tokBadge • ${result.latencyMs} ms$bezelNote$shaNote • store=false"

        recordMemoryAudit(target, zoom, result)
    }

    fun stepStagedRowMetric(rowIndex: Int, adjustMetricA: Int, adjustMetricB: Int) {
        stagedRowsFlow.update { current ->
            current.mapIndexed { idx, row ->
                if (idx != rowIndex) row
                else row.copy(
                    numericMetricA = (row.numericMetricA + adjustMetricA).coerceAtLeast(0),
                    numericMetricB = (row.numericMetricB + adjustMetricB).coerceAtLeast(0),
                    confidence = 1.0f // Manual coach override promotes cell to 100% verified confidence!
                )
            }
        }
    }

    fun editStagedRowText(rowIndex: Int, newName: String, newPos: String) {
        stagedRowsFlow.update { current ->
            current.mapIndexed { idx, row ->
                if (idx != rowIndex) row
                else row.copy(
                    primaryLabel = newName,
                    positionOrTag = newPos,
                    confidence = 1.0f
                )
            }
        }
    }

    fun commitStagedRowsToRoom(onComplete: () -> Unit) {
        val rows = stagedRowsFlow.value
        val target = targetFlow.value
        val boxSummary = boxScoreSummaryFlow.value
        if (rows.isEmpty()) return

        viewModelScope.launch {
            val activeGame = prefsRepo.activeGameFlow.first()
            val syncedCampaign = ensureCareerWorkbookCampaignLinked(activeGame)

            when (target) {
                OcrScreenTarget.RECRUIT_BOARD -> {
                    val entities = rows.map { r ->
                        val grades = r.extractedPitchGrades.mapNotNull { gStr ->
                            SchoolGrade.entries.firstOrNull { it.display == gStr }
                        }
                        CfbRecruitEntity(
                            programId = 0L,
                            fullName = r.primaryLabel,
                            position = r.positionOrTag,
                            starRating = r.numericMetricA.coerceIn(1, 5),
                            archetype = "5× TV Spatial OCR",
                            stage = RecruitStage.TOP_5,
                            weeklyHoursAllocated = r.numericMetricB.coerceIn(0, 65),
                            pipelineTier = 3,
                            dealbreakerName = "None",
                            myDealbreakerGrade = grades.getOrElse(0) { SchoolGrade.A },
                            requiredDealbreakerGrade = SchoolGrade.B,
                            pitchName = if (grades.isNotEmpty()) "TV Grades (${grades.joinToString("/") { it.display }})" else "TV Extracted",
                            motivatorGrade1 = grades.getOrElse(0) { SchoolGrade.A },
                            motivatorGrade2 = grades.getOrElse(1) { SchoolGrade.B_PLUS },
                            motivatorGrade3 = grades.getOrElse(2) { SchoolGrade.B },
                            knownMotivatorCount = grades.size.coerceIn(2, 3),
                            rivalSchoolName = r.matchedFbsRival.ifBlank { "Rival" },
                            leadMarginPoints = 150,
                            recommendedAction = RecruitActionRecommendation.HARD_SELL,
                            flipRiskLevel = FlipRiskLevel.NONE
                        )
                    }
                    dynastyRepo.upsertOcrRecruits(entities)
                    statusFlow.value = "Committed ${entities.size} recruit(s) (${queuedPagesFlow.value.coerceAtLeast(1)} TV page(s)) to CFB 27 Board & Career Spreadsheets!"
                }

                OcrScreenTarget.PLAYER_STATS -> {
                    val activeProg = gameDayDao.getActiveProgramOnce(activeGame)
                    val entities = rows.map { r ->
                        mapOcrRowToPlayerStatEntity(
                            row = r,
                            campaignId = syncedCampaign.id,
                            campaignTag = syncedCampaign.campaignTitle,
                            seasonYear = activeProg?.seasonYear ?: syncedCampaign.currentSeasonYear
                        )
                    }
                    entities.forEach { careerRepo.savePlayerStatLine(it) }
                    statusFlow.value = "Committed ${entities.size} stat line(s) across ${queuedPagesFlow.value.coerceAtLeast(1)} TV page(s) to Trading Cards & Player_Game_Stats sheet!"
                }

                OcrScreenTarget.CAP_TABLE, OcrScreenTarget.DEPTH_CHART -> {
                    val contracts = rows.map { r ->
                        val resolvedDev = MaddenDevTrait.entries.firstOrNull { it.name == r.normalizedDevTraitName }
                            ?: EaSportsMenuSpatialParser.normalizeMaddenDevTrait(r.rawNotes, r.numericMetricA)
                        MaddenPlayerContractEntity(
                            programId = 0L,
                            fullName = r.primaryLabel,
                            position = r.positionOrTag,
                            depthOrder = if (target == OcrScreenTarget.DEPTH_CHART) r.numericMetricB.coerceIn(1, 4) else 1,
                            age = 26,
                            overallRating = r.numericMetricA.coerceIn(40, 99),
                            devTrait = resolvedDev,
                            contractYearsLeft = 2,
                            baseSalaryMillions = r.numericMetricB.coerceAtLeast(1).toDouble(),
                            proratedBonusMillions = 0.0,
                            totalPenaltyDeadCapMillions = 0.0,
                            plannedCapAction = CapActionType.KEEP
                        )
                    }
                    franchiseRepo.upsertOcrContracts(contracts)
                    statusFlow.value = "Committed ${contracts.size} player(s) to Madden 27 Roster/Cap & Career Spreadsheets!"
                }

                OcrScreenTarget.BOX_SCORE -> {
                    val session = gameDayRepo.observeLatestSessionForGame(activeGame).first()
                    val topRow = rows.first()
                    if (session != null) {
                        gameDayRepo.updateSession(
                            session.copy(
                                myScore = topRow.numericMetricA,
                                oppScore = topRow.numericMetricB
                            )
                        )
                    }
                    // [W007.5] & [W007.7] Also log Q1-Q4-OT Box Score summary into Player_Game_Stats workbook!
                    careerRepo.savePlayerStatLine(
                        PlayerStatLineEntity(
                            campaignId = syncedCampaign.id,
                            campaignTag = syncedCampaign.campaignTitle,
                            seasonYear = syncedCampaign.currentSeasonYear,
                            scopeLabel = "TV Box Score (${topRow.numericMetricA}-${topRow.numericMetricB})",
                            playerName = boxSummary?.myTeamLine?.teamName ?: topRow.primaryLabel,
                            position = "TEAM",
                            honorsOrNotes = boxSummary?.driveEfficiencyHeadline ?: topRow.rawNotes
                        )
                    )
                    statusFlow.value = "Synced Box Score (${topRow.numericMetricA}-${topRow.numericMetricB}) to Game-Day HUD & Player_Game_Stats workbook!"
                }
            }
            clearBatchQueue()
            onComplete()
        }
    }

    /**
     * [W007.7], [W008.7], & [W009.7] Ensures the active CFB 27 / Madden 27 program is also linked in
     * `Gaming_Dynasty_List` (`gaming_campaigns`) when committing TV OCR batches so all 5 spreadsheet tabs stay synced.
     */
    private suspend fun ensureCareerWorkbookCampaignLinked(activeGame: GameTitle): GamingCampaignEntity {
        val existingList = careerRepo.campaignsFlow.first()
        val match = existingList.firstOrNull { it.linkedSidelineGameName == activeGame.name }
            ?: existingList.firstOrNull()
        if (match != null) return match

        val activeProg = gameDayDao.getActiveProgramOnce(activeGame)
        val newCampaign = GamingCampaignEntity(
            campaignTitle = "${activeProg?.teamName ?: activeGame.shortLabel} ${activeGame.modeLabel}",
            gameName = activeGame.shortLabel,
            linkedSidelineGameName = activeGame.name,
            teamOrCharacterName = activeProg?.teamName ?: "My Team",
            currentSeasonYear = activeProg?.seasonYear ?: 2027,
            statusLabel = "ACTIVE",
            careerNotesAndGoals = "Auto-linked from 5× TV OCR Batch Sync"
        )
        val newId = careerRepo.saveCampaign(newCampaign)
        return newCampaign.copy(id = newId)
    }

    private suspend fun recordMemoryAudit(
        target: OcrScreenTarget,
        zoom: Float,
        result: StructuredTvOcrResult
    ) {
        val snap = BitmapLifecycleGuard.health.value
        val hasQueuedOfflineFile = result.queuedOfflineFramePath.isNotBlank()
        syncAuditDao.insertOcrAudit(
            OcrCaptureAuditEntity(
                screenTarget = target,
                opticalZoomRatio = zoom,
                extractorEngine = result.engineUsed,
                extractedRowCount = result.rows.size,
                bitmapReleasedBytes = result.releasedBitmapBytes,
                softLimitCompliant = snap.softLimitCompliant && snap.activeBitmaps == 0,
                estimatedTokens = result.estimatedTokens,
                latencyMs = result.latencyMs,
                bezelTrimSavedPct = result.bezelTrimSavedPct,
                frameSha256 = result.frameSha256,
                pendingWifiCloudReparse = hasQueuedOfflineFile,
                queuedFramePath = result.queuedOfflineFramePath
            )
        )
    }

    companion object {
        internal fun mapOcrRowToPlayerStatEntity(
            row: OcrExtractedFieldRow,
            campaignId: Long?,
            campaignTag: String,
            seasonYear: Int
        ): PlayerStatLineEntity {
            val pos = EaSportsMenuSpatialParser.normalizePositionToken(row.positionOrTag)
                ?: row.positionOrTag.trim().uppercase().ifBlank { "QB" }
            val a = row.numericMetricA
            val b = row.numericMetricB
            return when (pos) {
                "QB" -> PlayerStatLineEntity(
                    campaignId = campaignId,
                    campaignTag = campaignTag,
                    seasonYear = seasonYear,
                    scopeLabel = "5× TV OCR",
                    playerName = row.primaryLabel,
                    position = pos,
                    passCompletions = (a / 14).coerceAtLeast(1),
                    passAttempts = (a / 9).coerceAtLeast(1),
                    passYards = a,
                    passTouchdowns = b,
                    honorsOrNotes = row.rawNotes
                )
                "RB", "FB" -> PlayerStatLineEntity(
                    campaignId = campaignId,
                    campaignTag = campaignTag,
                    seasonYear = seasonYear,
                    scopeLabel = "5× TV OCR",
                    playerName = row.primaryLabel,
                    position = pos,
                    rushAttempts = (a / 5).coerceAtLeast(1),
                    rushYards = a,
                    rushTouchdowns = b,
                    honorsOrNotes = row.rawNotes
                )
                "WR", "TE" -> PlayerStatLineEntity(
                    campaignId = campaignId,
                    campaignTag = campaignTag,
                    seasonYear = seasonYear,
                    scopeLabel = "5× TV OCR",
                    playerName = row.primaryLabel,
                    position = pos,
                    receptions = (a / 13).coerceAtLeast(1),
                    receivingYards = a,
                    receivingTouchdowns = b,
                    honorsOrNotes = row.rawNotes
                )
                "K" -> PlayerStatLineEntity(
                    campaignId = campaignId,
                    campaignTag = campaignTag,
                    seasonYear = seasonYear,
                    scopeLabel = "5× TV OCR",
                    playerName = row.primaryLabel,
                    position = pos,
                    fieldGoalsMade = a,
                    fieldGoalsAttempted = b.coerceAtLeast(a),
                    honorsOrNotes = row.rawNotes
                )
                else -> PlayerStatLineEntity(
                    campaignId = campaignId,
                    campaignTag = campaignTag,
                    seasonYear = seasonYear,
                    scopeLabel = "5× TV OCR",
                    playerName = row.primaryLabel,
                    position = pos,
                    totalTackles = a,
                    sacksTenths = b * 10,
                    honorsOrNotes = row.rawNotes
                )
            }
        }

        fun factory(
            prefsRepo: CoachPreferencesRepository,
            gameDayDao: GameDayDao,
            gameDayRepo: GameDayRepository,
            dynastyRepo: DynastyRepository,
            franchiseRepo: MaddenFranchiseRepository,
            careerRepo: CareerVaultRepository,
            syncAuditDao: SyncAuditDao
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TvOcrViewModel(
                    prefsRepo = prefsRepo,
                    gameDayDao = gameDayDao,
                    gameDayRepo = gameDayRepo,
                    dynastyRepo = dynastyRepo,
                    franchiseRepo = franchiseRepo,
                    careerRepo = careerRepo,
                    syncAuditDao = syncAuditDao
                ) as T
            }
        }
    }
}
