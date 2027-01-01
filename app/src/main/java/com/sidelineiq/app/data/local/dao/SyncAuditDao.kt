package com.sidelineiq.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sidelineiq.app.data.local.entity.OcrCaptureAuditEntity
import com.sidelineiq.app.data.local.entity.WebhookSyncCursorEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncAuditDao {

    @Query("SELECT * FROM webhook_sync_cursors WHERE programId = :programId LIMIT 1")
    fun observeWebhookCursor(programId: Long): Flow<WebhookSyncCursorEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWebhookCursor(cursor: WebhookSyncCursorEntity): Long

    @Query("SELECT * FROM ocr_capture_audits ORDER BY capturedAtEpochMs DESC LIMIT 20")
    fun observeRecentOcrAudits(): Flow<List<OcrCaptureAuditEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOcrAudit(audit: OcrCaptureAuditEntity): Long
}
