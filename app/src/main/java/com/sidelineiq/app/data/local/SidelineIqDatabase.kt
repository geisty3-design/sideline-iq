package com.sidelineiq.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sidelineiq.app.data.local.dao.CareerVaultDao
import com.sidelineiq.app.data.local.dao.DynastyDao
import com.sidelineiq.app.data.local.dao.FranchiseDao
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.dao.SyncAuditDao
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.CustomSpreadsheetRowEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.local.entity.OcrCaptureAuditEntity
import com.sidelineiq.app.data.local.entity.OpponentDefensivePresetEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.data.local.entity.WebhookSyncCursorEntity

/**
 * Clean-slate Room WAL database — ZERO premade teams, recruits, contracts, stats, or fake scores.
 * Upgraded to v7 with lossless MIGRATION_1_2 .. MIGRATION_6_7.
 */
@Database(
    entities = [
        CoachProgramEntity::class,
        GameSessionEntity::class,
        PlayCallLogEntity::class,
        PlaybookCounterNoteEntity::class,
        OpponentDefensivePresetEntity::class,
        DynastyBudgetEntity::class,
        NilValuationEntity::class,
        CfbRecruitEntity::class,
        MaddenPlayerContractEntity::class,
        MaddenDraftProspectEntity::class,
        WebhookSyncCursorEntity::class,
        OcrCaptureAuditEntity::class,
        GamingCampaignEntity::class,
        DynastySeasonRecordEntity::class,
        PlayerStatLineEntity::class,
        CustomSpreadsheetRowEntity::class
    ],
    version = 7,
    exportSchema = true
)
@TypeConverters(SidelineConverters::class)
abstract class SidelineIqDatabase : RoomDatabase() {

    abstract fun gameDayDao(): GameDayDao
    abstract fun dynastyDao(): DynastyDao
    abstract fun franchiseDao(): FranchiseDao
    abstract fun syncAuditDao(): SyncAuditDao
    abstract fun careerVaultDao(): CareerVaultDao

    companion object {
        const val COMPOSITE_SITUATIONAL_INDEX_SQL: String =
            "CREATE INDEX IF NOT EXISTS `index_play_call_logs_sessionId_down_fieldZone` ON `play_call_logs` (`sessionId`, `down`, `fieldZone`)"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(COMPOSITE_SITUATIONAL_INDEX_SQL)
            }
        }

        // Lossless v2 -> v3 migration adding Gaming Campaigns, Season Ledger, Player Stats, and Custom Spreadsheets
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `gaming_campaigns` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `campaignTitle` TEXT NOT NULL,
                        `gameName` TEXT NOT NULL,
                        `linkedSidelineGameName` TEXT NOT NULL,
                        `teamOrCharacterName` TEXT NOT NULL,
                        `coachOrHandleName` TEXT NOT NULL,
                        `currentSeasonYear` INTEGER NOT NULL,
                        `statusLabel` TEXT NOT NULL,
                        `difficultyOrSliders` TEXT NOT NULL,
                        `careerNotesAndGoals` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gaming_campaigns_statusLabel` ON `gaming_campaigns` (`statusLabel`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gaming_campaigns_createdAtEpochMs` ON `gaming_campaigns` (`createdAtEpochMs`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dynasty_season_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `campaignId` INTEGER NOT NULL,
                        `seasonYear` INTEGER NOT NULL,
                        `teamName` TEXT NOT NULL,
                        `wins` INTEGER NOT NULL,
                        `losses` INTEGER NOT NULL,
                        `ties` INTEGER NOT NULL,
                        `confWins` INTEGER NOT NULL,
                        `confLosses` INTEGER NOT NULL,
                        `pointsFor` INTEGER NOT NULL,
                        `pointsAgainst` INTEGER NOT NULL,
                        `postseasonResult` TEXT NOT NULL,
                        `wonChampionship` INTEGER NOT NULL,
                        `recruitingOrDraftRank` TEXT NOT NULL,
                        `awardOrStorylineNotes` TEXT NOT NULL,
                        FOREIGN KEY(`campaignId`) REFERENCES `gaming_campaigns`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dynasty_season_records_campaignId` ON `dynasty_season_records` (`campaignId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dynasty_season_records_campaignId_seasonYear` ON `dynasty_season_records` (`campaignId`, `seasonYear`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `player_stat_lines` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `campaignId` INTEGER,
                        `campaignTag` TEXT NOT NULL,
                        `seasonYear` INTEGER NOT NULL,
                        `scopeLabel` TEXT NOT NULL,
                        `playerName` TEXT NOT NULL,
                        `position` TEXT NOT NULL,
                        `classOrAgeLabel` TEXT NOT NULL,
                        `gamesPlayed` INTEGER NOT NULL,
                        `passCompletions` INTEGER NOT NULL,
                        `passAttempts` INTEGER NOT NULL,
                        `passYards` INTEGER NOT NULL,
                        `passTouchdowns` INTEGER NOT NULL,
                        `interceptionsThrown` INTEGER NOT NULL,
                        `rushAttempts` INTEGER NOT NULL,
                        `rushYards` INTEGER NOT NULL,
                        `rushTouchdowns` INTEGER NOT NULL,
                        `receptions` INTEGER NOT NULL,
                        `receivingYards` INTEGER NOT NULL,
                        `receivingTouchdowns` INTEGER NOT NULL,
                        `totalTackles` INTEGER NOT NULL,
                        `tacklesForLoss` INTEGER NOT NULL,
                        `sacksTenths` INTEGER NOT NULL,
                        `defensiveInterceptions` INTEGER NOT NULL,
                        `forcedFumbles` INTEGER NOT NULL,
                        `fieldGoalsMade` INTEGER NOT NULL,
                        `fieldGoalsAttempted` INTEGER NOT NULL,
                        `honorsOrNotes` TEXT NOT NULL,
                        FOREIGN KEY(`campaignId`) REFERENCES `gaming_campaigns`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_player_stat_lines_campaignId` ON `player_stat_lines` (`campaignId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_player_stat_lines_seasonYear` ON `player_stat_lines` (`seasonYear`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_spreadsheet_rows` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sheetName` TEXT NOT NULL,
                        `colA` TEXT NOT NULL,
                        `colB` TEXT NOT NULL,
                        `colC` TEXT NOT NULL,
                        `colD` TEXT NOT NULL,
                        `colE` TEXT NOT NULL,
                        `colF` TEXT NOT NULL,
                        `isHeaderRow` INTEGER NOT NULL,
                        `rowOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_spreadsheet_rows_sheetName` ON `custom_spreadsheet_rows` (`sheetName`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_spreadsheet_rows_sheetName_rowOrder` ON `custom_spreadsheet_rows` (`sheetName`, `rowOrder`)")
            }
        }

        // [W006.6] Lossless v3 -> v4 migration adding picture-based photo columns for Team Crests, Game Covers & Player Headshots
        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `coach_programs` ADD COLUMN `teamLogoPath` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `gaming_campaigns` ADD COLUMN `coverImagePath` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `player_stat_lines` ADD COLUMN `photoPath` TEXT NOT NULL DEFAULT ''")
            }
        }

        // [W009.5] & [W009.6] Lossless v4 -> v5 migration adding token/latency telemetry, bezel trim %, and offline Wi-Fi reparse queue
        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ocr_capture_audits` ADD COLUMN `estimatedTokens` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `ocr_capture_audits` ADD COLUMN `latencyMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `ocr_capture_audits` ADD COLUMN `bezelTrimSavedPct` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `ocr_capture_audits` ADD COLUMN `frameSha256` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `ocr_capture_audits` ADD COLUMN `pendingWifiCloudReparse` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `ocr_capture_audits` ADD COLUMN `queuedFramePath` TEXT NOT NULL DEFAULT ''")
            }
        }

        // Waves 011–014 Lossless v5 -> v6 migration adding Drive Tracker, Schedule Recaps, Def Call-Sheet, Audible Bag & Opponent Presets
        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `game_sessions` ADD COLUMN `activeDriveNumber` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `game_sessions` ADD COLUMN `oppAvgStartYardLine` INTEGER NOT NULL DEFAULT 25")
                db.execSQL("ALTER TABLE `game_sessions` ADD COLUMN `isArchivedCompletedGame` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `game_sessions` ADD COLUMN `completedRecapHeadline` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `game_sessions` ADD COLUMN `sessionWeekNumber` INTEGER NOT NULL DEFAULT 1")

                db.execSQL("ALTER TABLE `play_call_logs` ADD COLUMN `driveNumber` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `play_call_logs` ADD COLUMN `isDefensiveCallLog` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `play_call_logs` ADD COLUMN `oppPersonnelTag` TEXT NOT NULL DEFAULT 'PERS_11'")
                db.execSQL("ALTER TABLE `play_call_logs` ADD COLUMN `defPressureTypeTag` TEXT NOT NULL DEFAULT 'FOUR_MAN_RUSH'")
                db.execSQL("ALTER TABLE `play_call_logs` ADD COLUMN `oppThreatTag` TEXT NOT NULL DEFAULT 'NONE'")

                db.execSQL("ALTER TABLE `playbook_counter_notes` ADD COLUMN `audibleSlotTag` TEXT NOT NULL DEFAULT 'SQUARE_X'")
                db.execSQL("ALTER TABLE `playbook_counter_notes` ADD COLUMN `hotRouteShorthand` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `playbook_counter_notes` ADD COLUMN `isStarredBreadAndButter` INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `opponent_defensive_presets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `programId` INTEGER NOT NULL,
                        `normalizedOpponentKey` TEXT NOT NULL,
                        `opponentDisplayName` TEXT NOT NULL,
                        `preferredBaseShell` TEXT NOT NULL,
                        `preferredPressureTag` TEXT NOT NULL,
                        `primaryThreatTag` TEXT NOT NULL,
                        `coachingAdjustmentsNote` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        FOREIGN KEY(`programId`) REFERENCES `coach_programs`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_opponent_defensive_presets_programId` ON `opponent_defensive_presets` (`programId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_opponent_defensive_presets_programId_normalizedOpponentKey` ON `opponent_defensive_presets` (`programId`, `normalizedOpponentKey`)")
            }
        }

        // [W015.2]..[W015.5] Lossless v6 -> v7 migration adding Stadium Hero Banner, TeamBuilder Wordmark & Dual Colors, and Game Highlight Photos
        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `coach_programs` ADD COLUMN `stadiumBannerPath` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `coach_programs` ADD COLUMN `wordmarkBannerPath` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `coach_programs` ADD COLUMN `customPrimaryHex` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `coach_programs` ADD COLUMN `customSecondaryHex` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `game_sessions` ADD COLUMN `highlightPhotoPaths` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun build(context: Context): SidelineIqDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SidelineIqDatabase::class.java,
                "sideline_iq_v1.db"
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
