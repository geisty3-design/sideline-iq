package com.sidelineiq.app.data.repository

import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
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

    suspend fun ensureOrSaveProgram(
        gameTitle: GameTitle,
        teamName: String,
        seasonYear: Int,
        weekNumber: Int,
        conferenceOrDivision: String,
        offensivePlaybook: String,
        defensivePlaybook: String,
        teamLogoPath: String? = null
    ): Long {
        val existing = gameDayDao.getActiveProgramOnce(gameTitle)
        return gameDayDao.upsertProgram(
            CoachProgramEntity(
                id = existing?.id ?: 0L,
                gameTitle = gameTitle,
                teamName = teamName.trim().ifBlank { "My Team" },
                seasonYear = seasonYear.coerceIn(2024, 2099),
                weekNumber = weekNumber.coerceIn(0, 25),
                conferenceOrDivision = conferenceOrDivision.trim(),
                offensivePlaybook = offensivePlaybook.trim(),
                defensivePlaybook = defensivePlaybook.trim(),
                teamLogoPath = teamLogoPath ?: existing?.teamLogoPath.orEmpty(),
                isActiveProfile = true
            )
        )
    }

    fun observeLatestSessionForGame(gameTitle: GameTitle): Flow<GameSessionEntity?> =
        gameDayDao.observeActiveProgram(gameTitle).flatMapLatest { program ->
            if (program == null) flowOf(null) else gameDayDao.observeLatestSession(program.id)
        }

    fun observePlayLogsForSession(sessionId: Long): Flow<List<PlayCallLogEntity>> =
        gameDayDao.observePlayLogs(sessionId)

    fun observeSituationalPlayLogs(sessionId: Long, down: Int, fieldZone: FieldZone): Flow<List<PlayCallLogEntity>> =
        gameDayDao.observeSituationalPlayLogs(sessionId, down, fieldZone)

    fun observePlaybookCountersForGame(gameTitle: GameTitle): Flow<List<PlaybookCounterNoteEntity>> =
        gameDayDao.observeActiveProgram(gameTitle).flatMapLatest { program ->
            if (program == null) flowOf(emptyList()) else gameDayDao.observePlaybookCounters(program.id)
        }

    suspend fun startNewOrUpdateSession(session: GameSessionEntity): Long =
        if (session.id == 0L) gameDayDao.insertGameSession(session)
        else {
            gameDayDao.updateGameSession(session)
            session.id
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
                playConcept = playConcept.trim().ifBlank { "${playCategory.label} Call" },
                playCategory = playCategory,
                opponentShell = opponentShell,
                yardsGained = yardsGained,
                outcomeTag = outcomeTag
            )
        )
    }

    suspend fun deletePlayLog(log: PlayCallLogEntity) {
        gameDayDao.deletePlayLog(log)
    }

    suspend fun savePlaybookCounter(
        gameTitle: GameTitle,
        targetShell: CoverageShell,
        preferredZone: FieldZone,
        formationName: String,
        playName: String,
        primaryReadAndHotRoute: String,
        winRatePct: Int
    ) {
        val existingProg = gameDayDao.getActiveProgramOnce(gameTitle)
        val progId = existingProg?.id ?: ensureOrSaveProgram(
            gameTitle = gameTitle,
            teamName = "My Program",
            seasonYear = 2027,
            weekNumber = 1,
            conferenceOrDivision = "",
            offensivePlaybook = "Custom",
            defensivePlaybook = "Custom"
        )
        gameDayDao.upsertPlaybookCounter(
            PlaybookCounterNoteEntity(
                programId = progId,
                targetShell = targetShell,
                preferredFieldZone = preferredZone,
                formationName = formationName.trim().ifBlank { "Custom Formation" },
                playName = playName.trim().ifBlank { "Counter Concept" },
                primaryReadAndHotRoute = primaryReadAndHotRoute.trim(),
                historicalWinRatePct = winRatePct.coerceIn(1, 100)
            )
        )
    }

    suspend fun deletePlaybookCounter(note: PlaybookCounterNoteEntity) {
        gameDayDao.deletePlaybookCounter(note)
    }
}
