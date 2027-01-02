package com.sidelineiq.app.data.repository

import com.sidelineiq.app.core.model.AudibleSlot
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.DefensivePressurePackage
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.OpponentPersonnelGroup
import com.sidelineiq.app.core.model.OpponentThreatTell
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.OpponentDefensivePresetEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.domain.gameday.DriveAndCoordinatorEngines
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalCoroutinesApi::class)
class GameDayRepository(private val gameDayDao: GameDayDao) {

    fun observeActiveProgram(gameTitle: GameTitle): Flow<CoachProgramEntity?> =
        gameDayDao.observeActiveProgram(gameTitle)

    suspend fun getActiveProgramOnce(gameTitle: GameTitle): CoachProgramEntity? =
        gameDayDao.getActiveProgramOnce(gameTitle)

    suspend fun ensureOrSaveProgram(
        gameTitle: GameTitle,
        teamName: String,
        seasonYear: Int,
        weekNumber: Int,
        conferenceOrDivision: String,
        offensivePlaybook: String,
        defensivePlaybook: String,
        teamLogoPath: String? = null,
        stadiumBannerPath: String? = null,
        wordmarkBannerPath: String? = null,
        customPrimaryHex: Long? = null,
        customSecondaryHex: Long? = null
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
                stadiumBannerPath = stadiumBannerPath ?: existing?.stadiumBannerPath.orEmpty(),
                wordmarkBannerPath = wordmarkBannerPath ?: existing?.wordmarkBannerPath.orEmpty(),
                customPrimaryHex = customPrimaryHex ?: existing?.customPrimaryHex ?: 0L,
                customSecondaryHex = customSecondaryHex ?: existing?.customSecondaryHex ?: 0L,
                isActiveProfile = true
            )
        )
    }

    fun observeLatestSessionForGame(gameTitle: GameTitle): Flow<GameSessionEntity?> =
        gameDayDao.observeActiveProgram(gameTitle).flatMapLatest { program ->
            if (program == null) flowOf(null) else gameDayDao.observeLatestSession(program.id)
        }

    // [W011.6] Observe archived completed game sessions for the Dynasty Dashboard Schedule & Weekly Recaps strip
    fun observeArchivedScheduleForGame(gameTitle: GameTitle): Flow<List<GameSessionEntity>> =
        gameDayDao.observeActiveProgram(gameTitle).flatMapLatest { program ->
            if (program == null) flowOf(emptyList()) else gameDayDao.observeArchivedCompletedSessions(program.id)
        }

    // [W012.7] Observe per-opponent defensive gameplan presets for recurring division / rivalry opponents
    fun observeOpponentPresetsForGame(gameTitle: GameTitle): Flow<List<OpponentDefensivePresetEntity>> =
        gameDayDao.observeActiveProgram(gameTitle).flatMapLatest { program ->
            if (program == null) flowOf(emptyList()) else gameDayDao.observeOpponentDefensivePresets(program.id)
        }

    suspend fun findOpponentDefensivePreset(programId: Long, opponentName: String): OpponentDefensivePresetEntity? {
        val normKey = DriveAndCoordinatorEngines.normalizeOpponentKey(opponentName)
        if (normKey.isBlank()) return null
        return gameDayDao.getOpponentDefensivePresetOnce(programId, normKey)
    }

    suspend fun upsertOpponentDefensivePreset(
        programId: Long,
        opponentName: String,
        preferredBaseShell: CoverageShell,
        preferredPressure: DefensivePressurePackage,
        primaryThreat: OpponentThreatTell,
        coachingAdjustmentsNote: String
    ) {
        val normKey = DriveAndCoordinatorEngines.normalizeOpponentKey(opponentName)
        if (normKey.isBlank() || programId <= 0L) return
        val existing = gameDayDao.getOpponentDefensivePresetOnce(programId, normKey)
        gameDayDao.upsertOpponentDefensivePreset(
            OpponentDefensivePresetEntity(
                id = existing?.id ?: 0L,
                programId = programId,
                normalizedOpponentKey = normKey,
                opponentDisplayName = opponentName.trim(),
                preferredBaseShell = preferredBaseShell,
                preferredPressureTag = preferredPressure.name,
                primaryThreatTag = primaryThreat.name,
                coachingAdjustmentsNote = coachingAdjustmentsNote,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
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
        outcomeTag: PlayOutcomeTag,
        driveNumber: Int = session.activeDriveNumber,
        isDefensiveCallLog: Boolean = false,
        oppPersonnel: OpponentPersonnelGroup = OpponentPersonnelGroup.PERS_11,
        defPressure: DefensivePressurePackage = DefensivePressurePackage.FOUR_MAN_RUSH,
        oppThreat: OpponentThreatTell = OpponentThreatTell.NONE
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
                playConcept = playConcept.trim().ifBlank {
                    if (isDefensiveCallLog) "${opponentShell.shortLabel} (${defPressure.label})" else "${playCategory.label} Call"
                },
                playCategory = playCategory,
                opponentShell = opponentShell,
                yardsGained = yardsGained,
                outcomeTag = outcomeTag,
                driveNumber = driveNumber.coerceAtLeast(1),
                isDefensiveCallLog = isDefensiveCallLog,
                oppPersonnelTag = oppPersonnel.name,
                defPressureTypeTag = defPressure.name,
                oppThreatTag = oppThreat.name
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
        winRatePct: Int,
        audibleSlot: AudibleSlot = AudibleSlot.SQUARE_X,
        hotRouteShorthand: String = "",
        isStarredBreadAndButter: Boolean = false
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
                historicalWinRatePct = winRatePct.coerceIn(1, 100),
                audibleSlotTag = audibleSlot.name,
                hotRouteShorthand = hotRouteShorthand.trim(),
                isStarredBreadAndButter = isStarredBreadAndButter
            )
        )
    }

    suspend fun toggleStarredPlaybookCounter(note: PlaybookCounterNoteEntity) {
        gameDayDao.upsertPlaybookCounter(
            note.copy(isStarredBreadAndButter = !note.isStarredBreadAndButter)
        )
    }

    suspend fun importPlaybookCounterPack(gameTitle: GameTitle, rawJson: String): Int {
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
        val imported = DriveAndCoordinatorEngines.importPlaybookCounterPackJson(rawJson, progId)
        if (imported.isNotEmpty()) {
            gameDayDao.upsertAllPlaybookCounters(imported)
        }
        return imported.size
    }

    suspend fun deletePlaybookCounter(note: PlaybookCounterNoteEntity) {
        gameDayDao.deletePlaybookCounter(note)
    }
}
