package com.sidelineiq.app.data.local.entity

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import kotlinx.serialization.Serializable

@Immutable
@Serializable
@Entity(
    tableName = "coach_programs",
    indices = [Index(value = ["gameTitle", "isActiveProfile"])]
)
data class CoachProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameTitle: GameTitle,
    val teamName: String,
    val seasonYear: Int,
    val weekNumber: Int,
    val conferenceOrDivision: String,
    val offensivePlaybook: String,
    val defensivePlaybook: String,
    @ColumnInfo(defaultValue = "") val teamLogoPath: String = "",
    val isActiveProfile: Boolean = true
)

@Immutable
@Serializable
@Entity(
    tableName = "game_sessions",
    foreignKeys = [
        ForeignKey(
            entity = CoachProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("programId")]
)
data class GameSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val opponentName: String,
    val myScore: Int,
    val oppScore: Int,
    val quarter: Int, // 1..4 (5 = OT)
    val clockSecondsRemaining: Int, // seconds remaining in current quarter
    val myTimeouts: Int, // 0..3
    val oppTimeouts: Int, // 0..3
    val currentDown: Int = 1,
    val yardsToGain: Int = 10,
    val yardLineFromOwnGoal: Int = 25,
    val currentHash: HashMark = HashMark.MIDDLE,
    val wearAndTearSubAlert: String = "",
    val halftimeTurnoversChecked: Boolean = false,
    val halftimePressureChecked: Boolean = false,
    val halftimeRunPassChecked: Boolean = false,
    val halftimeWearAndTearChecked: Boolean = false
)

@Immutable
@Serializable
@Entity(
    tableName = "play_call_logs",
    foreignKeys = [
        ForeignKey(
            entity = GameSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("sessionId"),
        Index(value = ["sessionId", "opponentShell"]),
        // [W004.1] Composite Room index (sessionId, down, fieldZone) for sub-2ms situational tendency filtering
        Index(value = ["sessionId", "down", "fieldZone"])
    ]
)
data class PlayCallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val down: Int,
    val distance: Int,
    val yardLineFromOwnGoal: Int,
    val hashMark: HashMark,
    val fieldZone: FieldZone,
    val playConcept: String,
    val playCategory: PlayCategory,
    val opponentShell: CoverageShell,
    val yardsGained: Int,
    val outcomeTag: PlayOutcomeTag,
    val timestampEpochMs: Long = System.currentTimeMillis()
)

@Immutable
@Serializable
@Entity(
    tableName = "playbook_counter_notes",
    foreignKeys = [
        ForeignKey(
            entity = CoachProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("programId"), Index(value = ["programId", "targetShell"])]
)
data class PlaybookCounterNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val targetShell: CoverageShell,
    val preferredFieldZone: FieldZone,
    val formationName: String,
    val playName: String,
    val primaryReadAndHotRoute: String,
    val historicalWinRatePct: Int = 70
)
