package com.sidelineiq.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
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

    @Query("SELECT * FROM game_sessions WHERE programId = :programId ORDER BY id DESC LIMIT 1")
    fun observeLatestSession(programId: Long): Flow<GameSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGameSession(session: GameSessionEntity): Long

    @Update
    suspend fun updateGameSession(session: GameSessionEntity)

    @Query("SELECT * FROM play_call_logs WHERE sessionId = :sessionId ORDER BY timestampEpochMs DESC")
    fun observePlayLogs(sessionId: Long): Flow<List<PlayCallLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayLog(log: PlayCallLogEntity): Long

    @Delete
    suspend fun deletePlayLog(log: PlayCallLogEntity)

    @Query("SELECT * FROM playbook_counter_notes WHERE programId = :programId ORDER BY historicalWinRatePct DESC")
    fun observePlaybookCounters(programId: Long): Flow<List<PlaybookCounterNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaybookCounter(note: PlaybookCounterNoteEntity): Long

    @Delete
    suspend fun deletePlaybookCounter(note: PlaybookCounterNoteEntity)
}
