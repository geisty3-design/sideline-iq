package com.sidelineiq.app.feature.madden27

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.WebhookSyncCursorEntity
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.MaddenFranchiseRepository
import com.sidelineiq.app.domain.madden27.MaddenCapAndDraftEngines
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class MaddenOfficeDeckTab(val label: String) {
    CAP_STRATEGIST("Cap & Roster"),
    DRAFT_BOARD("Draft & CFB"),
    WEBHOOK_SYNC("EA Webhook")
}

@Immutable
data class MaddenFranchiseUiState(
    val selectedTab: MaddenOfficeDeckTab = MaddenOfficeDeckTab.CAP_STRATEGIST,
    val contracts: List<MaddenPlayerContractEntity> = emptyList(),
    val baseCapSpaceMillions: Double = 0.0,
    val projectedCapSavingsMillions: Double = 0.0,
    val effectiveCapSpaceMillions: Double = 0.0,
    val regressionCliffCount: Int = 0,
    val draftProspects: List<MaddenDraftProspectEntity> = emptyList(),
    val linkedCfbStorylinesCount: Int = 0,
    val webhookCursor: WebhookSyncCursorEntity? = null,
    val lastActionBanner: String? = null
)

class MaddenFranchiseViewModel(
    private val prefsRepo: CoachPreferencesRepository,
    private val franchiseRepo: MaddenFranchiseRepository
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(MaddenOfficeDeckTab.CAP_STRATEGIST)
    private val bannerFlow = MutableStateFlow<String?>(null)

    init {
        // [W001.6] Restore persisted Madden sub-tab
        viewModelScope.launch {
            val saved = prefsRepo.lastMaddenTabFlow.first()
            MaddenOfficeDeckTab.entries.firstOrNull { it.name == saved }?.let {
                selectedTabFlow.value = it
            }
        }
    }

    val uiState: StateFlow<MaddenFranchiseUiState> = combine(
        selectedTabFlow,
        prefsRepo.maddenBaseCapMillionsFlow,
        franchiseRepo.contractsFlow.distinctUntilChanged(),
        franchiseRepo.draftBoardFlow.distinctUntilChanged(),
        combine(franchiseRepo.webhookCursorFlow.distinctUntilChanged(), bannerFlow) { cur, ban -> cur to ban }
    ) { tab, baseSpace, contracts, prospects, (cursor, banner) ->
        val sims = contracts.map { MaddenCapAndDraftEngines.simulateCapMove(it) }
        val totalSavings = ((sims.sumOf { it.netCurrentYearSavingsMillions } * 10.0).roundToInt()) / 10.0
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
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MaddenFranchiseUiState()
        )

    fun selectTab(tab: MaddenOfficeDeckTab) {
        selectedTabFlow.value = tab
        viewModelScope.launch { prefsRepo.setLastMaddenTab(tab.name) }
    }

    fun saveBaseCapSpace(capMillions: Double) {
        viewModelScope.launch { prefsRepo.setMaddenBaseCapMillions(capMillions) }
    }

    fun addContract(
        fullName: String,
        position: String,
        depthOrder: Int,
        age: Int,
        overall: Int,
        devTrait: MaddenDevTrait,
        yearsLeft: Int,
        baseSalaryM: Double,
        proratedBonusM: Double,
        deadCapM: Double
    ) {
        viewModelScope.launch {
            franchiseRepo.addCustomContract(
                fullName = fullName,
                position = position,
                depthOrder = depthOrder,
                age = age,
                overallRating = overall,
                devTrait = devTrait,
                yearsLeft = yearsLeft,
                baseSalaryMillions = baseSalaryM,
                proratedBonusMillions = proratedBonusM,
                deadCapPenaltyMillions = deadCapM
            )
        }
    }

    fun selectCapMove(contract: MaddenPlayerContractEntity, action: CapActionType) {
        viewModelScope.launch { franchiseRepo.setPlannedCapAction(contract, action) }
    }

    fun deleteContract(contract: MaddenPlayerContractEntity) {
        viewModelScope.launch { franchiseRepo.deleteContract(contract) }
    }

    fun addDraftProspect(
        fullName: String,
        college: String,
        position: String,
        archetype: String,
        projectedRound: Int,
        boardRank: Int,
        fortyDash: Double,
        combineScore: Int,
        letterGrade: String,
        notes: String
    ) {
        viewModelScope.launch {
            franchiseRepo.addCustomDraftProspect(
                fullName = fullName,
                college = college,
                position = position,
                archetype = archetype,
                projectedRound = projectedRound,
                boardRank = boardRank,
                fortyDash = fortyDash,
                combineScore = combineScore,
                letterGrade = letterGrade,
                notes = notes
            )
        }
    }

    fun deleteDraftProspect(prospect: MaddenDraftProspectEntity) {
        viewModelScope.launch { franchiseRepo.deleteDraftProspect(prospect) }
    }

    fun importGraduatingCfbStorylines() {
        viewModelScope.launch {
            val count = franchiseRepo.syncGraduatingCfbStorylinesIntoDraftBoard()
            bannerFlow.value = if (count > 0) {
                "Imported $count tagged CFB 27 player(s) onto your Draft Board!"
            } else {
                "Tag recruits in your CFB 27 Recruiting Board first to import storylines."
            }
        }
    }

    fun saveWebhookEndpoint(url: String, leagueId: String) {
        viewModelScope.launch {
            franchiseRepo.saveWebhookConfig(url, leagueId)
            bannerFlow.value = "Saved Webhook endpoint."
        }
    }

    fun triggerLiveWebhookSync() {
        viewModelScope.launch {
            bannerFlow.value = franchiseRepo.pullFromCompanionWebhook()
        }
    }

    fun importPastedRawJson(rawJson: String) {
        viewModelScope.launch {
            bannerFlow.value = franchiseRepo.pullFromCompanionWebhook(overrideRawJson = rawJson)
        }
    }

    companion object {
        fun factory(
            prefsRepo: CoachPreferencesRepository,
            franchiseRepo: MaddenFranchiseRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MaddenFranchiseViewModel(prefsRepo, franchiseRepo) as T
            }
        }
    }
}
