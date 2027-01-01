package com.sidelineiq.app.feature.cfb27

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.repository.DynastyRepository
import com.sidelineiq.app.domain.cfb27.DynastyAndRecruitingEngines
import com.sidelineiq.app.domain.cfb27.DynastyBudgetSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CfbDynastyDeckTab(val label: String) {
    BLUEPRINT_BUDGET("Blueprint Pts"),
    SMART_NIL("Smart NIL"),
    RECRUITING_FUNNEL("5-Stage Funnel")
}

data class CfbDynastyUiState(
    val selectedTab: CfbDynastyDeckTab = CfbDynastyDeckTab.RECRUITING_FUNNEL,
    val stageFilter: RecruitStage? = null, // null = All stages
    val budget: DynastyBudgetEntity? = null,
    val budgetSummary: DynastyBudgetSummary? = null,
    val nilValuations: List<NilValuationEntity> = emptyList(),
    val floorInflationAlertsCount: Int = 0,
    val recruits: List<CfbRecruitEntity> = emptyList(),
    val totalWeeklyHoursUsed: Int = 0,
    val highFlipRiskRecruits: List<CfbRecruitEntity> = emptyList()
)

class CfbDynastyViewModel(
    private val dynastyRepo: DynastyRepository
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(CfbDynastyDeckTab.RECRUITING_FUNNEL)
    private val stageFilterFlow = MutableStateFlow<RecruitStage?>(null)

    val uiState: StateFlow<CfbDynastyUiState> = combine(
        selectedTabFlow,
        stageFilterFlow,
        dynastyRepo.activeBudgetFlow,
        dynastyRepo.nilValuationsFlow,
        dynastyRepo.recruitsFlow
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
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CfbDynastyUiState()
    )

    fun selectTab(tab: CfbDynastyDeckTab) {
        selectedTabFlow.value = tab
    }

    fun selectStageFilter(stage: RecruitStage?) {
        stageFilterFlow.value = stage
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

    fun stepNilOffer(item: NilValuationEntity, deltaThousands: Int) {
        viewModelScope.launch {
            dynastyRepo.updateNilOffer(item, item.offeredNilThousands + deltaThousands)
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

    companion object {
        fun factory(dynastyRepo: DynastyRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CfbDynastyViewModel(dynastyRepo) as T
                }
            }
    }
}
