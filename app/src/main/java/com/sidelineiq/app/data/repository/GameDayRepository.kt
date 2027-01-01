package com.sidelineiq.app.data.repository

import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalCoroutinesApi::class)
class GameDayRepository(private val gameDayDao: GameDayDao) {

    fun observeActiveProgram(gameTitle: GameTitle): Flow<CoachProgramEntity?> =
        gameDayDao.observeActiveProgram(gameTitle)

    fun observeLatestSessionForGame(gameTitle: GameTitle): Flow<GameSessionEntity?> =
        gameDayDao.observeActiveProgram(gameTitle).flatMapLatest { program ->
            if (program == null) flowOf(null) else gameDayDao.observeLatestSession(program.id)
        }

    fun observePlayLogsForSession(sessionId: Long): Flow<List<PlayCallLogEntity>> =
        gameDayDao.observePlayLogs(sessionId)

    fun observePlaybookCountersForGame(gameTitle: GameTitle): Flow<List<PlaybookCounterNoteEntity>> =
        gameDayDao.observeActiveProgram(gameTitle).flatMapLatest { program ->
            if (program == null) flowOf(emptyList()) else gameDayDao.observePlaybookCounters(program.id)
        }

    suspend fun updateSession(session: GameSessionEntity) {
        gameDayDao.updateGameSession(session)
    }

    suspend fun logPlayOutcome(
        session: GameSessionEntity,
        playConcept: String,
        playCategory: PlayCategory,
        opponentShell: CoverageShell,
        yardsGained: Int,
        outcomeTag: PlayOutcomeTag
    ) {
        val zone = FieldZone.fromYardLine(session.yardLineFromOwnGoal)
        gameDayDao.insertPlayLog(
            PlayCallLogEntity(
                sessionId = session.id,
                down = session.currentDown,
                distance = session.yardsToGain,
                yardLineFromOwnGoal = session.yardLineFromOwnGoal,
                hashMark = session.currentHash,
                fieldZone = zone,
                playConcept = playConcept,
                playCategory = playCategory,
                opponentShell = opponentShell,
                yardsGained = yardsGained,
                outcomeTag = outcomeTag
            )
        )
    }
}
