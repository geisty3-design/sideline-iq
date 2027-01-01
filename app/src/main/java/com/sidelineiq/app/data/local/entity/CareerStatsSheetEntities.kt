package com.sidelineiq.app.data.local.entity

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Overall Gaming & Dynasty Master List entry — supports CFB 27 Dynasties, Madden 27 Franchises,
 * Online Leagues, AND any other game in the user's overall gaming list.
 */
@Immutable
@Serializable
@Entity(
    tableName = "gaming_campaigns",
    indices = [Index("statusLabel"), Index("createdAtEpochMs")]
)
data class GamingCampaignEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val campaignTitle: String,
    val gameName: String,
    val linkedSidelineGameName: String = "", // "CFB_27", "MADDEN_27", or "" for any other game
    val teamOrCharacterName: String,
    val coachOrHandleName: String = "",
    val currentSeasonYear: Int = 2027,
    val statusLabel: String = "ACTIVE", // ACTIVE, ONLINE LEAGUE, BACKLOG, COMPLETED, HALL OF FAME
    val difficultyOrSliders: String = "",
    val careerNotesAndGoals: String = "",
    @ColumnInfo(defaultValue = "") val coverImagePath: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * Year-by-year Dynasty / Franchise season record ledger linked to a [GamingCampaignEntity].
 */
@Immutable
@Serializable
@Entity(
    tableName = "dynasty_season_records",
    foreignKeys = [
        ForeignKey(
            entity = GamingCampaignEntity::class,
            parentColumns = ["id"],
            childColumns = ["campaignId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("campaignId"), Index(value = ["campaignId", "seasonYear"])]
)
data class DynastySeasonRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val campaignId: Long,
    val seasonYear: Int,
    val teamName: String,
    val wins: Int,
    val losses: Int,
    val ties: Int = 0,
    val confWins: Int = 0,
    val confLosses: Int = 0,
    val pointsFor: Int = 0,
    val pointsAgainst: Int = 0,
    val postseasonResult: String = "",
    val wonChampionship: Boolean = false,
    val recruitingOrDraftRank: String = "",
    val awardOrStorylineNotes: String = ""
)

/**
 * Custom Player & Single-Game / Season Stat Line (Passing, Rushing, Receiving, Defense & Kicking).
 * Zero premade data — 100% coach-entered or CSV-imported.
 */
@Immutable
@Serializable
@Entity(
    tableName = "player_stat_lines",
    foreignKeys = [
        ForeignKey(
            entity = GamingCampaignEntity::class,
            parentColumns = ["id"],
            childColumns = ["campaignId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("campaignId"), Index("seasonYear")]
)
data class PlayerStatLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val campaignId: Long? = null,
    val campaignTag: String = "",
    val seasonYear: Int = 2027,
    val scopeLabel: String = "Season", // "Season", "Career", or "Wk 5 vs Rival"
    val playerName: String,
    val position: String,
    val classOrAgeLabel: String = "",
    val gamesPlayed: Int = 1,
    // Passing
    val passCompletions: Int = 0,
    val passAttempts: Int = 0,
    val passYards: Int = 0,
    val passTouchdowns: Int = 0,
    val interceptionsThrown: Int = 0,
    // Rushing
    val rushAttempts: Int = 0,
    val rushYards: Int = 0,
    val rushTouchdowns: Int = 0,
    // Receiving
    val receptions: Int = 0,
    val receivingYards: Int = 0,
    val receivingTouchdowns: Int = 0,
    // Defense & Kicking (sacksTenths: 125 = 12.5 sacks)
    val totalTackles: Int = 0,
    val tacklesForLoss: Int = 0,
    val sacksTenths: Int = 0,
    val defensiveInterceptions: Int = 0,
    val forcedFumbles: Int = 0,
    val fieldGoalsMade: Int = 0,
    val fieldGoalsAttempted: Int = 0,
    val honorsOrNotes: String = "",
    @ColumnInfo(defaultValue = "") val photoPath: String = ""
)

/**
 * Freeform custom in-app spreadsheet rows so the coach can build custom 6-column tables
 * (e.g., Trophy Room, All-Americans, Gaming Backlog, Slider Sets, Transfer Targets) & export/import CSV.
 */
@Immutable
@Serializable
@Entity(
    tableName = "custom_spreadsheet_rows",
    indices = [Index("sheetName"), Index(value = ["sheetName", "rowOrder"])]
)
data class CustomSpreadsheetRowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sheetName: String,
    val colA: String = "",
    val colB: String = "",
    val colC: String = "",
    val colD: String = "",
    val colE: String = "",
    val colF: String = "",
    val isHeaderRow: Boolean = false,
    val rowOrder: Int = 0
)
