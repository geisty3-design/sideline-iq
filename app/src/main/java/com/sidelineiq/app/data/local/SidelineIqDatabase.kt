package com.sidelineiq.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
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
 * All programs, game sessions, playbooks, NIL targets, recruits, cap sheets, and draft boards
 * are entered directly by the coach (or captured via 5x Telephoto TV OCR / Madden Webhook).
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
    version = 1,
    exportSchema = false
)
@TypeConverters(SidelineConverters::class)
abstract class SidelineIqDatabase : RoomDatabase() {

    abstract fun gameDayDao(): GameDayDao
    abstract fun dynastyDao(): DynastyDao
    abstract fun franchiseDao(): FranchiseDao
    abstract fun syncAuditDao(): SyncAuditDao

    companion object {
        fun build(context: Context): SidelineIqDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                SidelineIqDatabase::class.java,
                "sideline_iq_v1.db"
            )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
