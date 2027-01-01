package com.sidelineiq.app.feature.gameday

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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

data class GameDayUiState(
    val activeGame: GameTitle = GameTitle.CFB_27,
    val program: CoachProgramEntity? = null,
    val session: GameSessionEntity? = null,
    val selectedTab: GameDayThumbDeckTab = GameDayThumbDeckTab.SITUATIONAL_4TH,
    val selectedShell: CoverageShell = CoverageShell.COVER_3_SKY,
    val selectedCategory: PlayCategory = PlayCategory.DROPBACK_PASS,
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
    }

    private val activeSessionFlow = prefsRepo.activeGameFlow.flatMapLatest { game ->
        gameDayRepo.observeLatestSessionForGame(game)
    }

    private val playLogsFlow = activeSessionFlow.flatMapLatest { session ->
        if (session == null) flowOf(emptyList()) else gameDayRepo.observePlayLogsForSession(session.id)
    }

    private val countersFlow = prefsRepo.activeGameFlow.flatMapLatest { game ->
        gameDayRepo.observePlaybookCountersForGame(game)
    }

    val uiState: StateFlow<GameDayUiState> = combine(
        prefsRepo.activeGameFlow,
        activeProgramFlow,
        activeSessionFlow,
        playLogsFlow,
        combine(selectedTabFlow, selectedShellFlow, selectedCategoryFlow, countersFlow) { tab, shell, cat, counters ->
            QuadSelection(tab, shell, cat, counters)
        }
    ) { game, program, session, logs, sel ->
        if (session == null) {
            GameDayUiState(
                activeGame = game,
                program = program,
                selectedTab = sel.tab,
                selectedShell = sel.shell,
                selectedCategory = sel.category,
                customCounters = sel.counters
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
                clockSecondsRemaining = session.clockSecondsRemaining
            )
            val twoPtRec = GameDayCoachingEngines.evaluateTwoPointChart(
                scoreDiffAfterSix = scoreDiff + 6,
                quarter = session.quarter,
                clockSecondsRemaining = session.clockSecondsRemaining
            )
            val clockPlan = GameDayCoachingEngines.calculateClockBurn(
                gameTitle = game,
                leadPoints = scoreDiff,
                clockSecondsRemaining = session.clockSecondsRemaining,
                oppTimeouts = session.oppTimeouts,
                currentDown = session.currentDown
            )
            val tendency = GameDayCoachingEngines.analyzeTendenciesAndMatchCounter(
                activeShellSelection = sel.shell,
                currentYardLine = session.yardLineFromOwnGoal,
                logs = logs,
                counters = sel.counters
            )
            GameDayUiState(
                activeGame = game,
                program = program,
                session = session,
                selectedTab = sel.tab,
                selectedShell = sel.shell,
                selectedCategory = sel.category,
                fourthDownRec = fourthRec,
                twoPointRec = twoPtRec,
                clockBurnPlan = clockPlan,
                tendencySnapshot = tendency,
                customCounters = sel.counters,
                recentLogs = logs.take(12)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GameDayUiState()
    )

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
        startFreshSession: Boolean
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
                defensivePlaybook = defPlaybook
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
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(yardsToGain = (current.yardsToGain + delta).coerceIn(1, 30))
            )
        }
    }

    fun stepFieldPosition(deltaYards: Int) {
        val current = uiState.value.session ?: return
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(yardLineFromOwnGoal = (current.yardLineFromOwnGoal + deltaYards).coerceIn(1, 99))
            )
        }
    }

    fun cycleDown() {
        val current = uiState.value.session ?: return
        val nextDown = if (current.currentDown >= 4) 1 else current.currentDown + 1
        viewModelScope.launch {
            gameDayRepo.updateSession(current.copy(currentDown = nextDown))
        }
    }

    fun cycleQuarter() {
        val current = uiState.value.session ?: return
        val nextQ = if (current.quarter >= 5) 1 else current.quarter + 1
        viewModelScope.launch {
            gameDayRepo.updateSession(current.copy(quarter = nextQ))
        }
    }

    fun cycleHash() {
        val current = uiState.value.session ?: return
        val hashes = HashMark.entries
        val next = hashes[(hashes.indexOf(current.currentHash) + 1) % hashes.size]
        viewModelScope.launch {
            gameDayRepo.updateSession(current.copy(currentHash = next))
        }
    }

    fun stepScore(isMyTeam: Boolean, delta: Int) {
        val current = uiState.value.session ?: return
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
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(clockSecondsRemaining = (current.clockSecondsRemaining + deltaSeconds).coerceIn(0, 900))
            )
        }
    }

    fun stepMyTimeouts(delta: Int) {
        val current = uiState.value.session ?: return
        viewModelScope.launch {
            gameDayRepo.updateSession(
                current.copy(myTimeouts = (current.myTimeouts + delta).coerceIn(0, 3))
            )
        }
    }

    fun stepOppTimeouts(delta: Int) {
        val current = uiState.value.session ?: return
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

    private data class QuadSelection(
        val tab: GameDayThumbDeckTab,
        val shell: CoverageShell,
        val category: PlayCategory,
        val counters: List<PlaybookCounterNoteEntity>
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
