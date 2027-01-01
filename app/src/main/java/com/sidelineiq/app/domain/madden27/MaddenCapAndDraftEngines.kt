package com.sidelineiq.app.domain.madden27

import androidx.compose.runtime.Immutable
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Immutable
data class CapMoveSimulation(
    val currentCapHitMillions: Double,
    val projectedNewCapHitMillions: Double,
    val netCurrentYearSavingsMillions: Double,
    val deadCapThisYearMillions: Double,
    val deadCapNextYearMillions: Double,
    val isRegressionCliffAlert: Boolean,
    val summaryNote: String
)

@Immutable
data class ProspectGradeEvaluation(
    val trueTalentScore: Int,
    val projectedTierLabel: String,
    val archetypeFitNote: String
)

/**
 * Pure Kotlin NFL Salary Cap & Draft Scouting engines for Madden NFL 27 Franchise Mode.
 */
object MaddenCapAndDraftEngines {

    const val NFL_MINIMUM_BASE_MILLIONS: Double = 1.25

    fun simulateCapMove(
        contract: MaddenPlayerContractEntity,
        action: CapActionType = contract.plannedCapAction
    ): CapMoveSimulation {
        val currentHit = round1(contract.baseSalaryMillions + contract.proratedBonusMillions)
        val yearsForProration = min(5, max(2, contract.contractYearsLeft))
        val isCliff = contract.age >= contract.devTrait.primeCeilingAge

        return when (action) {
            CapActionType.KEEP -> CapMoveSimulation(
                currentCapHitMillions = currentHit,
                projectedNewCapHitMillions = currentHit,
                netCurrentYearSavingsMillions = 0.0,
                deadCapThisYearMillions = 0.0,
                deadCapNextYearMillions = 0.0,
                isRegressionCliffAlert = isCliff,
                summaryNote = if (isCliff) {
                    "Regression Watch (Age ${contract.age} ≥ ${contract.devTrait.primeCeilingAge}): Monitor OVR/SPD drop."
                } else {
                    "Prime Window (${contract.devTrait.label}): Hold current cap structure."
                }
            )

            CapActionType.RESTRUCTURE -> {
                // Convert convertible base salary above NFL vet minimum into signing bonus prorated across remaining years (up to 5)
                val convertibleBase = max(0.0, contract.baseSalaryMillions - NFL_MINIMUM_BASE_MILLIONS)
                val newThisYearProration = convertibleBase / yearsForProration.toDouble()
                val savings = round1(convertibleBase - newThisYearProration)
                val newHit = round1(currentHit - savings)
                val addedFuturePerYear = round1(newThisYearProration)
                CapMoveSimulation(
                    currentCapHitMillions = currentHit,
                    projectedNewCapHitMillions = newHit,
                    netCurrentYearSavingsMillions = savings,
                    deadCapThisYearMillions = 0.0,
                    deadCapNextYearMillions = addedFuturePerYear,
                    isRegressionCliffAlert = isCliff,
                    summaryNote = "Frees +$${savings}M in 2027 cap; pushes +$${addedFuturePerYear}M/yr onto next ${yearsForProration - 1} yrs."
                )
            }

            CapActionType.EXTEND -> {
                // Smooth current base salary by 35% via fresh 3-year extension bonus spread
                val smoothedReduction = round1(contract.baseSalaryMillions * 0.35)
                val newHit = round1(max(NFL_MINIMUM_BASE_MILLIONS, currentHit - smoothedReduction))
                CapMoveSimulation(
                    currentCapHitMillions = currentHit,
                    projectedNewCapHitMillions = newHit,
                    netCurrentYearSavingsMillions = smoothedReduction,
                    deadCapThisYearMillions = 0.0,
                    deadCapNextYearMillions = round1(smoothedReduction * 0.5),
                    isRegressionCliffAlert = isCliff,
                    summaryNote = if (isCliff) {
                        "Caution: Extending at Age ${contract.age} risks dead-money trap past ${contract.devTrait.primeCeilingAge}!"
                    } else {
                        "Core Extension: Locks ${contract.devTrait.label} talent & lowers 2027 hit by $${smoothedReduction}M."
                    }
                )
            }

            CapActionType.TRADE -> {
                // Trading accelerates all remaining prorated signing bonus into current season dead cap, clearing base salary
                val deadNow = round1(contract.totalPenaltyDeadCapMillions)
                val savings = round1(currentHit - deadNow)
                CapMoveSimulation(
                    currentCapHitMillions = currentHit,
                    projectedNewCapHitMillions = deadNow,
                    netCurrentYearSavingsMillions = savings,
                    deadCapThisYearMillions = deadNow,
                    deadCapNextYearMillions = 0.0,
                    isRegressionCliffAlert = isCliff,
                    summaryNote = "Trade clears $${contract.baseSalaryMillions}M base (Net ${fmtSigned(savings)}M after $${deadNow}M accelerated bonus)."
                )
            }

            CapActionType.PRE_JUNE1_CUT -> {
                val deadNow = round1(contract.totalPenaltyDeadCapMillions)
                val savings = round1(currentHit - deadNow)
                CapMoveSimulation(
                    currentCapHitMillions = currentHit,
                    projectedNewCapHitMillions = deadNow,
                    netCurrentYearSavingsMillions = savings,
                    deadCapThisYearMillions = deadNow,
                    deadCapNextYearMillions = 0.0,
                    isRegressionCliffAlert = isCliff,
                    summaryNote = "Pre-6/1 Cut absorbs full $${deadNow}M dead cap now (Net ${fmtSigned(savings)}M; $0 dead next year)."
                )
            }

            CapActionType.POST_JUNE1_CUT -> {
                // Post-June 1 keeps only current year's prorated bonus on 2027 books and defers remaining penalty to 2028
                val deadThisYear = round1(min(contract.proratedBonusMillions, contract.totalPenaltyDeadCapMillions))
                val deadNextYear = round1(max(0.0, contract.totalPenaltyDeadCapMillions - deadThisYear))
                val savings = round1(currentHit - deadThisYear)
                CapMoveSimulation(
                    currentCapHitMillions = currentHit,
                    projectedNewCapHitMillions = deadThisYear,
                    netCurrentYearSavingsMillions = savings,
                    deadCapThisYearMillions = deadThisYear,
                    deadCapNextYearMillions = deadNextYear,
                    isRegressionCliffAlert = isCliff,
                    summaryNote = "Post-6/1 Cut frees +$${savings}M now ($${deadThisYear}M 2027 dead / $${deadNextYear}M 2028 dead)."
                )
            }
        }
    }

    fun gradeDraftProspect(prospect: MaddenDraftProspectEntity): ProspectGradeEvaluation {
        val speedBonus = when {
            prospect.position in setOf("WR", "CB", "FS", "RB") && prospect.fortyYardDashSeconds <= 4.38 -> 6
            prospect.position in setOf("EDGE", "OLB", "TE", "LB") && prospect.fortyYardDashSeconds <= 4.55 -> 6
            prospect.fortyYardDashSeconds <= 4.48 -> 4
            else -> 0
        }
        val cfbStorylineBoost = if (prospect.linkedCfbRecruitId != null) 3 else 0
        val score = (prospect.combineGradeScore + speedBonus + cfbStorylineBoost).coerceIn(50, 99)

        val tier = when {
            score >= 94 -> "Blue-Chip Hidden/X-Factor Ceiling"
            score >= 88 -> "Day-1 Starter (Star+ Projection)"
            score >= 80 -> "Rotational Contributor (Rd 2-3 Value)"
            else -> "Developmental Depth / Practice Squad"
        }

        val fit = buildString {
            append("${prospect.fortyYardDashSeconds}s 40-yd • Combine ${prospect.combineGradeScore}")
            if (!prospect.cfbStorylineNotes.isNullOrBlank()) {
                append(" • ${prospect.cfbStorylineNotes}")
            }
        }

        return ProspectGradeEvaluation(
            trueTalentScore = score,
            projectedTierLabel = tier,
            archetypeFitNote = fit
        )
    }

    /**
     * Bridges a graduating CFB 27 Dynasty recruit/player into a Madden 27 Draft Prospect entity.
     */
    fun bridgeCfbGraduateToMaddenProspect(
        maddenProgramId: Long,
        cfbRecruit: CfbRecruitEntity,
        cfbSchoolName: String,
        nextBoardRank: Int
    ): MaddenDraftProspectEntity {
        val estimatedForty = when (cfbRecruit.position) {
            "CB", "WR", "ATH" -> 4.37
            "RB", "FS", "SS" -> 4.43
            "QB", "EDGE", "LB", "TE" -> 4.56
            else -> 4.92
        }
        val combineScore = (76 + (cfbRecruit.starRating * 4)).coerceIn(78, 97)
        val letter = if (cfbRecruit.starRating >= 5) "A+" else if (cfbRecruit.starRating == 4) "A" else "B+"

        return MaddenDraftProspectEntity(
            programId = maddenProgramId,
            fullName = cfbRecruit.fullName,
            college = cfbSchoolName,
            position = cfbRecruit.position,
            archetype = cfbRecruit.archetype,
            projectedRound = if (cfbRecruit.starRating >= 4) 1 else 2,
            customBoardRank = nextBoardRank,
            fortyYardDashSeconds = estimatedForty,
            combineGradeScore = combineScore,
            scoutingLetterGrade = letter,
            linkedCfbRecruitId = cfbRecruit.id,
            cfbStorylineNotes = cfbRecruit.exportToMaddenDraftStoryline
                ?: "${cfbRecruit.starRating}★ CFB 27 Dynasty Graduate ($cfbSchoolName)"
        )
    }

    private fun round1(value: Double): Double = (value * 10.0).roundToInt() / 10.0

    private fun fmtSigned(value: Double): String = if (value >= 0) "+$$value" else "-$${-value}"
}
