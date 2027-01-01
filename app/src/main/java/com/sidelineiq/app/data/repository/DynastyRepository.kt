package com.sidelineiq.app.data.repository

import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.RecruitActionRecommendation
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.dao.DynastyDao
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.domain.cfb27.DynastyAndRecruitingEngines
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalCoroutinesApi::class)
class DynastyRepository(
    private val gameDayDao: GameDayDao,
    private val dynastyDao: DynastyDao
) {
    private val cfbProgramFlow = gameDayDao.observeActiveProgram(GameTitle.CFB_27)

    val activeBudgetFlow: Flow<DynastyBudgetEntity?> = cfbProgramFlow.flatMapLatest { prog ->
        if (prog == null) flowOf(null) else dynastyDao.observeActiveBudget(prog.id)
    }

    val nilValuationsFlow: Flow<List<NilValuationEntity>> = cfbProgramFlow.flatMapLatest { prog ->
        if (prog == null) flowOf(emptyList()) else dynastyDao.observeNilValuations(prog.id)
    }

    val recruitsFlow: Flow<List<CfbRecruitEntity>> = cfbProgramFlow.flatMapLatest { prog ->
        if (prog == null) flowOf(emptyList()) else dynastyDao.observeRecruits(prog.id)
    }

    private suspend fun ensureCfbProgramId(): Long {
        val existing = gameDayDao.getActiveProgramOnce(GameTitle.CFB_27)
        if (existing != null) return existing.id
        return gameDayDao.upsertProgram(
            CoachProgramEntity(
                gameTitle = GameTitle.CFB_27,
                teamName = "My Dynasty Program",
                seasonYear = 2027,
                weekNumber = 1,
                conferenceOrDivision = "",
                offensivePlaybook = "",
                defensivePlaybook = ""
            )
        )
    }

    suspend fun createOrUpdateBudget(
        existingId: Long,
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
        val progId = ensureCfbProgramId()
        dynastyDao.upsertBudget(
            DynastyBudgetEntity(
                id = existingId,
                programId = progId,
                seasonYear = seasonYear.coerceIn(2024, 2099),
                totalDynastyPoints = totalPoints.coerceAtLeast(0),
                coordinatorStaffPts = staffPts.coerceAtLeast(0),
                supportStaffBuffPts = supportPts.coerceAtLeast(0),
                facilitiesTierPts = facilitiesPts.coerceAtLeast(0),
                equipmentTierPts = equipmentPts.coerceAtLeast(0),
                recruitingNilPts = recruitingNilPts.coerceAtLeast(0),
                rosterRetentionNilPts = retentionNilPts.coerceAtLeast(0),
                activeStaffBuffSummary = staffBuffSummary.trim()
            )
        )
    }

    suspend fun updateBudget(budget: DynastyBudgetEntity) {
        dynastyDao.upsertBudget(budget)
    }

    suspend fun addNilValuation(
        athleteName: String,
        position: String,
        isReturningPlayer: Boolean,
        overallOrStarLabel: String,
        expectedThousands: Int,
        offeredThousands: Int
    ) {
        val progId = ensureCfbProgramId()
        val exp = expectedThousands.coerceAtLeast(1)
        val off = offeredThousands.coerceAtLeast(0)
        val eval = DynastyAndRecruitingEngines.evaluateNilOffer(position, exp, off)
        dynastyDao.upsertNilValuation(
            NilValuationEntity(
                programId = progId,
                athleteName = athleteName.trim().ifBlank { "Player" },
                position = position.trim().uppercase().ifBlank { "ATH" },
                isReturningPlayer = isReturningPlayer,
                overallOrStarLabel = overallOrStarLabel.trim(),
                expectedNilThousands = exp,
                offeredNilThousands = off,
                riskLevel = eval.riskLevel
            )
        )
    }

    suspend fun updateNilOffer(entity: NilValuationEntity, newOfferedThousands: Int) {
        val clamped = newOfferedThousands.coerceIn(0, 10_000)
        val eval = DynastyAndRecruitingEngines.evaluateNilOffer(
            position = entity.position,
            expectedNilThousands = entity.expectedNilThousands,
            offeredNilThousands = clamped
        )
        dynastyDao.upsertNilValuation(
            entity.copy(
                offeredNilThousands = clamped,
                riskLevel = eval.riskLevel
            )
        )
    }

    suspend fun deleteNilValuation(entity: NilValuationEntity) {
        dynastyDao.deleteNilValuation(entity)
    }

    suspend fun addCustomRecruit(
        fullName: String,
        position: String,
        starRating: Int,
        archetype: String,
        stage: RecruitStage,
        weeklyHours: Int,
        maxHoursCap: Int,
        pipelineTier: Int,
        dealbreakerName: String,
        myDealbreakerGrade: SchoolGrade,
        requiredDealbreakerGrade: SchoolGrade,
        pitchName: String,
        motivator1: SchoolGrade,
        motivator2: SchoolGrade,
        motivator3: SchoolGrade,
        knownMotivators: Int,
        rivalSchool: String,
        leadMarginPts: Int
    ) {
        val progId = ensureCfbProgramId()
        val raw = CfbRecruitEntity(
            programId = progId,
            fullName = fullName.trim().ifBlank { "Recruit" },
            position = position.trim().uppercase().ifBlank { "ATH" },
            starRating = starRating.coerceIn(1, 5),
            archetype = archetype.trim().ifBlank { "Prospect" },
            stage = stage,
            weeklyHoursAllocated = weeklyHours.coerceIn(0, maxHoursCap.coerceIn(10, 100)),
            maxHoursCap = maxHoursCap.coerceIn(10, 100),
            pipelineTier = pipelineTier.coerceIn(0, 5),
            dealbreakerName = dealbreakerName.trim().ifBlank { "None" },
            myDealbreakerGrade = myDealbreakerGrade,
            requiredDealbreakerGrade = requiredDealbreakerGrade,
            pitchName = pitchName.trim().ifBlank { "Custom Pitch" },
            motivatorGrade1 = motivator1,
            motivatorGrade2 = motivator2,
            motivatorGrade3 = motivator3,
            knownMotivatorCount = knownMotivators.coerceIn(0, 3),
            rivalSchoolName = rivalSchool.trim().ifBlank { "Rival" },
            leadMarginPoints = leadMarginPts,
            recommendedAction = RecruitActionRecommendation.SCOUT_AND_DM,
            flipRiskLevel = FlipRiskLevel.NONE
        )
        dynastyDao.upsertRecruit(DynastyAndRecruitingEngines.recalculateEntity(raw))
    }

    suspend fun advanceOrRevertRecruitStage(recruit: CfbRecruitEntity, stepDelta: Int) {
        val stages = RecruitStage.entries
        val nextIdx = (stages.indexOf(recruit.stage) + stepDelta).coerceIn(0, stages.lastIndex)
        val updated = DynastyAndRecruitingEngines.recalculateEntity(
            recruit.copy(stage = stages[nextIdx])
        )
        dynastyDao.updateRecruit(updated)
    }

    suspend fun adjustRecruitWeeklyHours(recruit: CfbRecruitEntity, deltaHours: Int) {
        if (recruit.stage == RecruitStage.HARD_COMMIT) return
        val nextHours = (recruit.weeklyHoursAllocated + deltaHours).coerceIn(0, recruit.maxHoursCap)
        val updated = DynastyAndRecruitingEngines.recalculateEntity(
            recruit.copy(weeklyHoursAllocated = nextHours)
        )
        dynastyDao.updateRecruit(updated)
    }

    suspend fun toggleGraduatingMaddenStoryline(recruit: CfbRecruitEntity) {
        val nextTag = if (recruit.exportToMaddenDraftStoryline == null) {
            "${recruit.starRating}★ ${recruit.archetype} • ${recruit.position} Dynasty Graduate"
        } else {
            null
        }
        dynastyDao.updateRecruit(recruit.copy(exportToMaddenDraftStoryline = nextTag))
    }

    suspend fun deleteRecruit(recruit: CfbRecruitEntity) {
        dynastyDao.deleteRecruit(recruit)
    }

    suspend fun upsertOcrRecruits(extracted: List<CfbRecruitEntity>) {
        val progId = ensureCfbProgramId()
        val normalized = extracted.map {
            DynastyAndRecruitingEngines.recalculateEntity(it.copy(programId = progId))
        }
        dynastyDao.insertRecruits(normalized)
    }
}
