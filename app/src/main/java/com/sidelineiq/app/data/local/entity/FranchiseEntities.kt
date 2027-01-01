package com.sidelineiq.app.data.local.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.MaddenDevTrait
import kotlinx.serialization.Serializable

@Immutable
@Serializable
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
        Index(value = ["externalMaddenRosterId"], unique = true)
    ]
)
data class MaddenPlayerContractEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val externalMaddenRosterId: String? = null,
    val fullName: String,
    val position: String,
    val depthOrder: Int,
    val age: Int,
    val overallRating: Int,
    val devTrait: MaddenDevTrait,
    val contractYearsLeft: Int,
    val baseSalaryMillions: Double,
    val proratedBonusMillions: Double,
    val totalPenaltyDeadCapMillions: Double,
    val plannedCapAction: CapActionType = CapActionType.KEEP
)

@Immutable
@Serializable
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
    val combineGradeScore: Int,
    val scoutingLetterGrade: String,
    val linkedCfbRecruitId: Long? = null,
    val cfbStorylineNotes: String? = null
)
