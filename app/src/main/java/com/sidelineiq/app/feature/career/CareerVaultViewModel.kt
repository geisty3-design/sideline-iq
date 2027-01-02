package com.sidelineiq.app.feature.career

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.CustomSpreadsheetRowEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.data.repository.CareerVaultRepository
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.GameDayRepository
import com.sidelineiq.app.domain.career.CareerSpreadsheetEngine
import com.sidelineiq.app.domain.career.CareerVaultSummary
import com.sidelineiq.app.domain.career.SpreadsheetTableGrid
import com.sidelineiq.app.domain.career.SpreadsheetWorkbookTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CareerVaultDeckTab(val label: String) {
    GAMING_AND_DYNASTY_LIST("Gaming & Dynasties"),
    PLAYER_AND_GAME_STATS("Player & Game Stats"),
    SPREADSHEET_STUDIO("Spreadsheets & CSV")
}

enum class StatCategoryFilter(val label: String) {
    ALL("All Stats"),
    PASSING("Passing"),
    RUSH_REC("Rush / Rec"),
    DEFENSE_ST("Defense / ST")
}

@Immutable
data class CareerVaultUiState(
    val selectedTab: CareerVaultDeckTab = CareerVaultDeckTab.GAMING_AND_DYNASTY_LIST,
    val statusFilter: String? = null,
    val statFilter: StatCategoryFilter = StatCategoryFilter.ALL,
    val selectedWorkbookTab: SpreadsheetWorkbookTab = SpreadsheetWorkbookTab.GAMING_DYNASTY_LIST,
    val activeCustomSheetName: String = "My Custom Sheet",
    val availableCustomSheetNames: List<String> = emptyList(),
    val googleSheetUrl: String = CareerSpreadsheetEngine.DEFAULT_MASTER_GOOGLE_SHEET_URL,
    val summary: CareerVaultSummary = CareerVaultSummary(),
    val campaigns: List<GamingCampaignEntity> = emptyList(),
    val filteredCampaigns: List<GamingCampaignEntity> = emptyList(),
    val seasonRecords: List<DynastySeasonRecordEntity> = emptyList(),
    val playerStats: List<PlayerStatLineEntity> = emptyList(),
    val filteredStats: List<PlayerStatLineEntity> = emptyList(),
    val customRowsForActiveSheet: List<CustomSpreadsheetRowEntity> = emptyList(),
    val activeGrid: SpreadsheetTableGrid = SpreadsheetTableGrid(
        tab = SpreadsheetWorkbookTab.GAMING_DYNASTY_LIST,
        sheetTitle = "Gaming_Dynasty_List",
        headers = emptyList(),
        rows = emptyList()
    ),
    val actionBanner: String? = null
)

class CareerVaultViewModel(
    private val prefsRepo: CoachPreferencesRepository,
    private val careerRepo: CareerVaultRepository,
    private val gameDayRepo: GameDayRepository
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(CareerVaultDeckTab.GAMING_AND_DYNASTY_LIST)
    private val statusFilterFlow = MutableStateFlow<String?>(null)
    private val statFilterFlow = MutableStateFlow(StatCategoryFilter.ALL)
    private val workbookTabFlow = MutableStateFlow(SpreadsheetWorkbookTab.GAMING_DYNASTY_LIST)
    private val customSheetNameFlow = MutableStateFlow("My Custom Sheet")
    private val bannerFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            val saved = prefsRepo.lastCareerTabFlow.first()
            CareerVaultDeckTab.entries.firstOrNull { it.name == saved }?.let {
                selectedTabFlow.value = it
            }
        }
    }

    private data class RosterSheetBundle(
        val recruits: List<CfbRecruitEntity>,
        val nils: List<NilValuationEntity>,
        val contracts: List<MaddenPlayerContractEntity>,
        val prospects: List<MaddenDraftProspectEntity>
    )

    private data class UiControlBundle(
        val tab: CareerVaultDeckTab,
        val statusFilter: String?,
        val statFilter: StatCategoryFilter,
        val workbookTab: SpreadsheetWorkbookTab,
        val customSheetName: String,
        val googleSheetUrl: String,
        val banner: String?
    )

    private val rosterBundleFlow = combine(
        careerRepo.cfbRecruitsForSheetFlow.distinctUntilChanged(),
        careerRepo.cfbNilForSheetFlow.distinctUntilChanged(),
        careerRepo.maddenContractsForSheetFlow.distinctUntilChanged(),
        careerRepo.maddenProspectsForSheetFlow.distinctUntilChanged()
    ) { recruits, nils, contracts, prospects ->
        RosterSheetBundle(recruits, nils, contracts, prospects)
    }.distinctUntilChanged()

    private val controlsFlow = combine(
        combine(selectedTabFlow, statusFilterFlow, statFilterFlow) { t, sf, stf -> Triple(t, sf, stf) },
        combine(workbookTabFlow, customSheetNameFlow, prefsRepo.googleSheetWorkbookUrlFlow) { wb, cs, url -> Triple(wb, cs, url) },
        bannerFlow
    ) { (tab, sf, stf), (wb, cs, url), banner ->
        UiControlBundle(tab, sf, stf, wb, cs, url, banner)
    }.distinctUntilChanged()

    val uiState: StateFlow<CareerVaultUiState> = combine(
        careerRepo.campaignsFlow.distinctUntilChanged(),
        careerRepo.seasonRecordsFlow.distinctUntilChanged(),
        careerRepo.playerStatsFlow.distinctUntilChanged(),
        careerRepo.customSheetRowsFlow.distinctUntilChanged(),
        combine(rosterBundleFlow, controlsFlow) { roster, ctrl -> roster to ctrl }
    ) { campaigns, seasons, stats, customRows, (roster, ctrl) ->
        val summary = CareerSpreadsheetEngine.summarizeCareerVault(campaigns, seasons, stats)

        val filteredCampaigns = if (ctrl.statusFilter == null) {
            campaigns
        } else {
            campaigns.filter { it.statusLabel.equals(ctrl.statusFilter, ignoreCase = true) }
        }

        val filteredStats = when (ctrl.statFilter) {
            StatCategoryFilter.ALL -> stats
            StatCategoryFilter.PASSING -> stats.filter { it.passAttempts > 0 || it.passYards > 0 || it.position == "QB" }
            StatCategoryFilter.RUSH_REC -> stats.filter { it.rushAttempts > 0 || it.receptions > 0 || it.rushYards > 0 || it.receivingYards > 0 }
            StatCategoryFilter.DEFENSE_ST -> stats.filter {
                it.totalTackles > 0 || it.sacksTenths > 0 || it.defensiveInterceptions > 0 || it.fieldGoalsAttempted > 0
            }
        }

        val sheetNames = customRows.map { it.sheetName }.distinct()
        val effectiveCustomSheet = if (sheetNames.isNotEmpty() && ctrl.customSheetName !in sheetNames) {
            sheetNames.first()
        } else {
            ctrl.customSheetName
        }
        val activeCustomRows = customRows.filter { it.sheetName.equals(effectiveCustomSheet, ignoreCase = true) }

        val grid = CareerSpreadsheetEngine.buildSpreadsheetGrid(
            tab = ctrl.workbookTab,
            campaigns = campaigns,
            seasons = seasons,
            stats = stats,
            recruits = roster.recruits,
            nilValuations = roster.nils,
            contracts = roster.contracts,
            draftProspects = roster.prospects,
            customRows = customRows,
            activeCustomSheetName = effectiveCustomSheet
        )

        CareerVaultUiState(
            selectedTab = ctrl.tab,
            statusFilter = ctrl.statusFilter,
            statFilter = ctrl.statFilter,
            selectedWorkbookTab = ctrl.workbookTab,
            activeCustomSheetName = effectiveCustomSheet,
            availableCustomSheetNames = sheetNames,
            googleSheetUrl = ctrl.googleSheetUrl,
            summary = summary,
            campaigns = campaigns,
            filteredCampaigns = filteredCampaigns,
            seasonRecords = seasons,
            playerStats = stats,
            filteredStats = filteredStats,
            customRowsForActiveSheet = activeCustomRows,
            activeGrid = grid,
            actionBanner = ctrl.banner
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CareerVaultUiState()
        )

    fun selectTab(tab: CareerVaultDeckTab) {
        selectedTabFlow.value = tab
        viewModelScope.launch { prefsRepo.setLastCareerTab(tab.name) }
    }

    fun selectStatusFilter(status: String?) {
        statusFilterFlow.value = status
    }

    fun selectStatFilter(filter: StatCategoryFilter) {
        statFilterFlow.value = filter
    }

    fun selectWorkbookTab(tab: SpreadsheetWorkbookTab) {
        workbookTabFlow.value = tab
    }

    fun selectCustomSheetName(name: String) {
        customSheetNameFlow.value = name.trim().ifBlank { "My Custom Sheet" }
    }

    fun saveGoogleSheetUrl(url: String) {
        viewModelScope.launch {
            prefsRepo.setGoogleSheetWorkbookUrl(url)
            bannerFlow.value = "Updated linked Google Sheet URL."
        }
    }

    fun postBanner(message: String) {
        bannerFlow.value = message
    }

    fun saveCampaign(
        existingId: Long,
        title: String,
        gameName: String,
        linkedSidelineGame: String,
        teamOrChar: String,
        coachName: String,
        seasonYear: Int,
        statusLabel: String,
        difficulty: String,
        notes: String,
        coverImagePath: String = ""
    ) {
        viewModelScope.launch {
            careerRepo.saveCampaign(
                GamingCampaignEntity(
                    id = existingId,
                    campaignTitle = title.trim().ifBlank { "My Dynasty Save" },
                    gameName = gameName.trim().ifBlank { "CFB 27" },
                    linkedSidelineGameName = linkedSidelineGame,
                    teamOrCharacterName = teamOrChar.trim().ifBlank { "My Team" },
                    coachOrHandleName = coachName.trim(),
                    currentSeasonYear = seasonYear.coerceIn(1990, 2099),
                    statusLabel = statusLabel.ifBlank { "ACTIVE" },
                    difficultyOrSliders = difficulty.trim(),
                    careerNotesAndGoals = notes.trim(),
                    coverImagePath = coverImagePath
                )
            )
            bannerFlow.value = "Saved '${title.trim().ifBlank { "My Dynasty Save" }}'."
        }
    }

    fun updateCampaignCoverPhoto(campaign: GamingCampaignEntity, photoPath: String) {
        viewModelScope.launch {
            careerRepo.saveCampaign(campaign.copy(coverImagePath = photoPath))
            bannerFlow.value = "Updated cover photo for '${campaign.campaignTitle}'."
        }
    }

    fun updatePlayerStatPhoto(stat: PlayerStatLineEntity, photoPath: String) {
        viewModelScope.launch {
            careerRepo.savePlayerStatLine(stat.copy(photoPath = photoPath))
        }
    }

    fun launchOrSwitchTeamSave(
        gameTitle: GameTitle,
        teamName: String,
        conferenceOrDiv: String,
        coachName: String,
        seasonYear: Int,
        customColorHex: Long,
        customSecondaryHex: Long = 0L,
        teamLogoPath: String? = null,
        wordmarkBannerPath: String? = null,
        stadiumBannerPath: String? = null
    ) {
        val cleanTeam = teamName.trim().ifBlank { "My Team" }
        val resolved = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam(
            rawName = cleanTeam,
            preferredGame = gameTitle,
            customColorOverrideHex = customColorHex,
            customSecondaryOverrideHex = customSecondaryHex
        )
        val effectiveConf = conferenceOrDiv.trim().ifBlank { resolved.conferenceOrDivision }

        viewModelScope.launch {
            prefsRepo.setActiveGame(gameTitle)
            prefsRepo.setCustomTeamColorHex(customColorHex)
            val existingProg = gameDayRepo.getActiveProgramOnce(gameTitle)
            val switchingToDifferentTeam = existingProg != null &&
                !existingProg.teamName.equals(cleanTeam, ignoreCase = true)

            gameDayRepo.ensureOrSaveProgram(
                gameTitle = gameTitle,
                teamName = cleanTeam,
                seasonYear = seasonYear.coerceIn(1990, 2099),
                weekNumber = if (switchingToDifferentTeam) 1 else (existingProg?.weekNumber ?: 1),
                conferenceOrDivision = effectiveConf,
                offensivePlaybook = existingProg?.offensivePlaybook.orEmpty(),
                defensivePlaybook = existingProg?.defensivePlaybook.orEmpty(),
                teamLogoPath = teamLogoPath ?: if (switchingToDifferentTeam) "" else null,
                stadiumBannerPath = stadiumBannerPath ?: if (switchingToDifferentTeam) "" else null,
                wordmarkBannerPath = wordmarkBannerPath ?: if (switchingToDifferentTeam) "" else null,
                customPrimaryHex = customColorHex,
                customSecondaryHex = customSecondaryHex
            )

            val existing = careerRepo.campaignsFlow.first().firstOrNull {
                it.linkedSidelineGameName == gameTitle.name &&
                    it.teamOrCharacterName.equals(cleanTeam, ignoreCase = true)
            }
            val effectiveCover = stadiumBannerPath?.takeIf { it.isNotBlank() }
                ?: teamLogoPath?.takeIf { it.isNotBlank() }
            if (existing != null) {
                careerRepo.saveCampaign(
                    existing.copy(
                        coachOrHandleName = coachName.ifBlank { existing.coachOrHandleName },
                        currentSeasonYear = seasonYear.coerceIn(1990, 2099),
                        coverImagePath = effectiveCover ?: existing.coverImagePath
                    )
                )
            } else {
                careerRepo.saveCampaign(
                    GamingCampaignEntity(
                        campaignTitle = "$cleanTeam ${gameTitle.modeLabel}",
                        gameName = gameTitle.shortLabel,
                        linkedSidelineGameName = gameTitle.name,
                        teamOrCharacterName = cleanTeam,
                        coachOrHandleName = coachName,
                        currentSeasonYear = seasonYear.coerceIn(1990, 2099),
                        statusLabel = "ACTIVE",
                        coverImagePath = effectiveCover.orEmpty()
                    )
                )
            }
        }
    }

    fun activateCampaignOnSideline(campaign: GamingCampaignEntity) {
        val targetGame = GameTitle.entries.firstOrNull { it.name == campaign.linkedSidelineGameName }
            ?: when {
                campaign.gameName.contains("Madden", ignoreCase = true) -> GameTitle.MADDEN_27
                campaign.gameName.contains("CFB", ignoreCase = true) ||
                    campaign.gameName.contains("College", ignoreCase = true) -> GameTitle.CFB_27
                else -> null
            } ?: return

        val preset = com.sidelineiq.app.core.model.TeamCatalog.resolveTeam(campaign.teamOrCharacterName, targetGame)
        viewModelScope.launch {
            prefsRepo.setActiveGame(targetGame)
            prefsRepo.setCustomTeamColorHex(0L)
            gameDayRepo.ensureOrSaveProgram(
                gameTitle = targetGame,
                teamName = campaign.teamOrCharacterName,
                seasonYear = campaign.currentSeasonYear,
                weekNumber = 1,
                conferenceOrDivision = preset.conferenceOrDivision,
                offensivePlaybook = "",
                defensivePlaybook = "",
                teamLogoPath = campaign.coverImagePath.ifBlank { null }
            )
            bannerFlow.value = "Switched to ${campaign.teamOrCharacterName} (${targetGame.shortLabel})."
        }
    }

    fun deleteCampaign(campaign: GamingCampaignEntity) {
        viewModelScope.launch {
            careerRepo.deleteCampaign(campaign)
            bannerFlow.value = "Removed '${campaign.campaignTitle}'."
        }
    }

    fun saveSeasonRecord(
        campaignId: Long,
        seasonYear: Int,
        teamName: String,
        wins: Int,
        losses: Int,
        ties: Int,
        confWins: Int,
        confLosses: Int,
        pointsFor: Int,
        pointsAgainst: Int,
        postseasonResult: String,
        wonChampionship: Boolean,
        recruitingRank: String,
        awardsNotes: String
    ) {
        viewModelScope.launch {
            careerRepo.saveSeasonRecord(
                DynastySeasonRecordEntity(
                    campaignId = campaignId,
                    seasonYear = seasonYear.coerceIn(1990, 2099),
                    teamName = teamName.trim().ifBlank { "My Team" },
                    wins = wins.coerceAtLeast(0),
                    losses = losses.coerceAtLeast(0),
                    ties = ties.coerceAtLeast(0),
                    confWins = confWins.coerceAtLeast(0),
                    confLosses = confLosses.coerceAtLeast(0),
                    pointsFor = pointsFor.coerceAtLeast(0),
                    pointsAgainst = pointsAgainst.coerceAtLeast(0),
                    postseasonResult = postseasonResult.trim(),
                    wonChampionship = wonChampionship,
                    recruitingOrDraftRank = recruitingRank.trim(),
                    awardOrStorylineNotes = awardsNotes.trim()
                )
            )
            bannerFlow.value = "Logged $seasonYear Season ($wins-$losses) into Season Ledger."
        }
    }

    fun deleteSeasonRecord(record: DynastySeasonRecordEntity) {
        viewModelScope.launch { careerRepo.deleteSeasonRecord(record) }
    }

    fun savePlayerStatLine(statLine: PlayerStatLineEntity) {
        viewModelScope.launch {
            careerRepo.savePlayerStatLine(statLine)
            bannerFlow.value = "Saved stat line for ${statLine.playerName} (${statLine.scopeLabel})."
        }
    }

    fun quickBumpPlayerStat(
        stat: PlayerStatLineEntity,
        passYdsDelta: Int = 0,
        passTdDelta: Int = 0,
        rushYdsDelta: Int = 0,
        rushTdDelta: Int = 0,
        recYdsDelta: Int = 0,
        recTdDelta: Int = 0,
        tacklesDelta: Int = 0,
        sacksTenthsDelta: Int = 0,
        defIntDelta: Int = 0
    ) {
        viewModelScope.launch {
            careerRepo.savePlayerStatLine(
                stat.copy(
                    passYards = stat.passYards + passYdsDelta,
                    passTouchdowns = (stat.passTouchdowns + passTdDelta).coerceAtLeast(0),
                    rushYards = stat.rushYards + rushYdsDelta,
                    rushTouchdowns = (stat.rushTouchdowns + rushTdDelta).coerceAtLeast(0),
                    receivingYards = stat.receivingYards + recYdsDelta,
                    receivingTouchdowns = (stat.receivingTouchdowns + recTdDelta).coerceAtLeast(0),
                    totalTackles = (stat.totalTackles + tacklesDelta).coerceAtLeast(0),
                    sacksTenths = (stat.sacksTenths + sacksTenthsDelta).coerceAtLeast(0),
                    defensiveInterceptions = (stat.defensiveInterceptions + defIntDelta).coerceAtLeast(0)
                )
            )
        }
    }

    fun deletePlayerStatLine(statLine: PlayerStatLineEntity) {
        viewModelScope.launch { careerRepo.deletePlayerStatLine(statLine) }
    }

    fun saveCustomSpreadsheetRow(
        existingId: Long,
        sheetName: String,
        colA: String,
        colB: String,
        colC: String,
        colD: String,
        colE: String,
        colF: String,
        isHeaderRow: Boolean
    ) {
        val cleanSheet = sheetName.trim().ifBlank { "My Custom Sheet" }
        customSheetNameFlow.value = cleanSheet
        val nextOrder = uiState.value.customRowsForActiveSheet.size + 1
        viewModelScope.launch {
            careerRepo.saveCustomSheetRow(
                CustomSpreadsheetRowEntity(
                    id = existingId,
                    sheetName = cleanSheet,
                    colA = colA.trim(),
                    colB = colB.trim(),
                    colC = colC.trim(),
                    colD = colD.trim(),
                    colE = colE.trim(),
                    colF = colF.trim(),
                    isHeaderRow = isHeaderRow,
                    rowOrder = if (isHeaderRow) 0 else nextOrder
                )
            )
            workbookTabFlow.value = SpreadsheetWorkbookTab.CUSTOM_FREEFORM
            bannerFlow.value = "Added row to '$cleanSheet'."
        }
    }

    fun deleteCustomSpreadsheetRow(row: CustomSpreadsheetRowEntity) {
        viewModelScope.launch { careerRepo.deleteCustomSheetRow(row) }
    }

    fun buildCurrentCsvText(): String =
        CareerSpreadsheetEngine.encodeToCsv(uiState.value.activeGrid)

    fun buildCurrentTsvText(includeHeaders: Boolean): String =
        CareerSpreadsheetEngine.encodeToTsv(uiState.value.activeGrid, includeHeaders = includeHeaders)

    fun importCsvIntoCustomSheet(sheetName: String, rawCsv: String) {
        val targetSheet = sheetName.trim().ifBlank { "Imported CSV Sheet" }
        viewModelScope.launch {
            val importedCount = careerRepo.importCsvIntoCustomSheet(targetSheet, rawCsv)
            customSheetNameFlow.value = targetSheet
            workbookTabFlow.value = SpreadsheetWorkbookTab.CUSTOM_FREEFORM
            bannerFlow.value = "Imported $importedCount CSV rows into '$targetSheet'."
        }
    }

    companion object {
        fun factory(
            prefsRepo: CoachPreferencesRepository,
            careerRepo: CareerVaultRepository,
            gameDayRepo: GameDayRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CareerVaultViewModel(prefsRepo, careerRepo, gameDayRepo) as T
            }
        }
    }
}
