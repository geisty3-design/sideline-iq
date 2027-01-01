package com.sidelineiq.app.domain.gameday

import androidx.compose.runtime.Immutable
import com.sidelineiq.app.core.model.AcceleratedClockRunoff
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.WindVectorAxis
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class FourthDownCall(val label: String) {
    GO_FOR_IT("GO FOR IT"),
    FIELD_GOAL("KICK FIELD GOAL"),
    PUNT("PUNT & PIN")
}

@Immutable
data class FourthDownRecommendation(
    val recommendedCall: FourthDownCall,
    val winProbDeltaPct: Double, // e.g., +6.4 means +6.4% WP over next-best choice
    val conversionProbPct: Int,
    val breakEvenConversionPct: Int, // [W002.6] Minimum conversion % needed for GO FOR IT to beat FG/Punt
    val fieldGoalDistanceYards: Int,
    val maxEffectiveFgRangeYards: Int, // [W002.1] + [W002.2] KPW + Wind calibrated max range
    val fieldGoalMakeProbPct: Int,
    val expectedNetPuntYards: Int, // [W002.5] Coffin-corner net punt expected yardage
    val projectedOppStartYardLine: Int, // [W002.5] Expected opponent starting yard line after punt
    val tacticalRationale: String
)

@Immutable
data class TwoPointDecision(
    val shouldGoForTwo: Boolean,
    val headline: String,
    val rationale: String
)

@Immutable
data class TwoMinuteTempoComparison(
    val spikeClockCostSeconds: Int,
    val hurryUpWarpCostSeconds: Int,
    val cfbFirstDownChainFreezeActive: Boolean,
    val tempoDirective: String
)

@Immutable
data class ClockBurnPlan(
    val canKneelOutImmediately: Boolean,
    val kneelsRequiredIfFirstDownNow: Int,
    val maxClockBurnSecondsCurrentSeries: Int,
    val projectedClockRemainingAfterSeries: Int,
    val firstDownsNeededToIce: Int,
    val standardPaceSnapBurnSeconds: Int, // [W003.2] Accelerated clock runoff per standard huddle play
    val clockRuleSummary: String, // [W003.1] CFB 27 in-bounds 1st-down stop vs Madden 27 continuous runoff
    val defensiveTimeoutDirective: String, // [W003.3] Pre-2:00 vs Post-2:00 defensive timeout call timing
    val intentionalSafetyDirective: String?, // [W003.4] 4th-down <= 0:12 intentional safety / scramble drain
    val twoMinuteTempo: TwoMinuteTempoComparison, // [W003.5] Spike (-3s) vs Hurry-Up warp (-8s..14s)
    val directive: String
)

@Immutable
data class TendencySnapshot(
    val dominantShell: CoverageShell,
    val dominantShellRatePct: Int,
    val successRateWorkedPct: Int,
    val pressureBurnCount: Int,
    val topCounterConcept: String,
    val topCounterRead: String
)

/**
 * Pure tactical decision engine shared across EA Sports College Football 27 and Madden NFL 27.
 * Upgraded for Wave 002 (KPW, Wind Vector, CFB 3OT/Madden Playoff OT, Coffin-Corner Punt, Break-Even %)
 * and Wave 003 (CFB vs Madden 2:00 1st-Down Clock Rules, Accel Runoff, Def TO Timing, Safety Drain, Spike vs Warp).
 */
object GameDayCoachingEngines {

    fun evaluateFourthDown(
        gameTitle: GameTitle,
        yardsToGain: Int,
        yardLineFromOwnGoal: Int, // 1..99 (62 = Opp 38)
        hashMark: HashMark,
        scoreDiff: Int, // myScore - oppScore
        quarter: Int,
        clockSecondsRemaining: Int,
        kickerKpw: Int = 90, // [W002.1] Kicker Kick Power 70..99
        windMph: Int = 0, // [W002.2] -20..+20 mph (- = headwind, + = tailwind or crosswind speed)
        windAxis: WindVectorAxis = WindVectorAxis.HEAD_OR_TAIL
    ): FourthDownRecommendation {
        val clampedYtg = yardsToGain.coerceIn(1, 30)
        val clampedYardLine = yardLineFromOwnGoal.coerceIn(1, 99)
        val clampedKpw = kickerKpw.coerceIn(70, 99)
        val clampedWind = windMph.coerceIn(-20, 20)
        val yardsToEndZone = 100 - clampedYardLine
        val fgDistance = yardsToEndZone + 17

        // Base 4th-down conversion probability (CFB offenses convert short yardage slightly higher, long lower)
        val baseConv = when {
            clampedYtg == 1 -> if (gameTitle == GameTitle.CFB_27) 74 else 72
            clampedYtg == 2 -> 63
            clampedYtg == 3 -> 55
            clampedYtg == 4 -> 48
            clampedYtg <= 6 -> 39
            clampedYtg <= 9 -> 28
            else -> 16
        }

        // [W002.1] Calibrate exact CFB 27 vs Madden 27 max FG range from Kicker Kick Power (70..99)
        val kpwBaseRange = if (gameTitle == GameTitle.CFB_27) {
            43 + ((clampedKpw - 70) * 0.60).roundToInt() // KPW 90 -> 55 yds, KPW 99 -> 60 yds, KPW 70 -> 43 yds
        } else {
            49 + ((clampedKpw - 70) * 0.65).roundToInt() // KPW 90 -> 62 yds, KPW 99 -> 68 yds, KPW 70 -> 49 yds
        }

        // [W002.2] Stadium wind vector modifier (-20..+20 mph Headwind/Tailwind or Crosswind)
        val windRangeDelta = when (windAxis) {
            WindVectorAxis.HEAD_OR_TAIL -> {
                if (clampedWind >= 0) (clampedWind * 0.25).roundToInt() else (clampedWind * 0.35).roundToInt()
            }
            WindVectorAxis.CROSSWIND -> -(abs(clampedWind) / 7)
        }
        val maxRealisticRange = (kpwBaseRange + windRangeDelta).coerceIn(35, 72)

        val windMakeProbDelta = when (windAxis) {
            WindVectorAxis.HEAD_OR_TAIL -> {
                if (clampedWind >= 0) {
                    if (fgDistance >= 45) (clampedWind * 0.45).roundToInt() else (clampedWind * 0.15).roundToInt()
                } else {
                    if (fgDistance >= 38) (clampedWind * 0.90).roundToInt() else (clampedWind * 0.35).roundToInt()
                }
            }
            WindVectorAxis.CROSSWIND -> {
                val crossSpeed = abs(clampedWind)
                val distFactor = if (fgDistance >= 44) 1.05 else 0.55
                -(crossSpeed * distFactor).roundToInt()
            }
        }

        // Field Goal make probability: CFB 27 wide college hashes penalize sharp-angle kicks inside 35
        val hashPenalty = if (gameTitle == GameTitle.CFB_27 && hashMark != HashMark.MIDDLE && yardsToEndZone <= 22) 8 else 2
        val distFromMax = maxRealisticRange - fgDistance
        val rawFgMakeProb = when {
            distFromMax < -4 -> 5
            distFromMax < 0 -> 28 - hashPenalty
            fgDistance >= 50 -> (if (gameTitle == GameTitle.CFB_27) 54 else 68) - hashPenalty + ((clampedKpw - 90) / 2)
            fgDistance >= 42 -> (if (gameTitle == GameTitle.CFB_27) 72 else 84) - hashPenalty + ((clampedKpw - 90) / 3)
            fgDistance >= 33 -> (if (gameTitle == GameTitle.CFB_27) 85 else 93) - hashPenalty
            else -> (if (gameTitle == GameTitle.CFB_27) 94 else 98) - hashPenalty
        }
        val fgMakeProb = (rawFgMakeProb + windMakeProbDelta).coerceIn(1, 99)

        // [W002.5] Coffin-Corner net punt expected yardage curves across OWN 40..OPP 45 gray zone
        val projectedOppStart = when {
            clampedYardLine <= 39 -> (100 - (clampedYardLine + 44)).coerceIn(8, 55)
            clampedYardLine in 40..46 -> 11 // Coffin-corner sky punt pins near Own 11
            clampedYardLine in 47..52 -> 9  // Prime coffin-corner pin inside the 10
            clampedYardLine in 53..57 -> 8  // Gray-zone pooch coffin-corner avoiding touchback
            else -> 16 // Inside Opp 42: high touchback bounce probability averages Own 16
        }
        val expectedNetPunt = ((100 - projectedOppStart) - clampedYardLine).coerceAtLeast(10)
        val isGrayZoneCoffinCorner = clampedYardLine in 40..55

        // Expected Win Probability Index (0..100 scale) for each option
        val lateTrailingUrgency = if (quarter >= 4 && clockSecondsRemaining <= 240 && scoreDiff < 0) {
            if (scoreDiff <= -4) 14.0 else 6.0
        } else 0.0

        val fixedGoSituationOffset = (clampedYardLine * 0.055) + lateTrailingUrgency -
            (if (clampedYardLine < 35) 4.8 else 0.0)
        val goValue = (baseConv * 0.145) + fixedGoSituationOffset

        val fgValue = if (fgDistance <= maxRealisticRange + 2) {
            val fgScoreBoost = if (quarter >= 4 && scoreDiff in -3..-1) 5.5 else if (quarter >= 4 && scoreDiff in 0..3) 3.2 else 0.0
            (fgMakeProb * 0.095) + (clampedYardLine * 0.03) + fgScoreBoost
        } else {
            -10.0
        }

        val coffinCornerBonus = if (isGrayZoneCoffinCorner && clampedYtg >= 6) 1.35 else if (isGrayZoneCoffinCorner) 0.45 else 0.0
        val puntValue = if (clampedYardLine <= 57) {
            8.4 - (clampedYardLine * 0.06) + coffinCornerBonus + (if (scoreDiff > 0 && quarter >= 4) 1.5 else 0.0)
        } else {
            2.2 // Punting inside Opp 42 sacrifices massive field equity
        }

        // [W002.6] Solve exact break-even conversion threshold (Need >= X%) where GO_FOR_IT equals best alternative
        val bestAlternativeValue = max(fgValue, puntValue)
        val breakEvenPct = ceil((bestAlternativeValue - fixedGoSituationOffset) / 0.145)
            .toInt()
            .coerceIn(12, 95)

        val options = listOf(
            FourthDownCall.GO_FOR_IT to goValue,
            FourthDownCall.FIELD_GOAL to fgValue,
            FourthDownCall.PUNT to puntValue
        ).sortedByDescending { it.second }

        val best = options[0]
        val runnerUp = options[1]
        val wpDelta = ((best.second - runnerUp.second) * 10.0).roundToInt() / 10.0

        val spotLabel = if (clampedYardLine > 50) "OPP ${100 - clampedYardLine}" else "OWN $clampedYardLine"
        val windTag = if (clampedWind != 0) {
            when (windAxis) {
                WindVectorAxis.HEAD_OR_TAIL -> if (clampedWind > 0) " [+${clampedWind}mph Tail]" else " [${clampedWind}mph Head]"
                WindVectorAxis.CROSSWIND -> " [${abs(clampedWind)}mph Cross]"
            }
        } else ""

        val rationale = when (best.first) {
            FourthDownCall.GO_FOR_IT ->
                "4th & $clampedYtg at $spotLabel ($baseConv% >= $breakEvenPct% break-even) beats ${runnerUp.first.label} ($fgDistance-yd FG = $fgMakeProb%$windTag)."
            FourthDownCall.FIELD_GOAL ->
                "$fgDistance-yd FG ($fgMakeProb% make, KPW $clampedKpw max ${maxRealisticRange}yd$windTag) beats $baseConv% 4th-down conversion (Need >= $breakEvenPct%)."
            FourthDownCall.PUNT ->
                "Coffin-corner punt from $spotLabel nets ~${expectedNetPunt} yds (pins Opp @ OWN $projectedOppStart) vs $baseConv% conv (Need >= $breakEvenPct%)."
        }

        return FourthDownRecommendation(
            recommendedCall = best.first,
            winProbDeltaPct = max(0.3, wpDelta),
            conversionProbPct = baseConv,
            breakEvenConversionPct = breakEvenPct,
            fieldGoalDistanceYards = fgDistance,
            maxEffectiveFgRangeYards = maxRealisticRange,
            fieldGoalMakeProbPct = fgMakeProb,
            expectedNetPuntYards = expectedNetPunt,
            projectedOppStartYardLine = projectedOppStart,
            tacticalRationale = rationale
        )
    }

    /**
     * Evaluates 2-Point Conversion vs 1-Point PAT using modern analytics, CFB 27 2OT/3OT+ Alternating Shootout rules
     * ([W002.3]), and Madden 27 Regular-Season vs Postseason Guaranteed-Possession Overtime rules ([W002.4]).
     * [scoreDiffAfterSix] = (myScore - oppScore) immediately AFTER scoring a 6-point TD, BEFORE PAT/2-Pt.
     */
    fun evaluateTwoPointChart(
        scoreDiffAfterSix: Int,
        quarter: Int,
        clockSecondsRemaining: Int,
        gameTitle: GameTitle = GameTitle.CFB_27,
        overtimePeriod: Int = 1,
        isPostseason: Boolean = false
    ): TwoPointDecision {
        // [W002.3] CFB 27 Overtime rules (2OT mandatory 2-Pt after TD; 3OT+ alternating 2-Pt shootout)
        if (quarter >= 5 && gameTitle == GameTitle.CFB_27) {
            val otNum = overtimePeriod.coerceAtLeast(1)
            if (otNum >= 3) {
                return TwoPointDecision(
                    shouldGoForTwo = true,
                    headline = "CFB ${otNum}OT ALTERNATING 2-PT SHOOTOUT",
                    rationale = "3OT+ Sudden-Death 2-Pt Duel from the 3-yd line (~48% base equity): call your #1 RPO/rub money play."
                )
            }
            if (otNum == 2) {
                return TwoPointDecision(
                    shouldGoForTwo = true,
                    headline = "CFB 2OT MANDATORY 2-PT TRY",
                    rationale = "CFB 27 rules mandate a 2-Point attempt after every 2OT touchdown before 3OT shootout begins."
                )
            }
        }

        // [W002.4] Madden 27 Overtime possession awareness
        if (quarter >= 5 && gameTitle == GameTitle.MADDEN_27 && scoreDiffAfterSix == -1) {
            return if (isPostseason) {
                TwoPointDecision(
                    shouldGoForTwo = false,
                    headline = "PLAYOFF OT: KICK PAT TO EXTEND (OR 2-PT WALK-OFF)",
                    rationale = "NFL Postseason OT guarantees both teams a possession; PAT ties safely unless defense is gassed."
                )
            } else {
                TwoPointDecision(
                    shouldGoForTwo = true,
                    headline = "REG-SEASON OT: WALK-OFF 2-PT EDGE",
                    rationale = "10-min Regular-Season OT risks sudden-death loss or tie—53%+ red-zone 2-Pt call steals the win now."
                )
            }
        }

        return when (scoreDiffAfterSix) {
            -2 -> TwoPointDecision(
                shouldGoForTwo = true,
                headline = "GO FOR 2 (Down 2 after TD)",
                rationale = "Mandatory 2-Pt attempt to tie the game (PAT leaves you trailing by 1)."
            )
            -8 -> TwoPointDecision(
                shouldGoForTwo = true,
                headline = "GO FOR 2 NOW (Down 14 -> -8 Analytic Edge)",
                rationale = "Converting (+2 -> -6) lets your next TD+PAT win in regulation; missing (-8) still lets a 2nd 2-Pt tie."
            )
            -5 -> TwoPointDecision(
                shouldGoForTwo = true,
                headline = "GO FOR 2 (Cut Deficit to 3)",
                rationale = "Reaching -3 lets a Field Goal tie on your next possession instead of needing another TD."
            )
            -1 -> {
                // [W002.4] Distinguish Madden 27 Postseason (guaranteed both-team OT possession) vs Reg-Season/CFB walk-off
                val walkOffThresholdSec = when {
                    gameTitle == GameTitle.MADDEN_27 && isPostseason -> 12
                    gameTitle == GameTitle.MADDEN_27 && !isPostseason -> 35
                    else -> 25
                }
                val goForWinWalkOff = quarter >= 4 && clockSecondsRemaining <= walkOffThresholdSec
                if (goForWinWalkOff) {
                    val ruleTag = if (gameTitle == GameTitle.MADDEN_27 && !isPostseason) {
                        "Avoids NFL Reg-Season 10-min sudden-death coin-toss variance."
                    } else {
                        "52%+ 2-Pt play in your red-zone bag beats 50/50 overtime variance."
                    }
                    TwoPointDecision(
                        shouldGoForTwo = true,
                        headline = "WALK-OFF 2-PT CALL (<= 0:${String.format(Locale.US, "%02d", walkOffThresholdSec)} Left)",
                        rationale = ruleTag
                    )
                } else {
                    val otContext = if (gameTitle == GameTitle.MADDEN_27 && isPostseason && quarter == 4 && clockSecondsRemaining <= 60) {
                        "NFL Postseason OT guarantees both teams a possession—take the PAT to force Playoff OT."
                    } else {
                        "Take the high-percentage PAT to level the score with time remaining."
                    }
                    TwoPointDecision(
                        shouldGoForTwo = false,
                        headline = "KICK 1-PT PAT (Tie Game)",
                        rationale = otContext
                    )
                }
            }
            1 -> TwoPointDecision(
                shouldGoForTwo = true,
                headline = "GO FOR 2 (Push +1 Lead to +3)",
                rationale = "+2 lead still loses to an opponent FG; +3 forces FG to only tie."
            )
            5 -> TwoPointDecision(
                shouldGoForTwo = true,
                headline = "GO FOR 2 (Push +5 Lead to +7)",
                rationale = "+6 lead loses to TD+PAT; +7 protects against a single touchdown."
            )
            4 -> TwoPointDecision(
                shouldGoForTwo = false,
                headline = "KICK 1-PT PAT (+5 Lead)",
                rationale = "Take the PAT to go up 5 (already immune to FG; 2-Pt fail risks staying at +4)."
            )
            else -> TwoPointDecision(
                shouldGoForTwo = false,
                headline = "KICK 1-PT PAT (Standard Equity)",
                rationale = "At ${if (scoreDiffAfterSix >= 0) "+$scoreDiffAfterSix" else "$scoreDiffAfterSix"} post-TD, 1-Pt PAT maximizes win probability."
            )
        }
    }

    /**
     * Wave 003 End-of-Half / End-of-Game Clock Burn, Timeout Timing, Intentional Safety, & Victory Formation Solver.
     */
    fun calculateClockBurn(
        gameTitle: GameTitle,
        leadPoints: Int,
        clockSecondsRemaining: Int,
        oppTimeouts: Int,
        currentDown: Int,
        playClockSeconds: Int = 40,
        quarter: Int = 4,
        myTimeouts: Int = 3,
        weHavePossession: Boolean = true,
        accelClockRunoff: AcceleratedClockRunoff = AcceleratedClockRunoff.OFF,
        yardLineFromOwnGoal: Int = 50
    ): ClockBurnPlan {
        val clampedOppTimeouts = oppTimeouts.coerceIn(0, 3)
        val clampedMyTimeouts = myTimeouts.coerceIn(0, 3)
        val clampedDown = currentDown.coerceIn(1, 4)
        val snapsAvailableToKneel = (4 - clampedDown).coerceAtLeast(0)
        val playDurationSec = 4

        val isEndHalfQuarter = quarter == 2 || quarter >= 4
        val crossesTwoMinuteStop = isEndHalfQuarter && clockSecondsRemaining > 120

        // [W003.1] Separate CFB 27 in-bounds 1st-down clock-stop inside final 2:00 of Q2/Q4 from Madden 27 continuous runoff
        val cfbFirstDownStopInside2Min = gameTitle == GameTitle.CFB_27 && isEndHalfQuarter && clockSecondsRemaining <= 120
        val clockRuleSummary = if (gameTitle == GameTitle.CFB_27) {
            if (isEndHalfQuarter && clockSecondsRemaining <= 120) {
                "CFB 27 <2:00 Rule: In-bounds 1st downs STOP clock briefly until chains set (~4s saved vs Madden continuous runoff)."
            } else {
                "CFB 27 >2:00 Rule: Running clock on 1st downs + Automatic 2:00 Timeout upcoming."
            }
        } else {
            if (isEndHalfQuarter && clockSecondsRemaining <= 120) {
                "Madden 27 <2:00 Rule: In-bounds 1st downs keep clock ROLLING continuously (no chain-set freeze)."
            } else {
                "Madden 27 >2:00 Rule: Continuous in-bounds runoff + Automatic 2:00 Warning upcoming."
            }
        }

        // [W003.2] Accelerated Clock runoff calculation per standard huddle snap vs full manual Chew Clock
        val accelAutomaticBurn = if (accelClockRunoff == AcceleratedClockRunoff.OFF || (isEndHalfQuarter && clockSecondsRemaining <= 120)) {
            0
        } else {
            (40 - accelClockRunoff.remainingPlayClockSec).coerceAtLeast(0)
        }
        val standardPaceSnapBurn = if (accelAutomaticBurn > 0) {
            accelAutomaticBurn + 8 // Huddle warp to 10s/15s/20s + ~8s pre-snap read & play
        } else {
            22 // Default unaccelerated huddle + snap rhythm
        }

        // Simulate Victory Formation kneels on current set of downs
        var simClock = clockSecondsRemaining
        var remOppTimeouts = clampedOppTimeouts
        for (snapIdx in 0 until snapsAvailableToKneel) {
            val preSnapClock = simClock
            val postSnapClock = max(0, preSnapClock - playDurationSec)
            val snapCrossedTwoMin = isEndHalfQuarter && preSnapClock > 120 && postSnapClock <= 120
            if (snapCrossedTwoMin) {
                // Play itself crossed 2:00 -> automatic Two-Minute Stop freezes clock
                simClock = postSnapClock
            } else if (remOppTimeouts > 0) {
                // Opponent immediately calls timeout after kneel to prevent 40s play-clock runoff
                remOppTimeouts -= 1
                simClock = postSnapClock
            } else {
                // No opponent timeouts left: bleed play clock unless running clock hits the 2:00 automatic stop
                val postRunoffClock = max(0, postSnapClock - playClockSeconds)
                simClock = if (isEndHalfQuarter && postSnapClock > 120 && postRunoffClock <= 120) {
                    120
                } else {
                    postRunoffClock
                }
            }
        }

        val canKneelNow = weHavePossession && leadPoints > 0 && simClock == 0 && snapsAvailableToKneel > 0

        // [W003.1] Account for CFB 27 brief chain-set clock pause (-4s effective burn on 1st-down converting play inside 2:00)
        val cfbChainPausePenalty = if (cfbFirstDownStopInside2Min) 4 else 0
        val effectiveRunoffPerDown = (playClockSeconds + playDurationSec - (cfbChainPausePenalty / 2)).coerceAtLeast(25)
        val freeStops = clampedOppTimeouts + (if (crossesTwoMinuteStop) 1 else 0)
        val unburnedPlaysNeeded = ((clockSecondsRemaining + effectiveRunoffPerDown - 1) / effectiveRunoffPerDown) + freeStops
        val firstDownsToIce = if (canKneelNow) {
            0
        } else {
            max(1, (unburnedPlaysNeeded - snapsAvailableToKneel + 2) / 3)
        }

        val kneelsAfterFreshSet = min(3, max(1, (clockSecondsRemaining + playClockSeconds - 1) / (playClockSeconds + 2)))
        val burnedThisSeries = clockSecondsRemaining - simClock

        // [W003.3] Defensive timeout call timing when opponent has possession around the 2:00 boundary
        val defTimeoutDirective = computeDefensiveTimeoutDirective(
            clockSecondsRemaining = clockSecondsRemaining,
            myTimeouts = clampedMyTimeouts,
            currentDown = clampedDown,
            isEndHalfQuarter = isEndHalfQuarter
        )

        // [W003.4] Intentional-safety / long-run-out clock drain calculator for 4th-down leads inside 0:12
        val safetyDirective = if (weHavePossession && clampedDown == 4 && clockSecondsRemaining in 1..12 && leadPoints > 0) {
            when {
                leadPoints >= 3 && clockSecondsRemaining <= 9 ->
                    "INTENTIONAL SAFETY DRAIN (<=0:09, Up +$leadPoints): Run QB/Punter deep in end zone to bleed all ${clockSecondsRemaining}s -> take -2 safety at 0:00 (wins by +${leadPoints - 2}, 0% punt-block risk!)."
                leadPoints >= 3 ->
                    "4TH-DOWN SCRAMBLE DRAIN (${clockSecondsRemaining}s, Up +$leadPoints): Max-protect deep scramble 8s + high end-zone throwaway (or intentional safety + squib free kick with ~3s left)."
                else ->
                    "UP +$leadPoints ON 4TH (${clockSecondsRemaining}s): DO NOT TAKE SAFETY BEFORE 0:00! Roll QB deep & loft max-hang throwaway OB so clock hits 0:00 in mid-air."
            }
        } else null

        // [W003.5] Spike-ball (-3s) vs Hurry-Up warp runoff (-8s..14s by field distance)
        val spikeCost = 3
        val hurryUpWarp = (8 + (yardLineFromOwnGoal.coerceIn(1, 99) / 16)).coerceIn(8, 14)
        val tempoGuide = when {
            clampedMyTimeouts > 0 && clockSecondsRemaining in 1..32 ->
                "USE TIMEOUT (0s warp, $clampedMyTimeouts left) to keep down & sideline/middle playbook open."
            clampedDown == 1 && clockSecondsRemaining in 4..20 ->
                "CLOCK SPIKE (-${spikeCost}s -> 2nd down): Saves ${hurryUpWarp - spikeCost}s vs Hurry-Up warp (-${hurryUpWarp}s)!"
            clampedDown >= 3 ->
                "NO SPIKE ON ${clampedDown}RD/4TH! Audible from Hurry-Up (-${hurryUpWarp}s warp${if (cfbFirstDownStopInside2Min) ", CFB 1st-down chain stop aids reset" else ""})."
            else ->
                "Hurry-Up No-Huddle (-${hurryUpWarp}s warp) preserves all 4 downs; Spike (-${spikeCost}s) only after in-bounds sack/chunk inside 0:22."
        }
        val twoMinTempo = TwoMinuteTempoComparison(
            spikeClockCostSeconds = spikeCost,
            hurryUpWarpCostSeconds = hurryUpWarp,
            cfbFirstDownChainFreezeActive = cfbFirstDownStopInside2Min,
            tempoDirective = tempoGuide
        )

        val directive = when {
            !weHavePossession ->
                "DEFENSE ON FIELD (${formatClock(clockSecondsRemaining)}): $defTimeoutDirective"
            safetyDirective != null ->
                safetyDirective
            leadPoints <= 0 ->
                "Trailing/Tied ($leadPoints pts): $tempoGuide"
            canKneelNow ->
                "VICTORY FORMATION: Kneel ${snapsAvailableToKneel}× right now (${gameTitle.shortLabel} clock hits 0:00). Do NOT risk a handoff fumble!"
            else ->
                "Need $firstDownsToIce First Down(s) to burn $clampedOppTimeouts opp TOs${if (crossesTwoMinuteStop) " + 2:00 Stop" else ""} (${accelClockRunoff.label}: ~${standardPaceSnapBurn}s normal / ${playClockSeconds + 4}s chew), then ${kneelsAfterFreshSet}× Kneel."
        }

        return ClockBurnPlan(
            canKneelOutImmediately = canKneelNow,
            kneelsRequiredIfFirstDownNow = kneelsAfterFreshSet,
            maxClockBurnSecondsCurrentSeries = burnedThisSeries,
            projectedClockRemainingAfterSeries = simClock,
            firstDownsNeededToIce = firstDownsToIce,
            standardPaceSnapBurnSeconds = standardPaceSnapBurn,
            clockRuleSummary = clockRuleSummary,
            defensiveTimeoutDirective = defTimeoutDirective,
            intentionalSafetyDirective = safetyDirective,
            twoMinuteTempo = twoMinTempo,
            directive = directive
        )
    }

    private fun computeDefensiveTimeoutDirective(
        clockSecondsRemaining: Int,
        myTimeouts: Int,
        currentDown: Int,
        isEndHalfQuarter: Boolean
    ): String {
        if (myTimeouts <= 0) {
            return "0 Timeouts Left: Sell out for tackle-for-loss / strip; force 4th down."
        }
        if (isEndHalfQuarter && clockSecondsRemaining in 121..133) {
            return "HOLD TIMEOUT BEFORE 2:00 (${formatClock(clockSecondsRemaining)}): Let clock hit the free 2:00 automatic stop—calling TO now wastes a double-stop!"
        }
        if (isEndHalfQuarter && clockSecondsRemaining in 134..168) {
            return "CALL TO IMMEDIATELY BEFORE 2:00 (${formatClock(clockSecondsRemaining)}): Forces next snap to hit the free 2:00 stop (2 stops for 1 TO)!"
        }
        return if (currentDown <= 2) {
            "CALL TO IMMEDIATELY ON TACKLE ($myTimeouts TOs left): Bank maximum comeback clock before 3rd down."
        } else {
            "HOLD UNTIL 3RD-DOWN RESULT: If stopped in-bounds, call TO immediately so opponent cannot bleed 40s before punting."
        }
    }

    private fun formatClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        return String.format(Locale.US, "%d:%02d", safe / 60, safe % 60)
    }

    /**
     * Analyzes logged play calls to detect opponent defensive shell tendencies and select the highest-EV playbook counter.
     */
    fun analyzeTendenciesAndMatchCounter(
        activeShellSelection: CoverageShell,
        currentYardLine: Int,
        logs: List<PlayCallLogEntity>,
        counters: List<PlaybookCounterNoteEntity>
    ): TendencySnapshot {
        val dominantEntry = logs
            .groupingBy { it.opponentShell }
            .eachCount()
            .maxByOrNull { it.value }

        val dominantShell = dominantEntry?.key ?: activeShellSelection
        val dominantPct = if (logs.isEmpty() || dominantEntry == null) {
            100
        } else {
            ((dominantEntry.value * 100.0) / logs.size).roundToInt()
        }

        val workedCount = logs.count { it.outcomeTag.isPositive }
        val workedPct = if (logs.isEmpty()) 0 else ((workedCount * 100.0) / logs.size).roundToInt()
        val pressureBurns = logs.count { it.outcomeTag.name == "BURNED_PRESSURE" }

        val currentZone = FieldZone.fromYardLine(currentYardLine)
        val matchedCounter = counters
            .filter { it.targetShell == activeShellSelection }
            .sortedByDescending {
                (if (it.preferredFieldZone == currentZone) 20 else 0) + it.historicalWinRatePct
            }
            .firstOrNull()

        val conceptTitle = matchedCounter?.let { "${it.formationName} — ${it.playName} (${it.historicalWinRatePct}%)" }
            ?: defaultShellCounterConcept(activeShellSelection)

        val readNote = matchedCounter?.primaryReadAndHotRoute
            ?: defaultShellReadNote(activeShellSelection)

        return TendencySnapshot(
            dominantShell = dominantShell,
            dominantShellRatePct = dominantPct,
            successRateWorkedPct = workedPct,
            pressureBurnCount = pressureBurns,
            topCounterConcept = conceptTitle,
            topCounterRead = readNote
        )
    }

    private fun defaultShellCounterConcept(shell: CoverageShell): String = when (shell) {
        CoverageShell.COVER_2 -> "Gun Bunch • Smash Corner / Post Turkey-Hole"
        CoverageShell.COVER_3_SKY -> "Gun Trips TE • 3-Level Flood / Seam Divide"
        CoverageShell.COVER_4_QUARTERS -> "Gun Treg • Mills Post-Dig / Inside Zone"
        CoverageShell.MATCH_PALMS -> "Singleback Wing • Dagger Wheel Clear-Out"
        CoverageShell.MAN_COVER_1 -> "Gun Stack • Rub Mesh / Texas Angle"
        CoverageShell.COVER_0_BLITZ -> "Empty Quads • Hot Slant-Flat / RB Screen"
        CoverageShell.ZONE_FIRE_BLITZ -> "Gun Doubles • Replace Hot Seam / Bubble RPO"
        CoverageShell.RED_ZONE_BRACKET -> "Goal Line Heavy • Sprint Out Corner-Whip"
    }

    private fun defaultShellReadNote(shell: CoverageShell): String = when (shell) {
        CoverageShell.COVER_2 -> "High-low cloud CB on boundary; split safeties with deep middle post."
        CoverageShell.COVER_3_SKY -> "Pin flat defender with curl/out; layer 18-yd corner behind hook."
        CoverageShell.COVER_4_QUARTERS -> "Attack weak box with run or bind quarter-safety with dig+post."
        CoverageShell.MATCH_PALMS -> "Force #2 apex carry on vertical wheel, throw crosser underneath."
        CoverageShell.MAN_COVER_1 -> "Use motion to confirm man; attack LB leverage with whip/angle."
        CoverageShell.COVER_0_BLITZ -> "Max protect or throw hot inside 1.8s into vacated blitz lane."
        CoverageShell.ZONE_FIRE_BLITZ -> "Throw directly behind dropping DL / blitzing Nickel void."
        CoverageShell.RED_ZONE_BRACKET -> "Use bunch stack releases to create natural rub at pylon."
    }
}
