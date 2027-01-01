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

    // [W004.7] Full-table snapshot & restore queries
    @Query("SELECT * FROM webhook_sync_cursors ORDER BY id ASC")
    suspend fun getAllWebhookCursors(): List<WebhookSyncCursorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWebhookCursors(cursors: List<WebhookSyncCursorEntity>)

    @Query("SELECT * FROM ocr_capture_audits ORDER BY id ASC")
    suspend fun getAllOcrAudits(): List<OcrCaptureAuditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllOcrAudits(audits: List<OcrCaptureAuditEntity>)

    // [W009.6] Offline metadata-hashed captures queued for Wi-Fi cloud re-parse
    @Query("SELECT COUNT(*) FROM ocr_capture_audits WHERE pendingWifiCloudReparse = 1")
    fun observePendingOfflineCount(): Flow<Int>

    @Query("SELECT * FROM ocr_capture_audits WHERE pendingWifiCloudReparse = 1 ORDER BY capturedAtEpochMs ASC")
    suspend fun getPendingOfflineCloudAudits(): List<OcrCaptureAuditEntity>

    @Query("UPDATE ocr_capture_audits SET pendingWifiCloudReparse = 0, queuedFramePath = '', extractorEngine = :updatedEngine WHERE id = :auditId")
    suspend fun markOfflineAuditReparsed(auditId: Long, updatedEngine: String)
}
