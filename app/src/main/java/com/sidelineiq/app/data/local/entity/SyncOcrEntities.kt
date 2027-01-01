package com.sidelineiq.app.data.local.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sidelineiq.app.core.model.OcrScreenTarget
import kotlinx.serialization.Serializable

@Immutable
@Serializable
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

@Immutable
@Serializable
@Entity(
    tableName = "ocr_capture_audits",
    indices = [Index("capturedAtEpochMs")]
)
data class OcrCaptureAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val screenTarget: OcrScreenTarget,
    val opticalZoomRatio: Float,
    val extractorEngine: String,
    val extractedRowCount: Int,
    val bitmapReleasedBytes: Long,
    val softLimitCompliant: Boolean,
    val capturedAtEpochMs: Long = System.currentTimeMillis()
)
