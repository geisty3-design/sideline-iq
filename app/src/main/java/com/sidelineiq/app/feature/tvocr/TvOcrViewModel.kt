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
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.core.model.OcrScreenTarget
import com.sidelineiq.app.core.model.RecruitActionRecommendation
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.dao.SyncAuditDao
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.OcrCaptureAuditEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.data.ocr.Android18PhotoPickerCompat
import com.sidelineiq.app.data.ocr.OcrExtractedFieldRow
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
import kotlin.math.roundToInt

@Immutable
data class TvOcrUiState(
    val selectedTarget: OcrScreenTarget = OcrScreenTarget.RECRUIT_BOARD,
    val opticalZoomRatio: Float = 5.0f, // 1.0f..6.5f (Pixel 10 Pro XL 48MP 5x Telephoto default)
    val isProcessing: Boolean = false,
    val android18InlineCameraTileSupported: Boolean = Android18PhotoPickerCompat.isAndroid18OrPreview(),
    val stagedRows: List<OcrExtractedFieldRow> = emptyList(),
    val lastEngineBadge: String = "READY (5× TELEPHOTO + DESKEW + ANTI-MOIRÉ)",
    val glareWarningBanner: String? = null,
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
    private val processingFlow = MutableStateFlow(false)
    private val stagedRowsFlow = MutableStateFlow<List<OcrExtractedFieldRow>>(emptyList())
    private val engineBadgeFlow = MutableStateFlow("READY (5× PERISCOPE + DESKEW + ANTI-MOIRÉ)")
    private val glareWarningFlow = MutableStateFlow<String?>(null)
    private val statusFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TvOcrUiState> = combine(
        targetFlow,
        prefsRepo.preferredTvZoomFlow,
        processingFlow,
        stagedRowsFlow,
        combine(engineBadgeFlow, glareWarningFlow, BitmapLifecycleGuard.health, statusFlow) { badge, glare, mem, status ->
            OcrMetaBundle(badge, glare, mem, status)
        }
    ) { target, zoom, busy, rows, meta ->
        TvOcrUiState(
            selectedTarget = target,
            opticalZoomRatio = zoom,
            isProcessing = busy,
            stagedRows = rows,
            lastEngineBadge = meta.badge,
            glareWarningBanner = meta.glareWarning,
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

    private data class OcrMetaBundle(
        val badge: String,
        val glareWarning: String?,
        val mem: BitmapLifecycleGuard.MemoryHealthSnapshot,
        val status: String?
    )

    fun selectTarget(target: OcrScreenTarget) {
        targetFlow.value = target
    }

    fun setOpticalZoom(zoomRatio: Float) {
        val clamped = ((zoomRatio.coerceIn(1.0f, 6.5f) * 10f).roundToInt()) / 10f
        viewModelScope.launch {
            prefsRepo.setPreferredTvZoom(clamped)
        }
    }

    fun processCameraXCapture(imageProxy: ImageProxy) {
        processingFlow.value = true
        viewModelScope.launch {
            val target = targetFlow.value
            val zoom = uiState.value.opticalZoomRatio
            val apiKey = prefsRepo.geminiApiKeyFlow.first()

            runCatching {
                extractor.extractFromImageProxy(imageProxy, target, apiKey)
            }.onSuccess { result ->
                stagedRowsFlow.value = result.rows
                glareWarningFlow.value = result.glareWarning
                engineBadgeFlow.value = "${result.engineUsed} • Freed ${result.releasedBitmapBytes / 1024} KB"
                recordMemoryAudit(target, zoom, result.engineUsed, result.rows.size, result.releasedBitmapBytes)
            }.onFailure { err ->
                statusFlow.value = "Capture OCR failed: ${err.message}"
            }
            processingFlow.value = false
        }
    }

    fun processPhotoPickerUri(context: Context, uri: Uri) {
        processingFlow.value = true
        viewModelScope.launch {
            val target = targetFlow.value
            val zoom = uiState.value.opticalZoomRatio
            val apiKey = prefsRepo.geminiApiKeyFlow.first()

            runCatching {
                extractor.extractFromPhotoPickerUri(context, uri, target, apiKey)
            }.onSuccess { result ->
                stagedRowsFlow.value = result.rows
                glareWarningFlow.value = result.glareWarning
                engineBadgeFlow.value = "${result.engineUsed} • Freed ${result.releasedBitmapBytes / 1024} KB"
                recordMemoryAudit(target, zoom, result.engineUsed, result.rows.size, result.releasedBitmapBytes)
            }.onFailure { err ->
                statusFlow.value = "Photo Picker OCR failed: ${err.message}"
            }
            processingFlow.value = false
        }
    }

    fun stepStagedRowMetric(rowIndex: Int, adjustMetricA: Int, adjustMetricB: Int) {
        stagedRowsFlow.update { current ->
            current.mapIndexed { idx, row ->
                if (idx != rowIndex) row
                else row.copy(
                    numericMetricA = (row.numericMetricA + adjustMetricA).coerceAtLeast(0),
                    numericMetricB = (row.numericMetricB + adjustMetricB).coerceAtLeast(0)
                )
            }
        }
    }

    fun editStagedRowText(rowIndex: Int, newName: String, newPos: String) {
        stagedRowsFlow.update { current ->
            current.mapIndexed { idx, row ->
                if (idx != rowIndex) row
                else row.copy(primaryLabel = newName, positionOrTag = newPos)
            }
        }
    }

    fun commitStagedRowsToRoom(onComplete: () -> Unit) {
        val rows = stagedRowsFlow.value
        val target = targetFlow.value
        if (rows.isEmpty()) return

        viewModelScope.launch {
            when (target) {
                OcrScreenTarget.RECRUIT_BOARD -> {
                    val entities = rows.map { r ->
                        CfbRecruitEntity(
                            programId = 0L,
                            fullName = r.primaryLabel,
                            position = r.positionOrTag,
                            starRating = r.numericMetricA.coerceIn(1, 5),
                            archetype = "TV OCR Capture",
                            stage = RecruitStage.TOP_5,
                            weeklyHoursAllocated = r.numericMetricB.coerceIn(0, 65),
                            pipelineTier = 3,
                            dealbreakerName = "None",
                            myDealbreakerGrade = SchoolGrade.A,
                            requiredDealbreakerGrade = SchoolGrade.B,
                            pitchName = "TV Extracted",
                            motivatorGrade1 = SchoolGrade.A,
                            motivatorGrade2 = SchoolGrade.B_PLUS,
                            motivatorGrade3 = SchoolGrade.B,
                            knownMotivatorCount = 2,
                            rivalSchoolName = "Rival",
                            leadMarginPoints = 150,
                            recommendedAction = RecruitActionRecommendation.HARD_SELL,
                            flipRiskLevel = FlipRiskLevel.NONE
                        )
                    }
                    dynastyRepo.upsertOcrRecruits(entities)
                    statusFlow.value = "Saved ${entities.size} recruit(s) to CFB 27 Recruiting Board."
                }

                // [W006.7] Route scanned TV Player / Team Stat Sheets directly into Stats & Spreadsheets Vault!
                OcrScreenTarget.PLAYER_STATS -> {
                    val activeGame = prefsRepo.activeGameFlow.first()
                    val activeProg = gameDayDao.getActiveProgramOnce(activeGame)
                    val linkedCampaign = careerRepo.campaignsFlow.first().firstOrNull()
                    val entities = rows.map { r ->
                        mapOcrRowToPlayerStatEntity(
                            row = r,
                            campaignId = linkedCampaign?.id,
                            campaignTag = linkedCampaign?.campaignTitle ?: activeProg?.teamName ?: activeGame.shortLabel,
                            seasonYear = activeProg?.seasonYear ?: linkedCampaign?.currentSeasonYear ?: 2027
                        )
                    }
                    entities.forEach { careerRepo.savePlayerStatLine(it) }
                    statusFlow.value = "Saved ${entities.size} stat line(s) to Player Trading Cards & Player_Game_Stats sheet!"
                }

                OcrScreenTarget.CAP_TABLE, OcrScreenTarget.DEPTH_CHART -> {
                    val contracts = rows.map { r ->
                        MaddenPlayerContractEntity(
                            programId = 0L,
                            fullName = r.primaryLabel,
                            position = r.positionOrTag,
                            depthOrder = if (target == OcrScreenTarget.DEPTH_CHART) r.numericMetricB.coerceIn(1, 4) else 1,
                            age = 26,
                            overallRating = r.numericMetricA.coerceIn(40, 99),
                            devTrait = if (r.numericMetricA >= 90) MaddenDevTrait.SUPERSTAR else MaddenDevTrait.STAR,
                            contractYearsLeft = 2,
                            baseSalaryMillions = r.numericMetricB.coerceAtLeast(1).toDouble(),
                            proratedBonusMillions = 0.0,
                            totalPenaltyDeadCapMillions = 0.0,
                            plannedCapAction = CapActionType.KEEP
                        )
                    }
                    franchiseRepo.upsertOcrContracts(contracts)
                    statusFlow.value = "Saved ${contracts.size} player(s) to Madden 27 Roster & Cap."
                }

                OcrScreenTarget.BOX_SCORE -> {
                    val activeGame = prefsRepo.activeGameFlow.first()
                    val session = gameDayRepo.observeLatestSessionForGame(activeGame).first()
                    val topRow = rows.first()
                    if (session != null) {
                        gameDayRepo.updateSession(
                            session.copy(
                                myScore = topRow.numericMetricA,
                                oppScore = topRow.numericMetricB
                            )
                        )
                        statusFlow.value = "Updated live Game-Day Scoreboard (${topRow.numericMetricA} - ${topRow.numericMetricB})."
                    }
                }
            }
            stagedRowsFlow.value = emptyList()
            onComplete()
        }
    }

    private suspend fun recordMemoryAudit(
        target: OcrScreenTarget,
        zoom: Float,
        engine: String,
        rowCount: Int,
        freedBytes: Long
    ) {
        val snap = BitmapLifecycleGuard.health.value
        syncAuditDao.insertOcrAudit(
            OcrCaptureAuditEntity(
                screenTarget = target,
                opticalZoomRatio = zoom,
                extractorEngine = engine,
                extractedRowCount = rowCount,
                bitmapReleasedBytes = freedBytes,
                softLimitCompliant = snap.softLimitCompliant && snap.activeBitmaps == 0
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
            val pos = row.positionOrTag.trim().uppercase().ifBlank { "QB" }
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
                "RB", "HB", "FB" -> PlayerStatLineEntity(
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
