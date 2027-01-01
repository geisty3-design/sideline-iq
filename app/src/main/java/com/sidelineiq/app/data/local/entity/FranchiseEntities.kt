package com.sidelineiq.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.MaddenDevTrait

@Entity(
    tableName = "madden_player_contracts",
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
        // Unique external ID ready for idempotent Madden 27 Companion App Firebase Webhook JSON upserts
        Index(value = ["externalMaddenRosterId"], unique = true)
    ]
)
data class MaddenPlayerContractEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val externalMaddenRosterId: String? = null,
    val fullName: String,
    val position: String,
    val depthOrder: Int, // 1 = Starter, 2 = Backup, 3 = Depth
    val age: Int,
    val overallRating: Int,
    val devTrait: MaddenDevTrait,
    val contractYearsLeft: Int, // 1..7
    val baseSalaryMillions: Double,
    val proratedBonusMillions: Double,
    val totalPenaltyDeadCapMillions: Double,
    val plannedCapAction: CapActionType = CapActionType.KEEP
)

@Entity(
    tableName = "madden_draft_prospects",
    foreignKeys = [
        ForeignKey(
            entity = CoachProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CfbRecruitEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedCfbRecruitId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("programId"), Index("linkedCfbRecruitId")]
)
data class MaddenDraftProspectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val fullName: String,
    val college: String,
    val position: String,
    val archetype: String,
    val projectedRound: Int,
    val customBoardRank: Int,
    val fortyYardDashSeconds: Double,
    val combineGradeScore: Int, // 50..99
    val scoutingLetterGrade: String, // "A+", "A", "B+"
    val linkedCfbRecruitId: Long? = null,
    val cfbStorylineNotes: String? = null
)
