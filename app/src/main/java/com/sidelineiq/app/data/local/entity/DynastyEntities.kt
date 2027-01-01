package com.sidelineiq.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.RecruitActionRecommendation
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade

@Entity(
    tableName = "dynasty_budgets",
    foreignKeys = [
        ForeignKey(
            entity = CoachProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("programId")]
)
data class DynastyBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val seasonYear: Int,
    val totalDynastyPoints: Int,
    val coordinatorStaffPts: Int,
    val supportStaffBuffPts: Int,
    val facilitiesTierPts: Int,
    val equipmentTierPts: Int,
    val recruitingNilPts: Int,
    val rosterRetentionNilPts: Int,
    val activeStaffBuffSummary: String
)

@Entity(
    tableName = "nil_valuations",
    foreignKeys = [
        ForeignKey(
            entity = CoachProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("programId")]
)
data class NilValuationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val athleteName: String,
    val position: String,
    val isReturningPlayer: Boolean, // true = Roster Retention, false = HS/Portal Recruit
    val overallOrStarLabel: String,
    val expectedNilThousands: Int, // e.g., 750 = $750K
    val offeredNilThousands: Int,
    val riskLevel: NilRiskLevel
)

@Entity(
    tableName = "cfb_recruits",
    foreignKeys = [
        ForeignKey(
            entity = CoachProgramEntity::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("programId"), Index(value = ["programId", "stage"])]
)
data class CfbRecruitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val fullName: String,
    val position: String,
    val starRating: Int, // 1..5
    val archetype: String,
    val stage: RecruitStage,
    val weeklyHoursAllocated: Int, // 0..80
    val maxHoursCap: Int = 65,
    val pipelineTier: Int, // 0..5
    val dealbreakerName: String,
    val myDealbreakerGrade: SchoolGrade,
    val requiredDealbreakerGrade: SchoolGrade,
    val pitchName: String,
    val motivatorGrade1: SchoolGrade,
    val motivatorGrade2: SchoolGrade,
    val motivatorGrade3: SchoolGrade,
    val knownMotivatorCount: Int, // 0..3 discovered checkmark motivators
    val rivalSchoolName: String,
    val leadMarginPoints: Int, // positive = ahead, negative = trailing, <150 on VERBAL = Flip Risk
    val recommendedAction: RecruitActionRecommendation,
    val flipRiskLevel: FlipRiskLevel,
    val exportToMaddenDraftStoryline: String? = null // Non-null tags player for Madden 27 Draft Board bridge
)
