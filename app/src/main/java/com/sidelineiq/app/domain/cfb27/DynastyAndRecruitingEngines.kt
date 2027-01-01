package com.sidelineiq.app.domain.cfb27

import androidx.compose.runtime.Immutable
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.RecruitActionRecommendation
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import kotlin.math.roundToInt

@Immutable
data class DynastyBudgetSummary(
    val allocatedPoints: Int,
    val remainingPoints: Int,
    val staffSharePct: Int,
    val facilitiesAndEquipSharePct: Int,
    val nilTotalSharePct: Int,
    val healthAdvisory: String
)

@Immutable
data class NilValuationEvaluation(
    val overpayDeltaThousands: Int,
    val overpayPct: Double,
    val riskLevel: NilRiskLevel,
    val warningMessage: String
)

@Immutable
data class RecruitPitchEvaluation(
    val isDealbreakerViolated: Boolean,
    val compositePitchScore: Int, // max 36 (three A+ grades = 12*3)
    val pipelineBonusMultiplier: Double,
    val recommendedAction: RecruitActionRecommendation,
    val flipRiskLevel: FlipRiskLevel,
    val coachingNote: String
)

/**
 * Pure Kotlin domain engines for EA Sports College Football 27 Dynasty Mode.
 */
object DynastyAndRecruitingEngines {

    const val CAUTION_OVERPAY_THRESHOLD_PCT: Double = 5.0
    const val FLOOR_INFLATION_THRESHOLD_PCT: Double = 12.0

    fun summarizeBudget(budget: DynastyBudgetEntity): DynastyBudgetSummary {
        val staffPts = budget.coordinatorStaffPts + budget.supportStaffBuffPts
        val facPts = budget.facilitiesTierPts + budget.equipmentTierPts
        val nilPts = budget.recruitingNilPts + budget.rosterRetentionNilPts
        val allocated = staffPts + facPts + nilPts
        val remaining = budget.totalDynastyPoints - allocated
        val denom = budget.totalDynastyPoints.coerceAtLeast(1).toDouble()

        val staffPct = ((staffPts / denom) * 100.0).roundToInt()
        val facPct = ((facPts / denom) * 100.0).roundToInt()
        val nilPct = ((nilPts / denom) * 100.0).roundToInt()

        val retentionShareOfNil = if (nilPts > 0) (budget.rosterRetentionNilPts * 100) / nilPts else 0
        val advisory = when {
            remaining < 0 -> "OVER BUDGET (${remaining} pts): Trim Facilities/Recruiting NIL before week advance!"
            retentionShareOfNil < 32 -> "Retention Warning: Only $retentionShareOfNil% of NIL pool protects returning starters from Portal poaching."
            else -> "Balanced Blueprint: $remaining Dynasty Pts in reserve • ${budget.activeStaffBuffSummary}"
        }

        return DynastyBudgetSummary(
            allocatedPoints = allocated,
            remainingPoints = remaining,
            staffSharePct = staffPct,
            facilitiesAndEquipSharePct = facPct,
            nilTotalSharePct = nilPct,
            healthAdvisory = advisory
        )
    }

    /**
     * Smart NIL Guardrail: compares Expected NIL vs Offered NIL and flags offers that permanently inflate
     * positional NIL market floors in CFB 27 Dynasty.
     */
    fun evaluateNilOffer(
        position: String,
        expectedNilThousands: Int,
        offeredNilThousands: Int
    ): NilValuationEvaluation {
        val safeExpected = expectedNilThousands.coerceAtLeast(1)
        val delta = offeredNilThousands - safeExpected
        val rawPct = (delta.toDouble() / safeExpected.toDouble()) * 100.0
        val roundedPct = (rawPct * 10.0).roundToInt() / 10.0

        val risk = when {
            roundedPct > FLOOR_INFLATION_THRESHOLD_PCT -> NilRiskLevel.FLOOR_INFLATION_ALERT
            roundedPct > CAUTION_OVERPAY_THRESHOLD_PCT -> NilRiskLevel.CAUTION
            else -> NilRiskLevel.SAFE
        }

        val message = when (risk) {
            NilRiskLevel.FLOOR_INFLATION_ALERT ->
                "STOP: +$roundedPct% ($${delta}K overpay) permanently inflates your $position locker-room NIL floor next offseason!"
            NilRiskLevel.CAUTION ->
                "Caution (+$roundedPct%): Slight premium ($${delta}K). Acceptable only for 5★ / 90+ OVR difference-makers."
            NilRiskLevel.SAFE ->
                if (delta < 0) {
                    "Value Deal (${roundedPct}%): $${-delta}K below market; monitor rival NIL counter-offers."
                } else {
                    "Safe Market Offer (+$roundedPct%): Protects permanent $position NIL baseline."
                }
        }

        return NilValuationEvaluation(
            overpayDeltaThousands = delta,
            overpayPct = roundedPct,
            riskLevel = risk,
            warningMessage = message
        )
    }

    /**
     * Evaluates a CFB 27 recruit across the 5-stage funnel (`OPEN -> TOP_5 -> TOP_3 -> VERBAL_COMMIT -> HARD_COMMIT`),
     * solving Soft Sell vs Hard Sell pitch efficiency and detecting Verbal Commit Flip Risks before Early Signing Day.
     */
    fun evaluateRecruitFunnel(
        stage: RecruitStage,
        knownMotivatorCount: Int,
        motivator1: SchoolGrade,
        motivator2: SchoolGrade,
        motivator3: SchoolGrade,
        myDealbreakerGrade: SchoolGrade,
        requiredDealbreakerGrade: SchoolGrade,
        pipelineTier: Int,
        leadMarginPoints: Int,
        rivalSchool: String
    ): RecruitPitchEvaluation {
        val dealbreakerViolated = myDealbreakerGrade.numericScore < requiredDealbreakerGrade.numericScore
        val compositeScore = motivator1.numericScore + motivator2.numericScore + motivator3.numericScore
        val pipelineMultiplier = 1.0 + (pipelineTier.coerceIn(0, 5) * 0.08) // Up to 1.40x on Tier 5 Pipeline

        if (stage == RecruitStage.HARD_COMMIT) {
            return RecruitPitchEvaluation(
                isDealbreakerViolated = dealbreakerViolated,
                compositePitchScore = compositeScore,
                pipelineBonusMultiplier = pipelineMultiplier,
                recommendedAction = RecruitActionRecommendation.LOCKED_CONSERVE_HOURS,
                flipRiskLevel = FlipRiskLevel.NONE,
                coachingNote = "Hard Commit Signed: Strip weekly hours to 0 and reallocate to Top-3 battles."
            )
        }

        // Flip Risk detection on Verbal Commits (before locking into Hard Commit)
        val flipRisk = when {
            stage == RecruitStage.VERBAL_COMMIT && (dealbreakerViolated || leadMarginPoints <= 120) ->
                FlipRiskLevel.HIGH_FLIP_ALERT
            stage == RecruitStage.VERBAL_COMMIT && leadMarginPoints <= 250 ->
                FlipRiskLevel.WATCH
            stage == RecruitStage.TOP_3 && leadMarginPoints in -100..90 ->
                FlipRiskLevel.WATCH
            else -> FlipRiskLevel.NONE
        }

        val action = when {
            stage == RecruitStage.VERBAL_COMMIT && flipRisk == FlipRiskLevel.HIGH_FLIP_ALERT ->
                RecruitActionRecommendation.URGENT_VISIT_FLIP_DEFENSE
            stage == RecruitStage.OPEN && knownMotivatorCount == 0 ->
                RecruitActionRecommendation.SCOUT_AND_DM
            stage == RecruitStage.OPEN || knownMotivatorCount < 2 ->
                RecruitActionRecommendation.SEND_THE_HOUSE
            // CFB Hard Sell math: 3 grades summing >= 24 (e.g., B/B/B or A+/A/C+) outperforms Send The House per hour!
            compositeScore >= 24 && knownMotivatorCount >= 2 ->
                RecruitActionRecommendation.HARD_SELL
            compositeScore in 19..23 ->
                RecruitActionRecommendation.SOFT_SELL
            else ->
                RecruitActionRecommendation.SWAY_PITCH
        }

        val note = when {
            dealbreakerViolated ->
                "DEALBREAKER LOCKOUT (${myDealbreakerGrade.display} < ${requiredDealbreakerGrade.display}): Fix stat/grade immediately or $rivalSchool steals!"
            flipRisk == FlipRiskLevel.HIGH_FLIP_ALERT ->
                "FLIP ALERT vs $rivalSchool (+$leadMarginPoints pt margin): Keep Hard Sell + Complimentary Visit active until Hard Commit!"
            action == RecruitActionRecommendation.HARD_SELL ->
                "Hard Sell Optimal (Score $compositeScore/36 × ${String.format(java.util.Locale.US, "%.2fx", pipelineMultiplier)} T$pipelineTier Pipe)."
            action == RecruitActionRecommendation.SOFT_SELL ->
                "Soft Sell Window ($compositeScore/36): Pair 20-hr Soft Sell + DM/Friends & Family to uncover 3rd checkmark."
            action == RecruitActionRecommendation.SWAY_PITCH ->
                "Low Grade Alignment ($compositeScore/36): Run Sway to unlock a higher-graded pitch triad."
            else ->
                "Build raw influence with Send The House until Top 5 unlocks pitch cards."
        }

        return RecruitPitchEvaluation(
            isDealbreakerViolated = dealbreakerViolated,
            compositePitchScore = compositeScore,
            pipelineBonusMultiplier = pipelineMultiplier,
            recommendedAction = action,
            flipRiskLevel = flipRisk,
            coachingNote = note
        )
    }

    fun recalculateEntity(recruit: CfbRecruitEntity): CfbRecruitEntity {
        val eval = evaluateRecruitFunnel(
            stage = recruit.stage,
            knownMotivatorCount = recruit.knownMotivatorCount,
            motivator1 = recruit.motivatorGrade1,
            motivator2 = recruit.motivatorGrade2,
            motivator3 = recruit.motivatorGrade3,
            myDealbreakerGrade = recruit.myDealbreakerGrade,
            requiredDealbreakerGrade = recruit.requiredDealbreakerGrade,
            pipelineTier = recruit.pipelineTier,
            leadMarginPoints = recruit.leadMarginPoints,
            rivalSchool = recruit.rivalSchoolName
        )
        val adjustedHours = if (recruit.stage == RecruitStage.HARD_COMMIT) 0 else recruit.weeklyHoursAllocated
        return recruit.copy(
            weeklyHoursAllocated = adjustedHours,
            recommendedAction = eval.recommendedAction,
            flipRiskLevel = eval.flipRiskLevel
        )
    }
}
