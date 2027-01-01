package com.sidelineiq.app.data.repository

import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.data.local.dao.DynastyDao
import com.sidelineiq.app.data.local.dao.FranchiseDao
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.dao.SyncAuditDao
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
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

    private suspend fun ensureMaddenProgramId(): Long {
        val existing = gameDayDao.getActiveProgramOnce(GameTitle.MADDEN_27)
        if (existing != null) return existing.id
        return gameDayDao.upsertProgram(
            CoachProgramEntity(
                gameTitle = GameTitle.MADDEN_27,
                teamName = "My Franchise Team",
                seasonYear = 2027,
                weekNumber = 1,
                conferenceOrDivision = "",
                offensivePlaybook = "",
                defensivePlaybook = ""
            )
        )
    }

    suspend fun addCustomContract(
        fullName: String,
        position: String,
        depthOrder: Int,
        age: Int,
        overallRating: Int,
        devTrait: MaddenDevTrait,
        yearsLeft: Int,
        baseSalaryMillions: Double,
        proratedBonusMillions: Double,
        deadCapPenaltyMillions: Double
    ) {
        val progId = ensureMaddenProgramId()
        franchiseDao.upsertContract(
            MaddenPlayerContractEntity(
                programId = progId,
                fullName = fullName.trim().ifBlank { "Player" },
                position = position.trim().uppercase().ifBlank { "POS" },
                depthOrder = depthOrder.coerceIn(1, 6),
                age = age.coerceIn(19, 46),
                overallRating = overallRating.coerceIn(40, 99),
                devTrait = devTrait,
                contractYearsLeft = yearsLeft.coerceIn(1, 7),
                baseSalaryMillions = baseSalaryMillions.coerceAtLeast(0.0),
                proratedBonusMillions = proratedBonusMillions.coerceAtLeast(0.0),
                totalPenaltyDeadCapMillions = deadCapPenaltyMillions.coerceAtLeast(0.0),
                plannedCapAction = CapActionType.KEEP
            )
        )
    }

    suspend fun setPlannedCapAction(contract: MaddenPlayerContractEntity, action: CapActionType) {
        franchiseDao.updateContract(contract.copy(plannedCapAction = action))
    }

    suspend fun deleteContract(contract: MaddenPlayerContractEntity) {
        franchiseDao.deleteContract(contract)
    }

    suspend fun addCustomDraftProspect(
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
        val progId = ensureMaddenProgramId()
        franchiseDao.upsertDraftProspect(
            MaddenDraftProspectEntity(
                programId = progId,
                fullName = fullName.trim().ifBlank { "Prospect" },
                college = college.trim().ifBlank { "College" },
                position = position.trim().uppercase().ifBlank { "POS" },
                archetype = archetype.trim().ifBlank { "Archetype" },
                projectedRound = projectedRound.coerceIn(1, 7),
                customBoardRank = boardRank.coerceAtLeast(1),
                fortyYardDashSeconds = fortyDash.coerceIn(4.10, 6.00),
                combineGradeScore = combineScore.coerceIn(50, 99),
                scoutingLetterGrade = letterGrade.trim().ifBlank { "B" },
                cfbStorylineNotes = notes.trim().ifBlank { null }
            )
        )
    }

    suspend fun deleteDraftProspect(prospect: MaddenDraftProspectEntity) {
        franchiseDao.deleteDraftProspect(prospect)
    }

    suspend fun syncGraduatingCfbStorylinesIntoDraftBoard(): Int {
        val maddenProgramId = ensureMaddenProgramId()
        val cfbProgram = gameDayDao.getActiveProgramOnce(GameTitle.CFB_27)
        val cfbSchool = cfbProgram?.teamName ?: "CFB 27 Dynasty"

        val taggedGraduates = dynastyDao.observeGraduatingStorylinePlayers().first()
        val existingProspects = franchiseDao.observeDraftBoard(maddenProgramId).first()
        val alreadyLinkedCfbIds = existingProspects.mapNotNull { it.linkedCfbRecruitId }.toSet()

        var nextRank = (existingProspects.maxOfOrNull { it.customBoardRank } ?: 0) + 1
        val newBridged = taggedGraduates
            .filter { it.id !in alreadyLinkedCfbIds }
            .map { recruit ->
                MaddenCapAndDraftEngines.bridgeCfbGraduateToMaddenProspect(
                    maddenProgramId = maddenProgramId,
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

    suspend fun saveWebhookConfig(webhookUrl: String, leagueId: String) {
        val progId = ensureMaddenProgramId()
        val existing = syncAuditDao.observeWebhookCursor(progId).first()
        syncAuditDao.upsertWebhookCursor(
            WebhookSyncCursorEntity(
                id = existing?.id ?: 0L,
                programId = progId,
                firebaseWebhookUrl = webhookUrl.trim(),
                franchiseLeagueId = leagueId.trim(),
                lastSyncEpochMs = existing?.lastSyncEpochMs ?: 0L,
                lastExportSha256 = existing?.lastExportSha256.orEmpty(),
                lastUpsertedRosterCount = existing?.lastUpsertedRosterCount ?: 0,
                syncStatusMessage = "Webhook URL saved for League ${leagueId.trim()}"
            )
        )
    }

    suspend fun pullFromCompanionWebhook(overrideRawJson: String? = null): String {
        val progId = ensureMaddenProgramId()
        val cursor = syncAuditDao.observeWebhookCursor(progId).first()
        val url = cursor?.firebaseWebhookUrl.orEmpty()
        val leagueId = cursor?.franchiseLeagueId.orEmpty()

        if (overrideRawJson.isNullOrBlank() && url.isBlank()) {
            return "Enter your Firebase Cloud Function Webhook URL first (or paste raw Companion JSON)."
        }

        val pullOutcome = if (!overrideRawJson.isNullOrBlank()) {
            runCatching { webhookClient.parseRawJsonExport(overrideRawJson) }
        } else {
            webhookClient.fetchLatestExport(url, leagueId)
        }

        return pullOutcome.fold(
            onSuccess = { res ->
                val mappedEntities = res.payload.rosterInfoList.map { it.toRoomEntity(progId) }
                franchiseDao.upsertFromCompanionWebhook(mappedEntities)
                val msg = "Imported ${mappedEntities.size} contracts from your Madden 27 export"
                syncAuditDao.upsertWebhookCursor(
                    WebhookSyncCursorEntity(
                        id = cursor?.id ?: 0L,
                        programId = progId,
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
                "Sync error: ${err.message ?: "Check URL or JSON format"}"
            }
        )
    }

    suspend fun upsertOcrContracts(contracts: List<MaddenPlayerContractEntity>) {
        val progId = ensureMaddenProgramId()
        franchiseDao.insertContracts(contracts.map { it.copy(programId = progId) })
    }
}
