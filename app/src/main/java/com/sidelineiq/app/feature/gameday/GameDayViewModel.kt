package com.sidelineiq.app.feature.gameday

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.AcceleratedClockRunoff
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.core.model.WindVectorAxis
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.GameDayRepository
import com.sidelineiq.app.domain.gameday.ClockBurnPlan
import com.sidelineiq.app.domain.gameday.FourthDownRecommendation
import com.sidelineiq.app.domain.gameday.GameDayCoachingEngines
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
    SITUATIONAL_4TH("4th & 2-Pt"),
    CLOCK_MATH("Clock & Kneel"),
    SHELL_TRACKER("Shell & Log"),
    BREAK_CHECKLIST("Setup / W&T")
}

@Immutable
data class GameDayUiState(
    val activeGame: GameTitle = GameTitle.CFB_27,
    val program: CoachProgramEntity? = null,
    val session: GameSessionEntity? = null,
    val selectedTab: GameDayThumbDeckTab = GameDayThumbDeckTab.SITUATIONAL_4TH,
    val selectedShell: CoverageShell = CoverageShell.COVER_3_SKY,
    val selectedCategory: PlayCategory = PlayCategory.DROPBACK_PASS,
    // Wave 002 Kicker KPW, Wind Vector, OT Period, Postseason & 4s Undo Toast
    val kickerKpw: Int = 90,
    val stadiumWindMph: Int = 0,
    val windAxis: WindVectorAxis = WindVectorAxis.HEAD_OR_TAIL,
    val overtimePeriod: Int = 1,
    val isPostseasonRules: Boolean = false,
    val undoBannerLabel: String? = null,
    // Wave 003 Possession & Accelerated Clock Runoff
    val weHavePossession: Boolean = true,
    val accelClockRunoff: AcceleratedClockRunoff = AcceleratedClockRunoff.OFF,
    // Wave 004 Indexed Situational Filter
    val filterLogsByCurrentSituation: Boolean = false,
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
    private val gameDayRepo: GameDayRepository
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(GameDayThumbDeckTab.SITUATIONAL_4TH)
    private val selectedShellFlow = MutableStateFlow(CoverageShell.COVER_3_SKY)
    private val selectedCategoryFlow = MutableStateFlow(PlayCategory.DROPBACK_PASS)
    private val overtimePeriodFlow = MutableStateFlow(1)
    private val weHavePossessionFlow = MutableStateFlow(true)
    private val filterBySituationFlow = MutableStateFlow(false)

    // [W002.7] 4-second non-blocking 1-tap Undo snapshot for accidental score / yard-line / clock stepper taps
    private data class UndoStepSnapshot(
        val previousSession: GameSessionEntity,
        val actionLabel: String
    )
    private val undoSnapshotFlow = MutableStateFlow<UndoStepSnapshot?>(null)
    private var undoTimeoutJob: Job? = null

    init {
        // [W001.6] Restore persisted sub-deck tab from DataStore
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

    // [W004.1] Uses composite Room index (sessionId, down, fieldZone) when situational filter is toggled on
    private val playLogsFlow = combine(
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

    private val environmentPrefsFlow = combine(
        prefsRepo.kickerKpwFlow,
        prefsRepo.stadiumWindMphFlow,
        prefsRepo.windAxisFlow,
        prefsRepo.isPostseasonRulesFlow,
        prefsRepo.accelClockRunoffFlow
    ) { kpw, windMph, axis, postseason, accel ->
        EnvSettings(kpw, windMph, axis, postseason, accel)
    }.distinctUntilChanged()

    private val localControlsFlow = combine(
        combine(selectedTabFlow, selectedShellFlow, selectedCategoryFlow) { t, s, c -> Triple(t, s, c) },
        combine(overtimePeriodFlow, weHavePossessionFlow, filterBySituationFlow) { ot, poss, filt -> Triple(ot, poss, filt) },
        countersFlow,
        undoSnapshotFlow
    ) { (tab, shell, cat), (otPeriod, poss, filt), counters, undo ->
        LocalDeckControls(
            tab = tab,
            shell = shell,
            category = cat,
            otPeriod = otPeriod,
            weHavePossession = poss,
            filterBySituation = filt,
            counters = counters,
            undoLabel = undo?.actionLabel
        )
    }.distinctUntilChanged()

    val uiState: StateFlow<GameDayUiState> = combine(
        prefsRepo.activeGameFlow,
        activeProgramFlow,
        activeSessionFlow,
        playLogsFlow,
        combine(environmentPrefsFlow, localControlsFlow) { env, ctrl -> env to ctrl }
    ) { game, program, session, logs, (env, ctrl) ->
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
                logs = logs,
                counters = ctrl.counters
            )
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
                fourthDownRec = fourthRec,
                twoPointRec = twoPtRec,
                clockBurnPlan = clockPlan,
                tendencySnapshot = tendency,
                customCounters = ctrl.counters,
                recentLogs = logs.take(14)
            )
        }
    }
        .distinctUntilChanged() // [W004.4] Prevent redundant Top 40% HUD recompositions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = GameDayUiState()
        )

    private fun stageUndoSnapshot(previous: GameSessionEntity, label: String) {
        undoSnapshotFlow.value = UndoStepSnapshot(previousSession = previous, actionLabel = label)
        undoTimeoutJob?.cancel()
        undoTimeoutJob = viewModelScope.launch {
            delay(4_000L) // [W002.7] Auto-expire 1-tap undo toast after 4 seconds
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

    fun togglePossession() {
        weHavePossessionFlow.value = !weHavePossessionFlow.value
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
                currentDown = existingSession?.currentDown ?: 1,
                yardsToGain = existingSession?.yardsToGain ?: 10,
                yardLineFromOwnGoal = existingSession?.yardLineFromOwnGoal ?: 25,
                currentHash = existingSession?.currentHash ?: HashMark.MIDDLE,
                wearAndTearSubAlert = wearAndTearNote.trim()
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
        winRatePct: Int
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
                winRatePct = winRatePct
            )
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

    fun quickLogPlay(outcomeTag: PlayOutcomeTag, customPlayCallText: String = "", customYards: Int? = null) {
        val state = uiState.value
        val session = state.session ?: return
        val conceptName = customPlayCallText.trim().ifBlank {
            state.tendencySnapshot?.topCounterConcept?.substringBefore(" (")
                ?: "${state.selectedCategory.label} Concept"
        }
        val yards = customYards ?: when (outcomeTag) {
            PlayOutcomeTag.WORKED -> session.yardsToGain + 2
            PlayOutcomeTag.NEUTRAL -> 2
            PlayOutcomeTag.BURNED_PRESSURE -> -5
            PlayOutcomeTag.BURNED_COVERAGE -> 0
            PlayOutcomeTag.TURNOVER -> -10
        }
        viewModelScope.launch {
            gameDayRepo.logPlayOutcome(
                session = session,
                playConcept = conceptName,
                playCategory = state.selectedCategory,
                opponentShell = state.selectedShell,
                yardsGained = yards,
                outcomeTag = outcomeTag
            )
        }
    }

    private data class EnvSettings(
        val kpw: Int,
        val windMph: Int,
        val windAxis: WindVectorAxis,
        val isPostseason: Boolean,
        val accelRunoff: AcceleratedClockRunoff
    )

    private data class LocalDeckControls(
        val tab: GameDayThumbDeckTab,
        val shell: CoverageShell,
        val category: PlayCategory,
        val otPeriod: Int,
        val weHavePossession: Boolean,
        val filterBySituation: Boolean,
        val counters: List<PlaybookCounterNoteEntity>,
        val undoLabel: String?
    )

    companion object {
        fun factory(
            prefsRepo: CoachPreferencesRepository,
            gameDayRepo: GameDayRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GameDayViewModel(prefsRepo, gameDayRepo) as T
            }
        }
    }
}
