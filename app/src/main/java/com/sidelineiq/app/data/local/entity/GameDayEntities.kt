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
    @ColumnInfo(defaultValue = "") val stadiumBannerPath: String = "",
    @ColumnInfo(defaultValue = "") val wordmarkBannerPath: String = "",
    @ColumnInfo(defaultValue = "0") val customPrimaryHex: Long = 0L,
    @ColumnInfo(defaultValue = "0") val customSecondaryHex: Long = 0L,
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
    val halftimeWearAndTearChecked: Boolean = false,
    // Waves 011–013: Drive # tracker, Hidden-Yards opponent start spot, and archived Schedule/Recap history
    @ColumnInfo(defaultValue = "1") val activeDriveNumber: Int = 1,
    @ColumnInfo(defaultValue = "25") val oppAvgStartYardLine: Int = 25,
    @ColumnInfo(defaultValue = "0") val isArchivedCompletedGame: Boolean = false,
    @ColumnInfo(defaultValue = "") val completedRecapHeadline: String = "",
    @ColumnInfo(defaultValue = "1") val sessionWeekNumber: Int = 1,
    // Wave 015: Pipe-delimited internal WebP paths for 1–3 game highlight photos
    @ColumnInfo(defaultValue = "") val highlightPhotoPaths: String = ""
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
    val timestampEpochMs: Long = System.currentTimeMillis(),
    // Waves 011–012: Drive grouping + Defensive Call-Sheet / Opponent Personnel / Pressure / Threat metadata
    @ColumnInfo(defaultValue = "1") val driveNumber: Int = 1,
    @ColumnInfo(defaultValue = "0") val isDefensiveCallLog: Boolean = false,
    @ColumnInfo(defaultValue = "PERS_11") val oppPersonnelTag: String = "PERS_11",
    @ColumnInfo(defaultValue = "FOUR_MAN_RUSH") val defPressureTypeTag: String = "FOUR_MAN_RUSH",
    @ColumnInfo(defaultValue = "NONE") val oppThreatTag: String = "NONE"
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
    val historicalWinRatePct: Int = 70,
    // Wave 014: 4-Play Audible Slot, Monospace Hot-Route Shorthand, and Star / Bread-and-Butter Pin
    @ColumnInfo(defaultValue = "SQUARE_X") val audibleSlotTag: String = "SQUARE_X",
    @ColumnInfo(defaultValue = "") val hotRouteShorthand: String = "",
    @ColumnInfo(defaultValue = "0") val isStarredBreadAndButter: Boolean = false
)

/**
 * [W012.7] Per-Opponent Defensive Gameplan Preset persisted in Room so recurring division / rivalry
 * opponents automatically load historical shell, pressure, and contain tendencies!
 */
@Immutable
@Serializable
@Entity(
    tableName = "opponent_defensive_presets",
    foreignKeys = [
        ForeignKey(
            entity = CoachProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("programId"),
        Index(value = ["programId", "normalizedOpponentKey"], unique = true)
    ]
)
data class OpponentDefensivePresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val normalizedOpponentKey: String,
    val opponentDisplayName: String,
    val preferredBaseShell: CoverageShell,
    val preferredPressureTag: String,
    val primaryThreatTag: String,
    val coachingAdjustmentsNote: String,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
