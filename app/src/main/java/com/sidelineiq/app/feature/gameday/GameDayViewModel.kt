package com.sidelineiq.app.feature.gameday

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.AcceleratedClockRunoff
import com.sidelineiq.app.core.model.AudibleSlot
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.DefensivePressurePackage
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.OpponentPersonnelGroup
import com.sidelineiq.app.core.model.OpponentThreatTell
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.core.model.WindVectorAxis
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.OpponentDefensivePresetEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.data.repository.CareerVaultRepository
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.GameDayRepository
import com.sidelineiq.app.domain.gameday.BayesianRankedPlay
import com.sidelineiq.app.domain.gameday.ClockBurnPlan
import com.sidelineiq.app.domain.gameday.DefensiveCallSheetSummary
import com.sidelineiq.app.domain.gameday.DriveAndCoordinatorEngines
import com.sidelineiq.app.domain.gameday.DriveMomentumDashboard
import com.sidelineiq.app.domain.gameday.FormationAudibleBag
import com.sidelineiq.app.domain.gameday.FourthDownRecommendation
import com.sidelineiq.app.domain.gameday.GameDayCoachingEngines
import com.sidelineiq.app.domain.gameday.SpecialTeamsAdvisorSnapshot
import com.sidelineiq.app.domain.gameday.TendencySnapshot
import com.sidelineiq.app.domain.gameday.TwoPointDecision
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class GameDayThumbDeckTab(val label: String) {
    SITUATIONAL_4TH("4th & ST"),
    CLOCK_MATH("Clock/Kneel"),
    SHELL_TRACKER("Call-Sheet"),
    BREAK_CHECKLIST("Drives/Recap")
}

@Immutable
data class GameDayUiState(
    val activeGame: GameTitle = GameTitle.CFB_27,
    val program: CoachProgramEntity? = null,
    val session: GameSessionEntity? = null,
    val selectedTab: GameDayThumbDeckTab = GameDayThumbDeckTab.SITUATIONAL_4TH,
    val selectedShell: CoverageShell = CoverageShell.COVER_3_SKY,
    val selectedCategory: PlayCategory = PlayCategory.DROPBACK_PASS,
    // Wave 002–003 Kicker KPW, Wind Vector, OT Period, Postseason, Possession & Accel Runoff
    val kickerKpw: Int = 90,
    val stadiumWindMph: Int = 0,
    val windAxis: WindVectorAxis = WindVectorAxis.HEAD_OR_TAIL,
    val overtimePeriod: Int = 1,
    val isPostseasonRules: Boolean = false,
    val undoBannerLabel: String? = null,
    val weHavePossession: Boolean = true,
    val accelClockRunoff: AcceleratedClockRunoff = AcceleratedClockRunoff.OFF,
    val filterLogsByCurrentSituation: Boolean = false,
    // Waves 011–014 Controls & Analytics
    val autoAdvanceSpotOnPlayLog: Boolean = true,
    val selectedOppPersonnel: OpponentPersonnelGroup = OpponentPersonnelGroup.PERS_11,
    val selectedDefPressure: DefensivePressurePackage = DefensivePressurePackage.FOUR_MAN_RUSH,
    val selectedOppThreat: OpponentThreatTell = OpponentThreatTell.NONE,
    val onlyStarredMoneyPlays: Boolean = false,
    val loadedOpponentPresetBanner: String? = null,
    val driveMomentum: DriveMomentumDashboard = DriveMomentumDashboard(),
    val defensiveCallSheet: DefensiveCallSheetSummary = DefensiveCallSheetSummary(),
    val specialTeamsAdvisor: SpecialTeamsAdvisorSnapshot? = null,
    val bayesianRankedCounters: List<BayesianRankedPlay> = emptyList(),
    val formationAudibleBags: List<FormationAudibleBag> = emptyList(),
    val archivedScheduleGames: List<GameSessionEntity> = emptyList(),
    // Computed Domain Outputs
    val fourthDownRec: FourthDownRecommendation? = null,
    val twoPointRec: TwoPointDecision? = null,
    val clockBurnPlan: ClockBurnPlan? = null,
    val tendencySnapshot: TendencySnapshot? = null,
    val customCounters: List<PlaybookCounterNoteEntity> = emptyList(),
    val recentLogs: List<PlayCallLogEntity> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class GameDayViewModel(
    private val prefsRepo: CoachPreferencesRepository,
    private val gameDayRepo: GameDayRepository,
    private val careerVaultRepo: CareerVaultRepository
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(GameDayThumbDeckTab.SITUATIONAL_4TH)
    private val selectedShellFlow = MutableStateFlow(CoverageShell.COVER_3_SKY)
    private val selectedCategoryFlow = MutableStateFlow(PlayCategory.DROPBACK_PASS)
    private val overtimePeriodFlow = MutableStateFlow(1)
    private val weHavePossessionFlow = MutableStateFlow(true)
    private val filterBySituationFlow = MutableStateFlow(false)

    // Waves 011–014 local thumb controls
    private val autoAdvanceSpotFlow = MutableStateFlow(true)
    private val oppPersonnelFlow = MutableStateFlow(OpponentPersonnelGroup.PERS_11)
    private val defPressureFlow = MutableStateFlow(DefensivePressurePackage.FOUR_MAN_RUSH)
    private val oppThreatFlow = MutableStateFlow(OpponentThreatTell.NONE)
    private val onlyStarredPlaysFlow = MutableStateFlow(false)
    private val statusBannerFlow = MutableStateFlow<String?>(null)

    private data class UndoStepSnapshot(
        val previousSession: GameSessionEntity,
        val actionLabel: String
    )
    private val undoSnapshotFlow = MutableStateFlow<UndoStepSnapshot?>(null)
    private var undoTimeoutJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = prefsRepo.lastGameDayTabFlow.first()
            GameDayThumbDeckTab.entries.firstOrNull { it.name == saved }?.let {
                selectedTabFlow.value = it
            }
        }
    }

    private val activeProgramFlow = prefsRepo.activeGameFlow.flatMapLatest { game ->
        gameDayRepo.observeActiveProgram(game)
    }.distinctUntilChanged()

    private val activeSessionFlow = prefsRepo.activeGameFlow.flatMapLatest { game ->
        gameDayRepo.observeLatestSessionForGame(game)
    }.distinctUntilChanged()

    private val archivedScheduleFlow = prefsRepo.activeGameFlow.flatMapLatest { game ->
        gameDayRepo.observeArchivedScheduleForGame(game)
    }.distinctUntilChanged()

    private val allSessionLogsFlow = activeSessionFlow.flatMapLatest { session ->
        if (session == null) flowOf(emptyList()) else gameDayRepo.observePlayLogsForSession(session.id)
    }.distinctUntilChanged()

    // [W004.1] Uses composite Room index (sessionId, down, fieldZone) when situational filter is toggled on
    private val filteredLogsFlow = combine(
        activeSessionFlow,
        filterBySituationFlow
    ) { session, filterSituation ->
        session to filterSituation
    }.flatMapLatest { (session, filterSituation) ->
        if (session == null) {
            flowOf(emptyList())
        } else if (filterSituation) {
            val zone = FieldZone.fromYardLine(session.yardLineFromOwnGoal)
            gameDayRepo.observeSituationalPlayLogs(session.id, session.currentDown, zone)
        } else {
            gameDayRepo.observePlayLogsForSession(session.id)
        }
    }.distinctUntilChanged()

    private val countersFlow = prefsRepo.activeGameFlow.flatMapLatest { game ->
        gameDayRepo.observePlaybookCountersForGame(game)
    }.distinctUntilChanged()

    private val opponentPresetsFlow = prefsRepo.activeGameFlow.flatMapLatest { game ->
        gameDayRepo.observeOpponentPresetsForGame(game)
    }.distinctUntilChanged()

    private val environmentPrefsFlow = combine(
        prefsRepo.kickerKpwFlow,
        prefsRepo.stadiumWindMphFlow,
        prefsRepo.windAxisFlow,
        prefsRepo.isPostseasonRulesFlow,
        prefsRepo.accelClockRunoffFlow
    ) { kpw, windMph, axis, postseason, accel ->
        EnvSettings(kpw, windMph, axis, postseason, accel)
    }.distinctUntilChanged()

    private val wave11To14TogglesFlow = combine(
        autoAdvanceSpotFlow,
        oppPersonnelFlow,
        defPressureFlow,
        oppThreatFlow,
        combine(onlyStarredPlaysFlow, statusBannerFlow) { star, ban -> star to ban }
    ) { autoAdv, pers, press, threat, (onlyStar, banner) ->
        Wave11To14Toggles(autoAdv, pers, press, threat, onlyStar, banner)
    }.distinctUntilChanged()

    private val localControlsFlow = combine(
        combine(selectedTabFlow, selectedShellFlow, selectedCategoryFlow) { t, s, c -> Triple(t, s, c) },
        combine(overtimePeriodFlow, weHavePossessionFlow, filterBySituationFlow) { ot, poss, filt -> Triple(ot, poss, filt) },
        countersFlow,
        undoSnapshotFlow,
        wave11To14TogglesFlow
    ) { (tab, shell, cat), (otPeriod, poss, filt), counters, undo, w14 ->
        LocalDeckControls(
            tab = tab,
            shell = shell,
            category = cat,
            otPeriod = otPeriod,
            weHavePossession = poss,
            filterBySituation = filt,
            counters = counters,
            undoLabel = undo?.actionLabel,
            w14 = w14
        )
    }.distinctUntilChanged()

    private val logsAndHistoryFlow = combine(
        allSessionLogsFlow,
        filteredLogsFlow,
        archivedScheduleFlow,
        opponentPresetsFlow
    ) { allLogs, filtLogs, archived, presets ->
        LogsAndHistoryBundle(allLogs, filtLogs, archived, presets)
    }.distinctUntilChanged()

    val uiState: StateFlow<GameDayUiState> = combine(
        prefsRepo.activeGameFlow,
        activeProgramFlow,
        activeSessionFlow,
        logsAndHistoryFlow,
        combine(environmentPrefsFlow, localControlsFlow) { env, ctrl -> env to ctrl }
    ) { game, program, session, hist, (env, ctrl) ->
        val bayesianPlays = DriveAndCoordinatorEngines.rankPlaysWithBayesianLiveLogs(
            notes = ctrl.counters,
            logs = hist.allSessionLogs,
            onlyStarredBreadAndButter = ctrl.w14.onlyStarredPlays
        )
        val audibleBags = DriveAndCoordinatorEngines.buildFormationAudibleBags(
            DriveAndCoordinatorEngines.rankPlaysWithBayesianLiveLogs(
                notes = ctrl.counters,
                logs = hist.allSessionLogs,
                onlyStarredBreadAndButter = false
            )
        )

        if (session == null) {
            GameDayUiState(
                activeGame = game,
                program = program,
                selectedTab = ctrl.tab,
                selectedShell = ctrl.shell,
                selectedCategory = ctrl.category,
                kickerKpw = env.kpw,
                stadiumWindMph = env.windMph,
                windAxis = env.windAxis,
                overtimePeriod = ctrl.otPeriod,
                isPostseasonRules = env.isPostseason,
                undoBannerLabel = ctrl.undoLabel,
                weHavePossession = ctrl.weHavePossession,
                accelClockRunoff = env.accelRunoff,
                filterLogsByCurrentSituation = ctrl.filterBySituation,
                autoAdvanceSpotOnPlayLog = ctrl.w14.autoAdvanceSpot,
                selectedOppPersonnel = ctrl.w14.oppPersonnel,
                selectedDefPressure = ctrl.w14.defPressure,
                selectedOppThreat = ctrl.w14.oppThreat,
                onlyStarredMoneyPlays = ctrl.w14.onlyStarredPlays,
                loadedOpponentPresetBanner = ctrl.w14.statusBanner,
                bayesianRankedCounters = bayesianPlays,
                formationAudibleBags = audibleBags,
                archivedScheduleGames = hist.archivedGames,
                customCounters = ctrl.counters
            )
        } else {
            val scoreDiff = session.myScore - session.oppScore
            val fourthRec = GameDayCoachingEngines.evaluateFourthDown(
                gameTitle = game,
                yardsToGain = session.yardsToGain,
                yardLineFromOwnGoal = session.yardLineFromOwnGoal,
                hashMark = session.currentHash,
                scoreDiff = scoreDiff,
                quarter = session.quarter,
                clockSecondsRemaining = session.clockSecondsRemaining,
                kickerKpw = env.kpw,
                windMph = env.windMph,
                windAxis = env.windAxis
            )
            val twoPtRec = GameDayCoachingEngines.evaluateTwoPointChart(
                scoreDiffAfterSix = scoreDiff + 6,
                quarter = session.quarter,
                clockSecondsRemaining = session.clockSecondsRemaining,
                gameTitle = game,
                overtimePeriod = ctrl.otPeriod,
                isPostseason = env.isPostseason
            )
            val clockPlan = GameDayCoachingEngines.calculateClockBurn(
                gameTitle = game,
                leadPoints = scoreDiff,
                clockSecondsRemaining = session.clockSecondsRemaining,
                oppTimeouts = session.oppTimeouts,
                currentDown = session.currentDown,
                quarter = session.quarter,
                myTimeouts = session.myTimeouts,
                weHavePossession = ctrl.weHavePossession,
                accelClockRunoff = env.accelRunoff,
                yardLineFromOwnGoal = session.yardLineFromOwnGoal
            )
            val tendency = GameDayCoachingEngines.analyzeTendenciesAndMatchCounter(
                activeShellSelection = ctrl.shell,
                currentYardLine = session.yardLineFromOwnGoal,
                logs = hist.filteredLogs,
                counters = ctrl.counters
            )
            val driveMomentum = DriveAndCoordinatorEngines.analyzeDrivesAndMomentum(
                session = session,
                allLogs = hist.allSessionLogs
            )
            val defSummary = DriveAndCoordinatorEngines.analyzeDefensiveCallSheet(
                gameTitle = game,
                allLogs = hist.allSessionLogs,
                selectedShell = ctrl.shell,
                scoreDiff = scoreDiff,
                quarter = session.quarter
            )
            val stSnapshot = DriveAndCoordinatorEngines.evaluateSpecialTeamsAndHiddenYards(
                gameTitle = game,
                session = session,
                drives = driveMomentum.drives,
                kickerKpw = env.kpw,
                windMph = env.windMph,
                weHavePossession = ctrl.weHavePossession
            )
            val normOpp = DriveAndCoordinatorEngines.normalizeOpponentKey(session.opponentName)
            val matchedPreset = hist.opponentPresets.firstOrNull { it.normalizedOpponentKey == normOpp }
            val effectiveBanner = ctrl.w14.statusBanner ?: matchedPreset?.let {
                "Rival Gameplan Loaded (${it.opponentDisplayName}): ${it.preferredBaseShell.shortLabel} • ${it.coachingAdjustmentsNote}"
            }

            GameDayUiState(
                activeGame = game,
                program = program,
                session = session,
                selectedTab = ctrl.tab,
                selectedShell = ctrl.shell,
                selectedCategory = ctrl.category,
                kickerKpw = env.kpw,
                stadiumWindMph = env.windMph,
                windAxis = env.windAxis,
                overtimePeriod = ctrl.otPeriod,
                isPostseasonRules = env.isPostseason,
                undoBannerLabel = ctrl.undoLabel,
                weHavePossession = ctrl.weHavePossession,
                accelClockRunoff = env.accelRunoff,
                filterLogsByCurrentSituation = ctrl.filterBySituation,
                autoAdvanceSpotOnPlayLog = ctrl.w14.autoAdvanceSpot,
                selectedOppPersonnel = ctrl.w14.oppPersonnel,
                selectedDefPressure = ctrl.w14.defPressure,
                selectedOppThreat = ctrl.w14.oppThreat,
                onlyStarredMoneyPlays = ctrl.w14.onlyStarredPlays,
                loadedOpponentPresetBanner = effectiveBanner,
                driveMomentum = driveMomentum,
                defensiveCallSheet = defSummary,
                specialTeamsAdvisor = stSnapshot,
                bayesianRankedCounters = bayesianPlays,
                formationAudibleBags = audibleBags,
                archivedScheduleGames = hist.archivedGames,
                fourthDownRec = fourthRec,
                twoPointRec = twoPtRec,
                clockBurnPlan = clockPlan,
                tendencySnapshot = tendency,
                customCounters = ctrl.counters,
                recentLogs = hist.filteredLogs.take(16)
            )
        }
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GameDayUiState()
        )

    private fun stageUndoSnapshot(previous: GameSessionEntity, label: String) {
        undoSnapshotFlow.value = UndoStepSnapshot(previousSession = previous, actionLabel = label)
        undoTimeoutJob?.cancel()
        undoTimeoutJob = viewModelScope.launch {
            delay(4_000L)
            undoSnapshotFlow.value = null
        }
    }

    fun undoLastSessionStep() {
        val snap = undoSnapshotFlow.value ?: return
        undoTimeoutJob?.cancel()
        undoSnapshotFlow.value = null
        viewModelScope.launch {
            gameDayRepo.updateSession(snap.previousSession)
        }
    }

    fun selectTab(tab: GameDayThumbDeckTab) {
        selectedTabFlow.value = tab
        viewModelScope.launch { prefsRepo.setLastGameDayTab(tab.name) }
    }

    fun selectShell(shell: CoverageShell) {
        selectedShellFlow.value = shell
    }

    fun selectPlayCategory(category: PlayCategory) {
        selectedCategoryFlow.value = category
    }

    fun selectOppPersonnel(personnel: OpponentPersonnelGroup) {
        oppPersonnelFlow.value = personnel
    }

    fun selectDefPressure(pressure: DefensivePressurePackage) {
        defPressureFlow.value = pressure
    }

    fun selectOppThreat(threat: OpponentThreatTell) {
        oppThreatFlow.value = threat
    }

    fun toggleAutoAdvanceSpot() {
        autoAdvanceSpotFlow.value = !autoAdvanceSpotFlow.value
    }

    fun toggleOnlyStarredMoneyPlays() {
        onlyStarredPlaysFlow.value = !onlyStarredPlaysFlow.value
    }

    /**
     * Fast 4-field Team Profile setup without forcing an immediate live in-game session.
     */
    fun saveTeamProfileOnly(
        teamName: String,
        conferenceOrDiv: String,
        seasonYear: Int,
        weekNumber: Int,
        offensivePlaybook: String = "",
        defensivePlaybook: String = "",
        teamLogoPath: String? = null,
        stadiumBannerPath: String? = null,
        wordmarkBannerPath: String? = null,
        customPrimaryHex: Long? = null,
        customSecondaryHex: Long? = null
    ) {
        val activeGame = uiState.value.activeGame
        viewModelScope.launch {
            gameDayRepo.ensureOrSaveProgram(
                gameTitle = activeGame,
                teamName = teamName,
                seasonYear = seasonYear,
                weekNumber = weekNumber,
                conferenceOrDivision = conferenceOrDiv,
                offensivePlaybook = offensivePlaybook,
                defensivePlaybook = defensivePlaybook,
                teamLogoPath = teamLogoPath,
                stadiumBannerPath = stadiumBannerPath,
                wordmarkBannerPath = wordmarkBannerPath,
                customPrimaryHex = customPrimaryHex,
                customSecondaryHex = customSecondaryHex
            )
            statusBannerFlow.value = "Updated ${teamName.ifBlank { "My Team" }} profile."
        }
    }

    /**
     * [W015.2] Updates or clears the 16:9 Stadium & Gameday Hero Banner photo for the active program.
     */
    fun updateProgramStadiumBanner(bannerPath: String) {
        val state = uiState.value
        val activeGame = state.activeGame
        val prog = state.program
        viewModelScope.launch {
            gameDayRepo.ensureOrSaveProgram(
                gameTitle = activeGame,
                teamName = prog?.teamName ?: "My Team",
                seasonYear = prog?.seasonYear ?: 2027,
                weekNumber = prog?.weekNumber ?: 1,
                conferenceOrDivision = prog?.conferenceOrDivision.orEmpty(),
                offensivePlaybook = prog?.offensivePlaybook.orEmpty(),
                defensivePlaybook = prog?.defensivePlaybook.orEmpty(),
                stadiumBannerPath = bannerPath
            )
            statusBannerFlow.value = if (bannerPath.isBlank()) "Removed stadium banner photo." else "Updated stadium banner photo."
        }
    }

    /**
     * [W015.5] Appends 1–3 imported highlight photos onto a completed or active GameSessionEntity.
     */
    fun attachHighlightPhotosToGame(gameSession: GameSessionEntity, newPaths: List<String>) {
        if (newPaths.isEmpty()) return
        val existing = com.sidelineiq.app.core.media.SidelineMediaStore.decodePhotoPathList(gameSession.highlightPhotoPaths)
        val merged = com.sidelineiq.app.core.media.SidelineMediaStore.encodePhotoPathList(existing + newPaths)
        viewModelScope.launch {
            gameDayRepo.updateSession(gameSession.copy(highlightPhotoPaths = merged))
        }
    }

    fun removeHighlightPhotoFromGame(gameSession: GameSessionEntity, targetPath: String) {
        val remaining = com.sidelineiq.app.core.media.SidelineMediaStore
            .decodePhotoPathList(gameSession.highlightPhotoPaths)
            .filterNot { it == targetPath }
        val encoded = com.sidelineiq.app.core.media.SidelineMediaStore.encodePhotoPathList(remaining)
        viewModelScope.launch {
            gameDayRepo.updateSession(gameSession.copy(highlightPhotoPaths = encoded))
        }
    }

    /**
     * Fast 4-second Game Result Logger from Home Dashboard or Schedule & Recaps:
     * logs the completed game score + recap note + optional 1–3 highlight photos directly into Schedule, Season W-L Record, and Spreadsheets!
     */
    fun quickLogCompletedGame(
        opponentName: String,
        myScore: Int,
        oppScore: Int,
        recapNote: String,
        highlightPaths: List<String> = emptyList()
    ) {
        val state = uiState.value
        val game = state.activeGame
        val existingProg = state.program
        viewModelScope.launch {
            val progId = existingProg?.id ?: gameDayRepo.ensureOrSaveProgram(
                gameTitle = game,
                teamName = "My Team",
                seasonYear = 2027,
                weekNumber = 1,
                conferenceOrDivision = "",
                offensivePlaybook = "",
                defensivePlaybook = ""
            )
            val freshProg = gameDayRepo.getActiveProgramOnce(game)
            val wk = freshProg?.weekNumber ?: (state.archivedScheduleGames.size + 1)
            val cleanOpp = opponentName.trim().ifBlank { "Opponent" }
            val resultTag = when {
                myScore > oppScore -> "Win ($myScore-$oppScore)"
                myScore < oppScore -> "Loss ($myScore-$oppScore)"
                else -> "Tie ($myScore-$oppScore)"
            }
            val headline = if (recapNote.isNotBlank()) {
                "$resultTag vs $cleanOpp | ${recapNote.trim()}"
            } else {
                "$resultTag vs $cleanOpp in Week $wk"
            }
            val encodedHighlights = com.sidelineiq.app.core.media.SidelineMediaStore.encodePhotoPathList(highlightPaths)

            gameDayRepo.startNewOrUpdateSession(
                GameSessionEntity(
                    programId = progId,
                    opponentName = cleanOpp,
                    myScore = myScore.coerceAtLeast(0),
                    oppScore = oppScore.coerceAtLeast(0),
                    quarter = 4,
                    clockSecondsRemaining = 0,
                    myTimeouts = 0,
                    oppTimeouts = 0,
                    isArchivedCompletedGame = true,
                    completedRecapHeadline = headline,
                    sessionWeekNumber = wk,
                    highlightPhotoPaths = encodedHighlights
                )
            )

            // Sync into Career Vault Season Record & Stats Spreadsheet automatically
            val campaigns = careerVaultRepo.campaignsFlow.first()
            val linkedCamp = campaigns.firstOrNull { it.linkedSidelineGameName == game.name } ?: run {
                val created = GamingCampaignEntity(
                    campaignTitle = "${freshProg?.teamName ?: "My Team"} ${game.modeLabel}",
                    gameName = game.shortLabel,
                    linkedSidelineGameName = game.name,
                    teamOrCharacterName = freshProg?.teamName ?: "My Team",
                    currentSeasonYear = freshProg?.seasonYear ?: 2027,
                    statusLabel = "ACTIVE"
                )
                val newId = careerVaultRepo.saveCampaign(created)
                created.copy(id = newId)
            }
            val seasonYr = freshProg?.seasonYear ?: 2027
            val existingSeasons = careerVaultRepo.seasonRecordsFlow.first()
            val matchingSeason = existingSeasons.firstOrNull {
                it.campaignId == linkedCamp.id && it.seasonYear == seasonYr
            }
            val won = myScore > oppScore
            val lost = myScore < oppScore
            val tied = myScore == oppScore
            val updatedSeason = if (matchingSeason != null) {
                matchingSeason.copy(
                    wins = matchingSeason.wins + (if (won) 1 else 0),
                    losses = matchingSeason.losses + (if (lost) 1 else 0),
                    ties = matchingSeason.ties + (if (tied) 1 else 0),
                    pointsFor = matchingSeason.pointsFor + myScore,
                    pointsAgainst = matchingSeason.pointsAgainst + oppScore,
                    awardOrStorylineNotes = "Week $wk: $myScore-$oppScore vs $cleanOpp"
                )
            } else {
                DynastySeasonRecordEntity(
                    campaignId = linkedCamp.id,
                    seasonYear = seasonYr,
                    teamName = freshProg?.teamName ?: "My Team",
                    wins = if (won) 1 else 0,
                    losses = if (lost) 1 else 0,
                    ties = if (tied) 1 else 0,
                    confWins = 0,
                    confLosses = 0,
                    pointsFor = myScore,
                    pointsAgainst = oppScore,
                    postseasonResult = "",
                    wonChampionship = false,
                    recruitingOrDraftRank = "",
                    awardOrStorylineNotes = "Week $wk: $myScore-$oppScore vs $cleanOpp"
                )
            }
            careerVaultRepo.saveSeasonRecord(updatedSeason)

            if (freshProg != null) {
                gameDayRepo.ensureOrSaveProgram(
                    gameTitle = game,
                    teamName = freshProg.teamName,
                    seasonYear = freshProg.seasonYear,
                    weekNumber = (freshProg.weekNumber + 1).coerceAtMost(25),
                    conferenceOrDivision = freshProg.conferenceOrDivision,
                    offensivePlaybook = freshProg.offensivePlaybook,
                    defensivePlaybook = freshProg.defensivePlaybook,
                    teamLogoPath = freshProg.teamLogoPath
                )
            }
        }
    }

    fun stepKickerKpw(delta: Int) {
        val next = (uiState.value.kickerKpw + delta).coerceIn(70, 99)
        viewModelScope.launch { prefsRepo.setKickerKpw(next) }
    }

    fun stepStadiumWindMph(delta: Int) {
        val next = (uiState.value.stadiumWindMph + delta).coerceIn(-20, 20)
        viewModelScope.launch { prefsRepo.setStadiumWindMph(next) }
    }

    fun toggleWindAxis() {
        val next = if (uiState.value.windAxis == WindVectorAxis.HEAD_OR_TAIL) {
            WindVectorAxis.CROSSWIND
        } else {
            WindVectorAxis.HEAD_OR_TAIL
        }
        viewModelScope.launch { prefsRepo.setWindAxis(next) }
    }

    fun cycleOvertimePeriod() {
        val next = if (overtimePeriodFlow.value >= 5) 1 else overtimePeriodFlow.value + 1
        overtimePeriodFlow.value = next
    }

    fun togglePostseasonRules() {
        val next = !uiState.value.isPostseasonRules
        viewModelScope.launch { prefsRepo.setPostseasonRules(next) }
    }

    // [W012.1] Flip OFFENSE / DEFENSE possession in 1 tap and advance offensive drive number on new offensive possession
    fun togglePossession() {
        val becomingOffense = !weHavePossessionFlow.value
        weHavePossessionFlow.value = becomingOffense
        if (becomingOffense) {
            val s = uiState.value.session ?: return
            viewModelScope.launch {
                gameDayRepo.updateSession(
                    s.copy(
                        activeDriveNumber = s.activeDriveNumber + 1,
                        currentDown = 1,
                        yardsToGain = 10
                    )
                )
            }
        }
    }

    // [W011.1] & [W011.6] Start Next Drive cleanly at a chosen starting yard line (e.g. Own 25 Touchback)
    fun startNextDrive(startYardLine: Int = 25) {
        val s = uiState.value.session ?: return
        stageUndoSnapshot(s, "Drive #${s.activeDriveNumber + 1}")
        viewModelScope.launch {
            gameDayRepo.updateSession(
                s.copy(
                    activeDriveNumber = s.activeDriveNumber + 1,
                    currentDown = 1,
                    yardsToGain = 10,
                    yardLineFromOwnGoal = startYardLine.coerceIn(1, 99)
                )
            )
        }
    }

    // [W013.6] Adjust Opponent Avg Starting Field Position for Hidden-Yardage Net Differential
    fun stepOppAvgStartYardLine(delta: Int) {
        val s = uiState.value.session ?: return
        viewModelScope.launch {
            gameDayRepo.updateSession(
                s.copy(oppAvgStartYardLine = (s.oppAvgStartYardLine + delta).coerceIn(1, 99))
            )
        }
    }

    // [W012.7] Save active defensive gameplan preset for recurring division / rivalry opponent
    fun saveOpponentDefensiveGameplanPreset() {
        val state = uiState.value
        val prog = state.program ?: return
        val s = state.session ?: return
        viewModelScope.launch {
            gameDayRepo.upsertOpponentDefensivePreset(
                programId = prog.id,
                opponentName = s.opponentName,
                preferredBaseShell = state.selectedShell,
                preferredPressure = state.selectedDefPressure,
                primaryThreat = state.selectedOppThreat,
                coachingAdjustmentsNote = state.defensiveCallSheet.maddenCoachingAdjustments
            )
            statusBannerFlow.value = "Saved defensive gameplan preset for ${s.opponentName}!"
        }
    }

    /**
     * [W011.6] & [W011.7] Archives the completed game session into Dynasty Dashboard Weekly Schedule & Recaps,
     * syncs the per-drive & offensive/defensive stat summary into `Player_Game_Stats` & `Season_Ledger` in the
     * Career Vault Spreadsheets, advances Program Week #, and optionally opens a fresh matchup!
     */
    fun archiveCompletedGameAndSyncVault(nextOpponentName: String = "") {
        val state = uiState.value
        val s = state.session ?: return
        val prog = state.program
        val game = state.activeGame
        val bullets = DriveAndCoordinatorEngines.buildPostGameThreeBullets(
            session = s,
            pointsPerDrive = state.driveMomentum.pointsPerDrive,
            explosivePct = state.driveMomentum.explosivePlayRatePct,
            stuffPct = state.driveMomentum.stuffRatePct,
            offLogs = state.recentLogs.filter { !it.isDefensiveCallLog }
        )
        val recapText = bullets.joinToString(" | ")
        val wk = prog?.weekNumber ?: s.sessionWeekNumber

        viewModelScope.launch {
            // 1. Mark session archived with 3-bullet Weekly Game Recap for Dynasty Dashboard Schedule Strip
            gameDayRepo.updateSession(
                s.copy(
                    isArchivedCompletedGame = true,
                    completedRecapHeadline = recapText,
                    sessionWeekNumber = wk
                )
            )

            // 2. Sync game & drive summary into Career Vault Spreadsheets (Gaming_Dynasty_List, Season_Ledger & Player_Game_Stats)
            val campaigns = careerVaultRepo.campaignsFlow.first()
            val linkedCamp = campaigns.firstOrNull { it.linkedSidelineGameName == game.name }
                ?: run {
                    val created = GamingCampaignEntity(
                        campaignTitle = "${prog?.teamName ?: game.shortLabel} ${game.modeLabel}",
                        gameName = game.shortLabel,
                        linkedSidelineGameName = game.name,
                        teamOrCharacterName = prog?.teamName ?: "My Team",
                        currentSeasonYear = prog?.seasonYear ?: 2027,
                        statusLabel = "ACTIVE",
                        careerNotesAndGoals = "Auto-linked from Game-Day Schedule & Drive Tracker"
                    )
                    val newId = careerVaultRepo.saveCampaign(created)
                    created.copy(id = newId)
                }

            val seasonYr = prog?.seasonYear ?: linkedCamp.currentSeasonYear
            val existingSeasons = careerVaultRepo.seasonRecordsFlow.first()
            val matchingSeason = existingSeasons.firstOrNull {
                it.campaignId == linkedCamp.id && it.seasonYear == seasonYr
            }
            val won = s.myScore > s.oppScore
            val lost = s.myScore < s.oppScore
            val tied = s.myScore == s.oppScore
            val updatedSeason = if (matchingSeason != null) {
                matchingSeason.copy(
                    wins = matchingSeason.wins + (if (won) 1 else 0),
                    losses = matchingSeason.losses + (if (lost) 1 else 0),
                    ties = matchingSeason.ties + (if (tied) 1 else 0),
                    pointsFor = matchingSeason.pointsFor + s.myScore,
                    pointsAgainst = matchingSeason.pointsAgainst + s.oppScore,
                    awardOrStorylineNotes = "Wk $wk vs ${s.opponentName}: ${s.myScore}-${s.oppScore}"
                )
            } else {
                DynastySeasonRecordEntity(
                    campaignId = linkedCamp.id,
                    seasonYear = seasonYr,
                    teamName = prog?.teamName ?: linkedCamp.teamOrCharacterName,
                    wins = if (won) 1 else 0,
                    losses = if (lost) 1 else 0,
                    ties = if (tied) 1 else 0,
                    confWins = 0,
                    confLosses = 0,
                    pointsFor = s.myScore,
                    pointsAgainst = s.oppScore,
                    postseasonResult = "",
                    wonChampionship = false,
                    recruitingOrDraftRank = "",
                    awardOrStorylineNotes = "Wk $wk vs ${s.opponentName}: ${s.myScore}-${s.oppScore}"
                )
            }
            careerVaultRepo.saveSeasonRecord(updatedSeason)

            val offYards = state.driveMomentum.drives.sumOf { it.totalYards }.coerceAtLeast(0)
            careerVaultRepo.savePlayerStatLine(
                PlayerStatLineEntity(
                    campaignId = linkedCamp.id,
                    campaignTag = linkedCamp.campaignTitle,
                    seasonYear = seasonYr,
                    scopeLabel = "Wk $wk vs ${s.opponentName} (${if (won) "W" else if (lost) "L" else "T"} ${s.myScore}-${s.oppScore})",
                    playerName = "${prog?.teamName ?: "Team"} Drive Log",
                    position = "TEAM",
                    gamesPlayed = 1,
                    passYards = offYards,
                    passTouchdowns = (s.myScore / 7).coerceAtLeast(0),
                    totalTackles = state.defensiveCallSheet.totalDefensiveSnaps,
                    honorsOrNotes = "${state.driveMomentum.drives.size} Drives • ${state.driveMomentum.pointsPerDrive} PPD • ${state.driveMomentum.explosivePlayRatePct}% Expl • ${state.specialTeamsAdvisor?.hiddenYardageHeadline.orEmpty()}"
                )
            )

            // 3. Advance program week number & optionally kick off next opponent session
            if (prog != null) {
                gameDayRepo.ensureOrSaveProgram(
                    gameTitle = game,
                    teamName = prog.teamName,
                    seasonYear = prog.seasonYear,
                    weekNumber = (prog.weekNumber + 1).coerceAtMost(25),
                    conferenceOrDivision = prog.conferenceOrDivision,
                    offensivePlaybook = prog.offensivePlaybook,
                    defensivePlaybook = prog.defensivePlaybook,
                    teamLogoPath = prog.teamLogoPath
                )
                if (nextOpponentName.isNotBlank()) {
                    val preset = gameDayRepo.findOpponentDefensivePreset(prog.id, nextOpponentName)
                    preset?.let { p ->
                        selectedShellFlow.value = p.preferredBaseShell
                        DefensivePressurePackage.entries.firstOrNull { it.name == p.preferredPressureTag }?.let { defPressureFlow.value = it }
                        OpponentThreatTell.entries.firstOrNull { it.name == p.primaryThreatTag }?.let { oppThreatFlow.value = it }
                    }
                    gameDayRepo.startNewOrUpdateSession(
                        GameSessionEntity(
                            programId = prog.id,
                            opponentName = nextOpponentName.trim(),
                            myScore = 0,
                            oppScore = 0,
                            quarter = 1,
                            clockSecondsRemaining = 360,
                            myTimeouts = 3,
                            oppTimeouts = 3,
                            sessionWeekNumber = (prog.weekNumber + 1).coerceAtMost(25)
                        )
                    )
                }
            }
            statusBannerFlow.value = "Archived Wk $wk (${s.myScore}-${s.oppScore} vs ${s.opponentName}) to Dynasty Dashboard Schedule & Career Spreadsheets!"
        }
    }

    fun selectAccelClockRunoff(runoff: AcceleratedClockRunoff) {
        viewModelScope.launch { prefsRepo.setAccelClockRunoff(runoff) }
    }

    fun toggleSituationalLogFilter() {
        filterBySituationFlow.value = !filterBySituationFlow.value
    }

    fun saveProgramAndMatchup(
        teamName: String,
        seasonYear: Int,
        weekNumber: Int,
        conferenceOrDiv: String,
        offPlaybook: String,
        defPlaybook: String,
        opponentName: String,
        myScore: Int,
        oppScore: Int,
        quarter: Int,
        clockMinutes: Int,
        clockSeconds: Int,
        myTimeouts: Int,
        oppTimeouts: Int,
        wearAndTearNote: String,
        startFreshSession: Boolean,
        teamLogoPath: String? = null
    ) {
        val activeGame = uiState.value.activeGame
        val existingSession = uiState.value.session
        viewModelScope.launch {
            val programId = gameDayRepo.ensureOrSaveProgram(
                gameTitle = activeGame,
                teamName = teamName,
                seasonYear = seasonYear,
                weekNumber = weekNumber,
                conferenceOrDivision = conferenceOrDiv,
                offensivePlaybook = offPlaybook,
                defensivePlaybook = defPlaybook,
                teamLogoPath = teamLogoPath
            )
            // [W012.7] Auto-load saved defensive preset when matching a recurring rivalry / division opponent!
            val preset = gameDayRepo.findOpponentDefensivePreset(programId, opponentName)
            if (preset != null) {
                selectedShellFlow.value = preset.preferredBaseShell
                DefensivePressurePackage.entries.firstOrNull { it.name == preset.preferredPressureTag }?.let { defPressureFlow.value = it }
                OpponentThreatTell.entries.firstOrNull { it.name == preset.primaryThreatTag }?.let { oppThreatFlow.value = it }
                statusBannerFlow.value = "Loaded saved defensive preset for ${preset.opponentDisplayName} (${preset.preferredBaseShell.shortLabel})!"
            }

            val totalSeconds = (clockMinutes.coerceIn(0, 15) * 60) + clockSeconds.coerceIn(0, 59)
            val sessionToSave = GameSessionEntity(
                id = if (startFreshSession || existingSession == null) 0L else existingSession.id,
                programId = programId,
                opponentName = opponentName.trim().ifBlank { "Opponent" },
                myScore = myScore.coerceAtLeast(0),
                oppScore = oppScore.coerceAtLeast(0),
                quarter = quarter.coerceIn(1, 5),
                clockSecondsRemaining = totalSeconds,
                myTimeouts = myTimeouts.coerceIn(0, 3),
                oppTimeouts = oppTimeouts.coerceIn(0, 3),
                currentDown = if (startFreshSession) 1 else (existingSession?.currentDown ?: 1),
                yardsToGain = if (startFreshSession) 10 else (existingSession?.yardsToGain ?: 10),
                yardLineFromOwnGoal = if (startFreshSession) 25 else (existingSession?.yardLineFromOwnGoal ?: 25),
                currentHash = existingSession?.currentHash ?: HashMark.MIDDLE,
                wearAndTearSubAlert = wearAndTearNote.trim(),
                activeDriveNumber = if (startFreshSession) 1 else (existingSession?.activeDriveNumber ?: 1),
                oppAvgStartYardLine = existingSession?.oppAvgStartYardLine ?: 25,
                sessionWeekNumber = weekNumber.coerceIn(0, 25)
            )
            gameDayRepo.startNewOrUpdateSession(sessionToSave)
        }
    }

    fun addCustomPlaybookCounter(
        shell: CoverageShell,
        zone: FieldZone,
        formation: String,
        playName: String,
        readNote: String,
        winRatePct: Int,
        audibleSlot: AudibleSlot = AudibleSlot.SQUARE_X,
        hotRouteShorthand: String = "",
        isStarredBreadAndButter: Boolean = false
    ) {
        val activeGame = uiState.value.activeGame
        viewModelScope.launch {
            gameDayRepo.savePlaybookCounter(
                gameTitle = activeGame,
                targetShell = shell,
                preferredZone = zone,
                formationName = formation,
                playName = playName,
                primaryReadAndHotRoute = readNote,
                winRatePct = winRatePct,
                audibleSlot = audibleSlot,
                hotRouteShorthand = hotRouteShorthand,
                isStarredBreadAndButter = isStarredBreadAndButter
            )
        }
    }

    fun toggleStarPlaybookCounter(note: PlaybookCounterNoteEntity) {
        viewModelScope.launch {
            gameDayRepo.toggleStarredPlaybookCounter(note)
        }
    }

    fun buildExportedPlaybookPackJson(): String =
        DriveAndCoordinatorEngines.exportPlaybookCounterPackJson(uiState.value.customCounters)

    fun importPlaybookPackFromJson(rawJson: String) {
        val activeGame = uiState.value.activeGame
        viewModelScope.launch {
            runCatching {
                gameDayRepo.importPlaybookCounterPack(activeGame, rawJson)
            }.onSuccess { count ->
                statusBannerFlow.value = "Imported $count custom playbook counter(s) into ${activeGame.shortLabel}!"
            }.onFailure { err ->
                statusBannerFlow.value = "Playbook JSON import error: ${err.message}"
            }
        }
    }

    fun deletePlaybookCounter(note: PlaybookCounterNoteEntity) {
        viewModelScope.launch { gameDayRepo.deletePlaybookCounter(note) }
    }

    fun deletePlayLog(log: PlayCallLogEntity) {
        viewModelScope.launch { gameDayRepo.deletePlayLog(log) }
    }

    fun stepYardsToGain(delta: Int) {
        val current = uiState.value.session ?: return
        stageUndoSnapshot(current, "Distance ${if (delta > 0) "+$delta" else "$delta"} yd")
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(yardsToGain = (current.yardsToGain + delta).coerceIn(1, 30))
            )
        }
    }

    fun stepFieldPosition(deltaYards: Int) {
        val current = uiState.value.session ?: return
        stageUndoSnapshot(current, "Ball Spot ${if (deltaYards > 0) "+$deltaYards" else "$deltaYards"} yds")
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(yardLineFromOwnGoal = (current.yardLineFromOwnGoal + deltaYards).coerceIn(1, 99))
            )
        }
    }

    fun cycleDown() {
        val current = uiState.value.session ?: return
        val nextDown = if (current.currentDown >= 4) 1 else current.currentDown + 1
        stageUndoSnapshot(current, "Down -> $nextDown")
        viewModelScope.launch {
            gameDayRepo.updateSession(current.copy(currentDown = nextDown))
        }
    }

    fun cycleQuarter() {
        val current = uiState.value.session ?: return
        val nextQ = if (current.quarter >= 5) 1 else current.quarter + 1
        stageUndoSnapshot(current, "Quarter -> ${if (nextQ == 5) "OT" else "Q$nextQ"}")
        viewModelScope.launch {
            gameDayRepo.updateSession(current.copy(quarter = nextQ))
        }
    }

    fun cycleHash() {
        val current = uiState.value.session ?: return
        val hashes = HashMark.entries
        val next = hashes[(hashes.indexOf(current.currentHash) + 1) % hashes.size]
        stageUndoSnapshot(current, "Hash -> ${next.label}")
        viewModelScope.launch {
            gameDayRepo.updateSession(current.copy(currentHash = next))
        }
    }

    fun stepScore(isMyTeam: Boolean, delta: Int) {
        val current = uiState.value.session ?: return
        val teamTag = if (isMyTeam) "My Score" else "Opp Score"
        stageUndoSnapshot(current, "$teamTag ${if (delta > 0) "+$delta" else "$delta"}")
        viewModelScope.launch {
            val updated = if (isMyTeam) {
                current.copy(myScore = (current.myScore + delta).coerceAtLeast(0))
            } else {
                current.copy(oppScore = (current.oppScore + delta).coerceAtLeast(0))
            }
            gameDayRepo.updateSession(updated)
        }
    }

    fun stepClockSeconds(deltaSeconds: Int) {
        val current = uiState.value.session ?: return
        stageUndoSnapshot(current, "Clock ${if (deltaSeconds > 0) "+${deltaSeconds}s" else "${deltaSeconds}s"}")
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(clockSecondsRemaining = (current.clockSecondsRemaining + deltaSeconds).coerceIn(0, 900))
            )
        }
    }

    fun stepMyTimeouts(delta: Int) {
        val current = uiState.value.session ?: return
        stageUndoSnapshot(current, "My TO ${if (delta > 0) "+$delta" else "$delta"}")
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(myTimeouts = (current.myTimeouts + delta).coerceIn(0, 3))
            )
        }
    }

    fun stepOppTimeouts(delta: Int) {
        val current = uiState.value.session ?: return
        stageUndoSnapshot(current, "Opp TO ${if (delta > 0) "+$delta" else "$delta"}")
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(oppTimeouts = (current.oppTimeouts + delta).coerceIn(0, 3))
            )
        }
    }

    fun toggleChecklistFlag(index: Int) {
        val current = uiState.value.session ?: return
        viewModelScope.launch {
            val updated = when (index) {
                0 -> current.copy(halftimeTurnoversChecked = !current.halftimeTurnoversChecked)
                1 -> current.copy(halftimePressureChecked = !current.halftimePressureChecked)
                2 -> current.copy(halftimeRunPassChecked = !current.halftimeRunPassChecked)
                else -> current.copy(halftimeWearAndTearChecked = !current.halftimeWearAndTearChecked)
            }
            gameDayRepo.updateSession(updated)
        }
    }

    /**
     * [W011.5] & [W012.1]–[W012.4] Logs either an Offensive snap or a Defensive Call-Sheet snap,
     * and when [explicitYards] is provided (via quick-yardage wheel or text box) on Offense with
     * auto-advance enabled, automatically advances ball spot & down/distance!
     */
    fun quickLogPlay(outcomeTag: PlayOutcomeTag, customPlayCallText: String = "", customYards: Int? = null) {
        val state = uiState.value
        val session = state.session ?: return
        val isDefense = !state.weHavePossession
        val conceptName = customPlayCallText.trim().ifBlank {
            if (isDefense) {
                "${state.selectedShell.shortLabel} (${state.selectedDefPressure.label})"
            } else {
                state.tendencySnapshot?.topCounterConcept?.substringBefore(" (")
                    ?: "${state.selectedCategory.label} Concept"
            }
        }
        val yards = customYards ?: when (outcomeTag) {
            PlayOutcomeTag.WORKED -> if (isDefense) -2 else session.yardsToGain + 2
            PlayOutcomeTag.NEUTRAL -> 2
            PlayOutcomeTag.BURNED_PRESSURE -> if (isDefense) 14 else -5
            PlayOutcomeTag.BURNED_COVERAGE -> if (isDefense) 16 else 0
            PlayOutcomeTag.TURNOVER -> -10
        }
        viewModelScope.launch {
            gameDayRepo.logPlayOutcome(
                session = session,
                playConcept = conceptName,
                playCategory = state.selectedCategory,
                opponentShell = state.selectedShell,
                yardsGained = yards,
                outcomeTag = outcomeTag,
                driveNumber = session.activeDriveNumber,
                isDefensiveCallLog = isDefense,
                oppPersonnel = state.selectedOppPersonnel,
                defPressure = state.selectedDefPressure,
                oppThreat = state.selectedOppThreat
            )
            // [W011.5] Auto-advance ball spot and down/distance when logging offensive play with explicit yardage
            if (!isDefense && customYards != null && state.autoAdvanceSpotOnPlayLog) {
                stageUndoSnapshot(session, "Snap ${if (customYards >= 0) "+$customYards" else "$customYards"} yds")
                val adv = DriveAndCoordinatorEngines.advanceBallSpotAndDownDistance(session, customYards)
                gameDayRepo.updateSession(adv.updatedSession)
            }
        }
    }

    private data class EnvSettings(
        val kpw: Int,
        val windMph: Int,
        val windAxis: WindVectorAxis,
        val isPostseason: Boolean,
        val accelRunoff: AcceleratedClockRunoff
    )

    private data class Wave11To14Toggles(
        val autoAdvanceSpot: Boolean,
        val oppPersonnel: OpponentPersonnelGroup,
        val defPressure: DefensivePressurePackage,
        val oppThreat: OpponentThreatTell,
        val onlyStarredPlays: Boolean,
        val statusBanner: String?
    )

    private data class LocalDeckControls(
        val tab: GameDayThumbDeckTab,
        val shell: CoverageShell,
        val category: PlayCategory,
        val otPeriod: Int,
        val weHavePossession: Boolean,
        val filterBySituation: Boolean,
        val counters: List<PlaybookCounterNoteEntity>,
        val undoLabel: String?,
        val w14: Wave11To14Toggles
    )

    private data class LogsAndHistoryBundle(
        val allSessionLogs: List<PlayCallLogEntity>,
        val filteredLogs: List<PlayCallLogEntity>,
        val archivedGames: List<GameSessionEntity>,
        val opponentPresets: List<OpponentDefensivePresetEntity>
    )

    companion object {
        fun factory(
            prefsRepo: CoachPreferencesRepository,
            gameDayRepo: GameDayRepository,
            careerVaultRepo: CareerVaultRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GameDayViewModel(prefsRepo, gameDayRepo, careerVaultRepo) as T
            }
        }
    }
}
