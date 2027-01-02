package com.sidelineiq.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.OpponentDefensivePresetEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDayDao {

    @Query("SELECT * FROM coach_programs WHERE gameTitle = :gameTitle AND isActiveProfile = 1 LIMIT 1")
    fun observeActiveProgram(gameTitle: GameTitle): Flow<CoachProgramEntity?>

    @Query("SELECT * FROM coach_programs WHERE gameTitle = :gameTitle AND isActiveProfile = 1 LIMIT 1")
    suspend fun getActiveProgramOnce(gameTitle: GameTitle): CoachProgramEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgram(program: CoachProgramEntity): Long

    @Query("SELECT * FROM game_sessions WHERE programId = :programId AND isArchivedCompletedGame = 0 ORDER BY id DESC LIMIT 1")
    fun observeLatestSession(programId: Long): Flow<GameSessionEntity?>

    @Query("SELECT * FROM game_sessions WHERE programId = :programId AND isArchivedCompletedGame = 1 ORDER BY sessionWeekNumber ASC, id ASC")
    fun observeArchivedCompletedSessions(programId: Long): Flow<List<GameSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameSession(session: GameSessionEntity): Long

    @Update
    suspend fun updateGameSession(session: GameSessionEntity)

    @Query("SELECT * FROM play_call_logs WHERE sessionId = :sessionId ORDER BY timestampEpochMs DESC")
    fun observePlayLogs(sessionId: Long): Flow<List<PlayCallLogEntity>>

    // [W004.1] Uses composite index (sessionId, down, fieldZone) for sub-2ms situational tendency filtering
    @Query("SELECT * FROM play_call_logs WHERE sessionId = :sessionId AND down = :down AND fieldZone = :fieldZone ORDER BY timestampEpochMs DESC")
    fun observeSituationalPlayLogs(sessionId: Long, down: Int, fieldZone: FieldZone): Flow<List<PlayCallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayLog(log: PlayCallLogEntity): Long

    @Delete
    suspend fun deletePlayLog(log: PlayCallLogEntity)

    @Query("SELECT * FROM playbook_counter_notes WHERE programId = :programId ORDER BY isStarredBreadAndButter DESC, historicalWinRatePct DESC")
    fun observePlaybookCounters(programId: Long): Flow<List<PlaybookCounterNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaybookCounter(note: PlaybookCounterNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllPlaybookCounters(notes: List<PlaybookCounterNoteEntity>)

    @Delete
    suspend fun deletePlaybookCounter(note: PlaybookCounterNoteEntity)

    // [W012.7] Per-Opponent Defensive Gameplan Presets for recurring rivalry / division opponents
    @Query("SELECT * FROM opponent_defensive_presets WHERE programId = :programId ORDER BY updatedAtEpochMs DESC")
    fun observeOpponentDefensivePresets(programId: Long): Flow<List<OpponentDefensivePresetEntity>>

    @Query("SELECT * FROM opponent_defensive_presets WHERE programId = :programId AND normalizedOpponentKey = :normalizedKey LIMIT 1")
    suspend fun getOpponentDefensivePresetOnce(programId: Long, normalizedKey: String): OpponentDefensivePresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOpponentDefensivePreset(preset: OpponentDefensivePresetEntity): Long

    // [W004.7] Full-table snapshot & restore queries for Android 18 JSON Backup / Restore
    @Query("SELECT * FROM coach_programs ORDER BY id ASC")
    suspend fun getAllPrograms(): List<CoachProgramEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPrograms(programs: List<CoachProgramEntity>)

    @Query("SELECT * FROM game_sessions ORDER BY id ASC")
    suspend fun getAllSessions(): List<GameSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSessions(sessions: List<GameSessionEntity>)

    @Query("SELECT * FROM play_call_logs ORDER BY id ASC")
    suspend fun getAllPlayLogs(): List<PlayCallLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPlayLogs(logs: List<PlayCallLogEntity>)

    @Query("SELECT * FROM playbook_counter_notes ORDER BY id ASC")
    suspend fun getAllPlaybookCounters(): List<PlaybookCounterNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPlaybookCounters(counters: List<PlaybookCounterNoteEntity>)

    @Query("SELECT * FROM opponent_defensive_presets ORDER BY id ASC")
    suspend fun getAllOpponentDefensivePresets(): List<OpponentDefensivePresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllOpponentDefensivePresets(presets: List<OpponentDefensivePresetEntity>)
}
