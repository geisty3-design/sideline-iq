package com.sidelineiq.app.data.repository

import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.data.local.dao.DynastyDao
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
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

    val graduatingStorylinesFlow: Flow<List<CfbRecruitEntity>> =
        dynastyDao.observeGraduatingStorylinePlayers()

    suspend fun updateBudget(budget: DynastyBudgetEntity) {
        dynastyDao.upsertBudget(budget)
    }

    suspend fun updateNilOffer(entity: NilValuationEntity, newOfferedThousands: Int) {
        val clamped = newOfferedThousands.coerceIn(25, 5_000)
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
            "${recruit.starRating}★ ${recruit.archetype} • ${recruit.position} Dynasty Standout (Pipeline T${recruit.pipelineTier})"
        } else {
            null
        }
        dynastyDao.updateRecruit(recruit.copy(exportToMaddenDraftStoryline = nextTag))
    }

    suspend fun upsertOcrRecruits(programId: Long, extracted: List<CfbRecruitEntity>) {
        val normalized = extracted.map {
            DynastyAndRecruitingEngines.recalculateEntity(it.copy(programId = programId))
        }
        dynastyDao.insertRecruits(normalized)
    }
}
