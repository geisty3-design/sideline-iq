package com.sidelineiq.app.data.repository

import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.data.local.dao.DynastyDao
import com.sidelineiq.app.data.local.dao.FranchiseDao
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.dao.SyncAuditDao
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.WebhookSyncCursorEntity
import com.sidelineiq.app.data.remote.MaddenCompanionWebhookClient
import com.sidelineiq.app.domain.madden27.MaddenCapAndDraftEngines
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalCoroutinesApi::class)
class MaddenFranchiseRepository(
    private val gameDayDao: GameDayDao,
    private val dynastyDao: DynastyDao,
    private val franchiseDao: FranchiseDao,
    private val syncAuditDao: SyncAuditDao,
    private val webhookClient: MaddenCompanionWebhookClient = MaddenCompanionWebhookClient()
) {
    private val maddenProgramFlow = gameDayDao.observeActiveProgram(GameTitle.MADDEN_27)

    val contractsFlow: Flow<List<MaddenPlayerContractEntity>> = maddenProgramFlow.flatMapLatest { prog ->
        if (prog == null) flowOf(emptyList()) else franchiseDao.observeRosterContracts(prog.id)
    }

    val draftBoardFlow: Flow<List<MaddenDraftProspectEntity>> = maddenProgramFlow.flatMapLatest { prog ->
        if (prog == null) flowOf(emptyList()) else franchiseDao.observeDraftBoard(prog.id)
    }

    val webhookCursorFlow: Flow<WebhookSyncCursorEntity?> = maddenProgramFlow.flatMapLatest { prog ->
        if (prog == null) flowOf(null) else syncAuditDao.observeWebhookCursor(prog.id)
    }

    suspend fun setPlannedCapAction(contract: MaddenPlayerContractEntity, action: CapActionType) {
        franchiseDao.updateContract(contract.copy(plannedCapAction = action))
    }

    /**
     * Bridges all tagged CFB 27 graduating storylines into the Madden 27 Draft Board without duplicating linked IDs.
     */
    suspend fun syncGraduatingCfbStorylinesIntoDraftBoard(): Int {
        val maddenProgram = gameDayDao.getActiveProgramOnce(GameTitle.MADDEN_27) ?: return 0
        val cfbProgram = gameDayDao.getActiveProgramOnce(GameTitle.CFB_27)
        val cfbSchool = cfbProgram?.teamName ?: "CFB 27 Dynasty"

        val taggedGraduates = dynastyDao.observeGraduatingStorylinePlayers().first()
        val existingProspects = franchiseDao.observeDraftBoard(maddenProgram.id).first()
        val alreadyLinkedCfbIds = existingProspects.mapNotNull { it.linkedCfbRecruitId }.toSet()

        var nextRank = (existingProspects.maxOfOrNull { it.customBoardRank } ?: 0) + 1
        val newBridged = taggedGraduates
            .filter { it.id !in alreadyLinkedCfbIds }
            .map { recruit ->
                MaddenCapAndDraftEngines.bridgeCfbGraduateToMaddenProspect(
                    maddenProgramId = maddenProgram.id,
                    cfbRecruit = recruit,
                    cfbSchoolName = cfbSchool,
                    nextBoardRank = nextRank++
                )
            }

        if (newBridged.isNotEmpty()) {
            franchiseDao.insertDraftProspects(newBridged)
        }
        return newBridged.size
    }

    /**
     * Pulls the latest Madden NFL 27 Companion App Franchise Data Export from the configured Firebase Cloud Function
     * webhook (or ingests a sample/staged JSON payload when testing offline) and executes an idempotent Room upsert.
     */
    suspend fun pullFromCompanionWebhook(overrideRawJson: String? = null): String {
        val maddenProgram = gameDayDao.getActiveProgramOnce(GameTitle.MADDEN_27)
            ?: return "No active Madden 27 Franchise profile."
        val cursor = syncAuditDao.observeWebhookCursor(maddenProgram.id).first()
        val url = cursor?.firebaseWebhookUrl
            ?: "https://us-east1-sideline-iq-sync.cloudfunctions.net/madden27ExportWebhook"
        val leagueId = cursor?.franchiseLeagueId ?: "EAGLES_FRANCHISE_2027"

        val pullOutcome = if (overrideRawJson != null) {
            runCatching { webhookClient.parseRawJsonExport(overrideRawJson) }
        } else {
            webhookClient.fetchLatestExport(url, leagueId)
        }

        return pullOutcome.fold(
            onSuccess = { res ->
                if (cursor?.lastExportSha256 == res.payloadSha256) {
                    return@fold "Already up-to-date (SHA ${res.payloadSha256.take(8)})."
                }
                val mappedEntities = res.payload.rosterInfoList.map { it.toRoomEntity(maddenProgram.id) }
                franchiseDao.upsertFromCompanionWebhook(mappedEntities)
                val msg = "Synced ${mappedEntities.size} Madden 27 contracts (SHA ${res.payloadSha256.take(8)})"
                syncAuditDao.upsertWebhookCursor(
                    WebhookSyncCursorEntity(
                        id = cursor?.id ?: 0L,
                        programId = maddenProgram.id,
                        firebaseWebhookUrl = url,
                        franchiseLeagueId = res.payload.leagueId.ifBlank { leagueId },
                        lastSyncEpochMs = System.currentTimeMillis(),
                        lastExportSha256 = res.payloadSha256,
                        lastUpsertedRosterCount = mappedEntities.size,
                        syncStatusMessage = msg
                    )
                )
                msg
            },
            onFailure = { err ->
                val msg = "Webhook offline/standby (${err.message ?: "check URL"}) • Local Room cache active"
                syncAuditDao.upsertWebhookCursor(
                    WebhookSyncCursorEntity(
                        id = cursor?.id ?: 0L,
                        programId = maddenProgram.id,
                        firebaseWebhookUrl = url,
                        franchiseLeagueId = leagueId,
                        lastSyncEpochMs = cursor?.lastSyncEpochMs ?: System.currentTimeMillis(),
                        lastExportSha256 = cursor?.lastExportSha256.orEmpty(),
                        lastUpsertedRosterCount = cursor?.lastUpsertedRosterCount ?: 0,
                        syncStatusMessage = msg
                    )
                )
                msg
            }
        )
    }

    suspend fun upsertOcrContracts(programId: Long, contracts: List<MaddenPlayerContractEntity>) {
        franchiseDao.insertContracts(contracts.map { it.copy(programId = programId) })
    }
}
