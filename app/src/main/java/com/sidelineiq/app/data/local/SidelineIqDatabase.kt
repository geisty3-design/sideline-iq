package com.sidelineiq.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.sidelineiq.app.data.local.dao.DynastyDao
import com.sidelineiq.app.data.local.dao.FranchiseDao
import com.sidelineiq.app.data.local.dao.GameDayDao
import com.sidelineiq.app.data.local.dao.SyncAuditDao
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.CoachProgramEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.local.entity.OcrCaptureAuditEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.data.local.entity.WebhookSyncCursorEntity

/**
 * Clean-slate Room database — ZERO premade teams, recruits, contracts, or fake scores.
 * Upgraded in Wave 004:
 * - [W004.1] Lossless MIGRATION_1_2 adding composite index (sessionId, down, fieldZone) on play_call_logs
 * - [W004.2] Explicit SQLite Write-Ahead Logging (JournalMode.WRITE_AHEAD_LOGGING)
 * - [W004.3] Canonical Room schema JSON export enabled (schemas/com.sidelineiq.app.data.local.SidelineIqDatabase/)
 */
@Database(
    entities = [
        CoachProgramEntity::class,
        GameSessionEntity::class,
        PlayCallLogEntity::class,
        PlaybookCounterNoteEntity::class,
        DynastyBudgetEntity::class,
        NilValuationEntity::class,
        CfbRecruitEntity::class,
        MaddenPlayerContractEntity::class,
        MaddenDraftProspectEntity::class,
        WebhookSyncCursorEntity::class,
        OcrCaptureAuditEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(SidelineConverters::class)
abstract class SidelineIqDatabase : RoomDatabase() {

    abstract fun gameDayDao(): GameDayDao
    abstract fun dynastyDao(): DynastyDao
    abstract fun franchiseDao(): FranchiseDao
    abstract fun syncAuditDao(): SyncAuditDao

    companion object {
        const val COMPOSITE_SITUATIONAL_INDEX_SQL: String =
            "CREATE INDEX IF NOT EXISTS `index_play_call_logs_sessionId_down_fieldZone` ON `play_call_logs` (`sessionId`, `down`, `fieldZone`)"

        // [W004.1] Non-destructive migration so phones upgrading from Wave 001 -> Wave 004 keep 100% of user data
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(COMPOSITE_SITUATIONAL_INDEX_SQL)
            }
        }

        fun build(context: Context): SidelineIqDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SidelineIqDatabase::class.java,
                "sideline_iq_v1.db"
            )
                // [W004.2] Explicit SQLite WAL for lock-free concurrent 5x TV OCR writes and Top 40% HUD reads
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
