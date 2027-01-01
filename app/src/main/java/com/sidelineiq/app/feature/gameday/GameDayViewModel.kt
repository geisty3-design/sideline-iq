package com.sidelineiq.app.feature.gameday

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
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
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class GameDayThumbDeckTab(val label: String) {
    SITUATIONAL_4TH("4th & 2-Pt"),
    CLOCK_MATH("Clock & Kneel"),
    SHELL_TRACKER("Shell & Log"),
    BREAK_CHECKLIST("Break / W&T")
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
                selectedCategory = sel.category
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
            // Assume scoring a 6-pt TD from current state to advise whether next TD needs 2-Pt or PAT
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
                recentLogs = logs.take(8)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GameDayUiState()
    )

    fun selectTab(tab: GameDayThumbDeckTab) {
        selectedTabFlow.value = tab
    }

    fun selectShell(shell: CoverageShell) {
        selectedShellFlow.value = shell
    }

    fun selectPlayCategory(category: PlayCategory) {
        selectedCategoryFlow.value = category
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

    fun quickLogPlay(outcomeTag: PlayOutcomeTag) {
        val state = uiState.value
        val session = state.session ?: return
        val counterTitle = state.tendencySnapshot?.topCounterConcept?.substringBefore(" (")
            ?: "${state.selectedCategory.label} Concept"
        val estimatedYards = when (outcomeTag) {
            PlayOutcomeTag.WORKED -> session.yardsToGain + 3
            PlayOutcomeTag.NEUTRAL -> 2
            PlayOutcomeTag.BURNED_PRESSURE -> -6
            PlayOutcomeTag.BURNED_COVERAGE -> 0
            PlayOutcomeTag.TURNOVER -> -10
        }
        viewModelScope.launch {
            gameDayRepo.logPlayOutcome(
                session = session,
                playConcept = counterTitle,
                playCategory = state.selectedCategory,
                opponentShell = state.selectedShell,
                yardsGained = estimatedYards,
                outcomeTag = outcomeTag
            )
        }
    }

    private data class QuadSelection(
        val tab: GameDayThumbDeckTab,
        val shell: CoverageShell,
        val category: PlayCategory,
        val counters: List<com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity>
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
