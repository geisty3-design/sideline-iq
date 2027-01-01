package com.sidelineiq.app.data.repository

import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.data.local.dao.CareerVaultDao
import com.sidelineiq.app.data.local.dao.DynastyDao
import com.sidelineiq.app.data.local.dao.FranchiseDao
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.CustomSpreadsheetRowEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.domain.career.CareerSpreadsheetEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalCoroutinesApi::class)
class CareerVaultRepository(
    private val careerVaultDao: CareerVaultDao,
    private val gameDayDao: GameDayDao,
    private val dynastyDao: DynastyDao,
    private val franchiseDao: FranchiseDao
) {
    val campaignsFlow: Flow<List<GamingCampaignEntity>> = careerVaultDao.observeAllCampaigns()
    val seasonRecordsFlow: Flow<List<DynastySeasonRecordEntity>> = careerVaultDao.observeAllSeasonRecords()
    val playerStatsFlow: Flow<List<PlayerStatLineEntity>> = careerVaultDao.observeAllPlayerStats()
    val customSheetRowsFlow: Flow<List<CustomSpreadsheetRowEntity>> = careerVaultDao.observeAllCustomSheetRows()

    val cfbRecruitsForSheetFlow: Flow<List<CfbRecruitEntity>> =
        gameDayDao.observeActiveProgram(GameTitle.CFB_27).flatMapLatest { prog ->
            if (prog == null) flowOf(emptyList()) else dynastyDao.observeRecruits(prog.id)
        }

    val cfbNilForSheetFlow: Flow<List<NilValuationEntity>> =
        gameDayDao.observeActiveProgram(GameTitle.CFB_27).flatMapLatest { prog ->
            if (prog == null) flowOf(emptyList()) else dynastyDao.observeNilValuations(prog.id)
        }

    val maddenContractsForSheetFlow: Flow<List<MaddenPlayerContractEntity>> =
        gameDayDao.observeActiveProgram(GameTitle.MADDEN_27).flatMapLatest { prog ->
            if (prog == null) flowOf(emptyList()) else franchiseDao.observeRosterContracts(prog.id)
        }

    val maddenProspectsForSheetFlow: Flow<List<MaddenDraftProspectEntity>> =
        gameDayDao.observeActiveProgram(GameTitle.MADDEN_27).flatMapLatest { prog ->
            if (prog == null) flowOf(emptyList()) else franchiseDao.observeDraftBoard(prog.id)
        }

    suspend fun saveCampaign(campaign: GamingCampaignEntity): Long =
        careerVaultDao.upsertCampaign(campaign)

    suspend fun deleteCampaign(campaign: GamingCampaignEntity) =
        careerVaultDao.deleteCampaign(campaign)

    suspend fun saveSeasonRecord(record: DynastySeasonRecordEntity): Long =
        careerVaultDao.upsertSeasonRecord(record)

    suspend fun deleteSeasonRecord(record: DynastySeasonRecordEntity) =
        careerVaultDao.deleteSeasonRecord(record)

    suspend fun savePlayerStatLine(statLine: PlayerStatLineEntity): Long =
        careerVaultDao.upsertPlayerStatLine(statLine)

    suspend fun deletePlayerStatLine(statLine: PlayerStatLineEntity) =
        careerVaultDao.deletePlayerStatLine(statLine)

    suspend fun saveCustomSheetRow(row: CustomSpreadsheetRowEntity): Long =
        careerVaultDao.upsertCustomSheetRow(row)

    suspend fun deleteCustomSheetRow(row: CustomSpreadsheetRowEntity) =
        careerVaultDao.deleteCustomSheetRow(row)

    /**
     * Bulk-imports parsed CSV rows into a named Custom Spreadsheet inside Sideline IQ.
     * Row 0 is marked as the column header row (`isHeaderRow = true`), and subsequent rows are data rows.
     */
    suspend fun importCsvIntoCustomSheet(sheetName: String, rawCsv: String): Int {
        val parsed = CareerSpreadsheetEngine.parseCsv(rawCsv)
        if (parsed.isEmpty()) return 0
        val cleanName = sheetName.trim().ifBlank { "Imported Sheet" }
        val entities = parsed.mapIndexed { idx, cells ->
            CustomSpreadsheetRowEntity(
                sheetName = cleanName,
                colA = cells.getOrElse(0) { "" },
                colB = cells.getOrElse(1) { "" },
                colC = cells.getOrElse(2) { "" },
                colD = cells.getOrElse(3) { "" },
                colE = cells.getOrElse(4) { "" },
                colF = cells.getOrElse(5) { "" },
                isHeaderRow = idx == 0,
                rowOrder = idx
            )
        }
        careerVaultDao.deleteCustomSheetByName(cleanName)
        careerVaultDao.insertAllCustomSheetRows(entities)
        return (entities.size - 1).coerceAtLeast(1)
    }
}
