package com.sidelineiq.app.feature.madden27

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.WebhookSyncCursorEntity
import com.sidelineiq.app.data.repository.MaddenFranchiseRepository
import com.sidelineiq.app.domain.madden27.MaddenCapAndDraftEngines
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class MaddenOfficeDeckTab(val label: String) {
    CAP_STRATEGIST("Cap & Roster"),
    DRAFT_BOARD("Draft & CFB"),
    WEBHOOK_SYNC("EA Webhook")
}

data class MaddenFranchiseUiState(
    val selectedTab: MaddenOfficeDeckTab = MaddenOfficeDeckTab.CAP_STRATEGIST,
    val contracts: List<MaddenPlayerContractEntity> = emptyList(),
    val baseCapSpaceMillions: Double = 24.5,
    val projectedCapSavingsMillions: Double = 0.0,
    val effectiveCapSpaceMillions: Double = 24.5,
    val regressionCliffCount: Int = 0,
    val draftProspects: List<MaddenDraftProspectEntity> = emptyList(),
    val linkedCfbStorylinesCount: Int = 0,
    val webhookCursor: WebhookSyncCursorEntity? = null,
    val lastActionBanner: String? = null
)

class MaddenFranchiseViewModel(
    private val franchiseRepo: MaddenFranchiseRepository
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(MaddenOfficeDeckTab.CAP_STRATEGIST)
    private val bannerFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<MaddenFranchiseUiState> = combine(
        selectedTabFlow,
        franchiseRepo.contractsFlow,
        franchiseRepo.draftBoardFlow,
        franchiseRepo.webhookCursorFlow,
        bannerFlow
    ) { tab, contracts, prospects, cursor, banner ->
        val sims = contracts.map { MaddenCapAndDraftEngines.simulateCapMove(it) }
        val totalSavings = ((sims.sumOf { it.netCurrentYearSavingsMillions } * 10.0).roundToInt()) / 10.0
        val baseSpace = 24.5
        val effectiveSpace = (((baseSpace + totalSavings) * 10.0).roundToInt()) / 10.0
        val cliffs = sims.count { it.isRegressionCliffAlert }
        val cfbLinked = prospects.count { it.linkedCfbRecruitId != null }

        MaddenFranchiseUiState(
            selectedTab = tab,
            contracts = contracts,
            baseCapSpaceMillions = baseSpace,
            projectedCapSavingsMillions = totalSavings,
            effectiveCapSpaceMillions = effectiveSpace,
            regressionCliffCount = cliffs,
            draftProspects = prospects,
            linkedCfbStorylinesCount = cfbLinked,
            webhookCursor = cursor,
            lastActionBanner = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MaddenFranchiseUiState()
    )

    fun selectTab(tab: MaddenOfficeDeckTab) {
        selectedTabFlow.value = tab
    }

    fun selectCapMove(contract: MaddenPlayerContractEntity, action: CapActionType) {
        viewModelScope.launch {
            franchiseRepo.setPlannedCapAction(contract, action)
        }
    }

    fun importGraduatingCfbStorylines() {
        viewModelScope.launch {
            val count = franchiseRepo.syncGraduatingCfbStorylinesIntoDraftBoard()
            bannerFlow.value = if (count > 0) {
                "Imported $count graduating CFB 27 storyline player(s) onto your Madden 27 Draft Board!"
            } else {
                "All tagged CFB 27 Dynasty graduates are already linked on your Draft Board."
            }
        }
    }

    fun triggerLiveWebhookSync() {
        viewModelScope.launch {
            bannerFlow.value = franchiseRepo.pullFromCompanionWebhook()
        }
    }

    fun simulateSampleCompanionWebhookPayload() {
        val sampleJson = """
            {
              "leagueId": "EAGLES_FRANCHISE_2027",
              "exportedAtEpochMs": ${System.currentTimeMillis()},
              "rosterInfoList": [
                {
                  "rosterId": 9001,
                  "firstName": "Saquon",
                  "lastName": "Barkley",
                  "position": "HB",
                  "age": 30,
                  "playerBestOvr": 95,
                  "devTrait": 3,
                  "contractYearsLeft": 2,
                  "contractSalary": 26000000,
                  "contractBonus": 8400000,
                  "capReleasePenalty": 8400000,
                  "depthChartOrder": 1
                },
                {
                  "rosterId": 9002,
                  "firstName": "Quinyon",
                  "lastName": "Mitchell",
                  "position": "CB",
                  "age": 25,
                  "playerBestOvr": 91,
                  "devTrait": 2,
                  "contractYearsLeft": 2,
                  "contractSalary": 5200000,
                  "contractBonus": 3800000,
                  "capReleasePenalty": 3800000,
                  "depthChartOrder": 1
                }
              ]
            }
        """.trimIndent()
        viewModelScope.launch {
            bannerFlow.value = franchiseRepo.pullFromCompanionWebhook(overrideRawJson = sampleJson)
        }
    }

    companion object {
        fun factory(franchiseRepo: MaddenFranchiseRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MaddenFranchiseViewModel(franchiseRepo) as T
                }
            }
    }
}
