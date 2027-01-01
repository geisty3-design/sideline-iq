package com.sidelineiq.app.feature.cfb27

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.DynastyRepository
import com.sidelineiq.app.domain.cfb27.DynastyAndRecruitingEngines
import com.sidelineiq.app.domain.cfb27.DynastyBudgetSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CfbDynastyDeckTab(val label: String) {
    BLUEPRINT_BUDGET("Blueprint Pts"),
    SMART_NIL("Smart NIL"),
    RECRUITING_FUNNEL("5-Stage Funnel")
}

@Immutable
data class CfbDynastyUiState(
    val selectedTab: CfbDynastyDeckTab = CfbDynastyDeckTab.RECRUITING_FUNNEL,
    val stageFilter: RecruitStage? = null,
    val budget: DynastyBudgetEntity? = null,
    val budgetSummary: DynastyBudgetSummary? = null,
    val nilValuations: List<NilValuationEntity> = emptyList(),
    val floorInflationAlertsCount: Int = 0,
    val recruits: List<CfbRecruitEntity> = emptyList(),
    val totalWeeklyHoursUsed: Int = 0,
    val highFlipRiskRecruits: List<CfbRecruitEntity> = emptyList()
)

class CfbDynastyViewModel(
    private val prefsRepo: CoachPreferencesRepository,
    private val dynastyRepo: DynastyRepository
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(CfbDynastyDeckTab.RECRUITING_FUNNEL)
    private val stageFilterFlow = MutableStateFlow<RecruitStage?>(null)

    init {
        // [W001.6] Restore persisted CFB sub-tab
        viewModelScope.launch {
            val saved = prefsRepo.lastCfbTabFlow.first()
            CfbDynastyDeckTab.entries.firstOrNull { it.name == saved }?.let {
                selectedTabFlow.value = it
            }
        }
    }

    val uiState: StateFlow<CfbDynastyUiState> = combine(
        selectedTabFlow,
        stageFilterFlow,
        dynastyRepo.activeBudgetFlow.distinctUntilChanged(),
        dynastyRepo.nilValuationsFlow.distinctUntilChanged(),
        dynastyRepo.recruitsFlow.distinctUntilChanged()
    ) { tab, filter, budget, nils, allRecruits ->
        val summary = budget?.let { DynastyAndRecruitingEngines.summarizeBudget(it) }
        val nilAlerts = nils.count { it.riskLevel == NilRiskLevel.FLOOR_INFLATION_ALERT }
        val flipRisks = allRecruits.filter { it.flipRiskLevel == FlipRiskLevel.HIGH_FLIP_ALERT }
        val hoursUsed = allRecruits.sumOf { it.weeklyHoursAllocated }
        val filtered = if (filter == null) allRecruits else allRecruits.filter { it.stage == filter }

        CfbDynastyUiState(
            selectedTab = tab,
            stageFilter = filter,
            budget = budget,
            budgetSummary = summary,
            nilValuations = nils,
            floorInflationAlertsCount = nilAlerts,
            recruits = filtered,
            totalWeeklyHoursUsed = hoursUsed,
            highFlipRiskRecruits = flipRisks
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CfbDynastyUiState()
        )

    fun selectTab(tab: CfbDynastyDeckTab) {
        selectedTabFlow.value = tab
        viewModelScope.launch { prefsRepo.setLastCfbTab(tab.name) }
    }

    fun selectStageFilter(stage: RecruitStage?) {
        stageFilterFlow.value = stage
    }

    fun saveDynastyBudget(
        seasonYear: Int,
        totalPoints: Int,
        staffPts: Int,
        supportPts: Int,
        facilitiesPts: Int,
        equipmentPts: Int,
        recruitingNilPts: Int,
        retentionNilPts: Int,
        staffBuffSummary: String
    ) {
        val existingId = uiState.value.budget?.id ?: 0L
        viewModelScope.launch {
            dynastyRepo.createOrUpdateBudget(
                existingId = existingId,
                seasonYear = seasonYear,
                totalPoints = totalPoints,
                staffPts = staffPts,
                supportPts = supportPts,
                facilitiesPts = facilitiesPts,
                equipmentPts = equipmentPts,
                recruitingNilPts = recruitingNilPts,
                retentionNilPts = retentionNilPts,
                staffBuffSummary = staffBuffSummary
            )
        }
    }

    fun stepBudgetBucket(bucketIndex: Int, deltaPts: Int) {
        val b = uiState.value.budget ?: return
        val updated = when (bucketIndex) {
            0 -> b.copy(coordinatorStaffPts = (b.coordinatorStaffPts + deltaPts).coerceAtLeast(0))
            1 -> b.copy(facilitiesTierPts = (b.facilitiesTierPts + deltaPts).coerceAtLeast(0))
            2 -> b.copy(recruitingNilPts = (b.recruitingNilPts + deltaPts).coerceAtLeast(0))
            else -> b.copy(rosterRetentionNilPts = (b.rosterRetentionNilPts + deltaPts).coerceAtLeast(0))
        }
        viewModelScope.launch { dynastyRepo.updateBudget(updated) }
    }

    fun addNilPlayer(
        name: String,
        position: String,
        isReturning: Boolean,
        ovrLabel: String,
        expectedK: Int,
        offeredK: Int
    ) {
        viewModelScope.launch {
            dynastyRepo.addNilValuation(name, position, isReturning, ovrLabel, expectedK, offeredK)
        }
    }

    fun stepNilOffer(item: NilValuationEntity, deltaThousands: Int) {
        viewModelScope.launch {
            dynastyRepo.updateNilOffer(item, item.offeredNilThousands + deltaThousands)
        }
    }

    fun deleteNilPlayer(item: NilValuationEntity) {
        viewModelScope.launch { dynastyRepo.deleteNilValuation(item) }
    }

    fun addRecruit(
        fullName: String,
        position: String,
        starRating: Int,
        archetype: String,
        stage: RecruitStage,
        weeklyHours: Int,
        maxHoursCap: Int,
        pipelineTier: Int,
        dealbreakerName: String,
        myGrade: SchoolGrade,
        reqGrade: SchoolGrade,
        pitchName: String,
        m1: SchoolGrade,
        m2: SchoolGrade,
        m3: SchoolGrade,
        knownCount: Int,
        rival: String,
        leadMarginPts: Int
    ) {
        viewModelScope.launch {
            dynastyRepo.addCustomRecruit(
                fullName = fullName,
                position = position,
                starRating = starRating,
                archetype = archetype,
                stage = stage,
                weeklyHours = weeklyHours,
                maxHoursCap = maxHoursCap,
                pipelineTier = pipelineTier,
                dealbreakerName = dealbreakerName,
                myDealbreakerGrade = myGrade,
                requiredDealbreakerGrade = reqGrade,
                pitchName = pitchName,
                motivator1 = m1,
                motivator2 = m2,
                motivator3 = m3,
                knownMotivators = knownCount,
                rivalSchool = rival,
                leadMarginPts = leadMarginPts
            )
        }
    }

    fun stepRecruitStage(recruit: CfbRecruitEntity, deltaStage: Int) {
        viewModelScope.launch {
            dynastyRepo.advanceOrRevertRecruitStage(recruit, deltaStage)
        }
    }

    fun stepRecruitHours(recruit: CfbRecruitEntity, deltaHours: Int) {
        viewModelScope.launch {
            dynastyRepo.adjustRecruitWeeklyHours(recruit, deltaHours)
        }
    }

    fun toggleMaddenDraftTag(recruit: CfbRecruitEntity) {
        viewModelScope.launch {
            dynastyRepo.toggleGraduatingMaddenStoryline(recruit)
        }
    }

    fun deleteRecruit(recruit: CfbRecruitEntity) {
        viewModelScope.launch { dynastyRepo.deleteRecruit(recruit) }
    }

    companion object {
        fun factory(
            prefsRepo: CoachPreferencesRepository,
            dynastyRepo: DynastyRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CfbDynastyViewModel(prefsRepo, dynastyRepo) as T
            }
        }
    }
}
