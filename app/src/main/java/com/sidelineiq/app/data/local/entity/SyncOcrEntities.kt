package com.sidelineiq.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sidelineiq.app.core.model.OcrScreenTarget

@Entity(
    tableName = "webhook_sync_cursors",
    foreignKeys = [
        ForeignKey(
            entity = CoachProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["programId"], unique = true)]
)
data class WebhookSyncCursorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val firebaseWebhookUrl: String,
    val franchiseLeagueId: String,
    val lastSyncEpochMs: Long,
    val lastExportSha256: String,
    val lastUpsertedRosterCount: Int,
    val syncStatusMessage: String
)

@Entity(
    tableName = "ocr_capture_audits",
    indices = [Index("capturedAtEpochMs")]
)
data class OcrCaptureAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val screenTarget: OcrScreenTarget,
    val opticalZoomRatio: Float, // 1.0f, 2.0f, 5.0f (Pixel 10 Pro XL 48MP Telephoto)
    val extractorEngine: String, // "ML_KIT_TENSOR_G5" or "GEMINI_HELIUM_JSON"
    val extractedRowCount: Int,
    val bitmapReleasedBytes: Long,
    val softLimitCompliant: Boolean,
    val capturedAtEpochMs: Long = System.currentTimeMillis()
)
