package com.sidelineiq.app.domain.gameday

import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class FourthDownCall(val label: String) {
    GO_FOR_IT("GO FOR IT"),
    FIELD_GOAL("KICK FIELD GOAL"),
    PUNT("PUNT & PIN")
}

data class FourthDownRecommendation(
    val recommendedCall: FourthDownCall,
    val winProbDeltaPct: Double, // e.g., +6.4 means +6.4% WP over next-best choice
    val conversionProbPct: Int,
    val fieldGoalDistanceYards: Int,
    val fieldGoalMakeProbPct: Int,
    val tacticalRationale: String
)

data class TwoPointDecision(
    val shouldGoForTwo: Boolean,
    val headline: String,
    val rationale: String
)

data class ClockBurnPlan(
    val canKneelOutImmediately: Boolean,
    val kneelsRequiredIfFirstDownNow: Int,
    val maxClockBurnSecondsCurrentSeries: Int,
    val projectedClockRemainingAfterSeries: Int,
    val firstDownsNeededToIce: Int,
    val directive: String
)

data class TendencySnapshot(
    val dominantShell: CoverageShell,
    val dominantShellRatePct: Int,
    val successRateWorkedPct: Int,
    val pressureBurnCount: Int,
    val topCounterConcept: String,
    val topCounterRead: String
)

/**
 * Pure Kotlin tactical decision engine shared across EA Sports College Football 27 and Madden NFL 27.
 * Zero Android dependencies so every formula runs in sub-millisecond time and is 100% unit-testable.
 */
object GameDayCoachingEngines {

    fun evaluateFourthDown(
        gameTitle: GameTitle,
        yardsToGain: Int,
        yardLineFromOwnGoal: Int, // 1..99 (62 = Opp 38)
        hashMark: HashMark,
        scoreDiff: Int, // myScore - oppScore
        quarter: Int,
        clockSecondsRemaining: Int
    ): FourthDownRecommendation {
        val clampedYtg = yardsToGain.coerceIn(1, 30)
        val clampedYardLine = yardLineFromOwnGoal.coerceIn(1, 99)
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

        // Field Goal make probability: CFB 27 wide college hashes penalize sharp-angle kicks inside 35 & max range ~54 yds
        val hashPenalty = if (gameTitle == GameTitle.CFB_27 && hashMark != HashMark.MIDDLE && yardsToEndZone <= 22) 8 else 2
        val maxRealisticRange = if (gameTitle == GameTitle.CFB_27) 55 else 62
        val fgMakeProb = when {
            fgDistance > maxRealisticRange + 4 -> 5
            fgDistance > maxRealisticRange -> 28 - hashPenalty
            fgDistance >= 50 -> (if (gameTitle == GameTitle.CFB_27) 54 else 68) - hashPenalty
            fgDistance >= 42 -> (if (gameTitle == GameTitle.CFB_27) 72 else 84) - hashPenalty
            fgDistance >= 33 -> (if (gameTitle == GameTitle.CFB_27) 85 else 93) - hashPenalty
            else -> (if (gameTitle == GameTitle.CFB_27) 94 else 98) - hashPenalty
        }.coerceIn(0, 99)

        // Expected Win Probability Index (0..100 scale) for each option
        val lateTrailingUrgency = if (quarter >= 4 && clockSecondsRemaining <= 240 && scoreDiff < 0) {
            if (scoreDiff <= -4) 14.0 else 6.0
        } else 0.0

        val goValue = (baseConv * 0.145) + (clampedYardLine * 0.055) + lateTrailingUrgency -
            (if (clampedYardLine < 35) 4.8 else 0.0)

        val fgValue = if (fgDistance <= maxRealisticRange + 2) {
            val fgScoreBoost = if (quarter >= 4 && scoreDiff in -3..-1) 5.5 else if (quarter >= 4 && scoreDiff in 0..3) 3.2 else 0.0
            (fgMakeProb * 0.095) + (clampedYardLine * 0.03) + fgScoreBoost
        } else {
            -10.0
        }

        val puntValue = if (clampedYardLine <= 57) {
            8.4 - (clampedYardLine * 0.06) + (if (scoreDiff > 0 && quarter >= 4) 1.5 else 0.0)
        } else {
            2.2 // Punting inside Opp 42 sacrifices massive field equity
        }

        val options = listOf(
            FourthDownCall.GO_FOR_IT to goValue,
            FourthDownCall.FIELD_GOAL to fgValue,
            FourthDownCall.PUNT to puntValue
        ).sortedByDescending { it.second }

        val best = options[0]
        val runnerUp = options[1]
        val wpDelta = ((best.second - runnerUp.second) * 10.0).roundToInt() / 10.0

        val spotLabel = if (clampedYardLine > 50) "OPP ${100 - clampedYardLine}" else "OWN $clampedYardLine"
        val rationale = when (best.first) {
            FourthDownCall.GO_FOR_IT ->
                "4th & $clampedYtg at $spotLabel ($baseConv% conv) beats ${runnerUp.first.label} ($fgDistance-yd FG = $fgMakeProb%)."
            FourthDownCall.FIELD_GOAL ->
                "$fgDistance-yd FG ($fgMakeProb% make on ${hashMark.label}) locks critical points vs $baseConv% 4th-down risk."
            FourthDownCall.PUNT ->
                "Backed up at $spotLabel with $clampedYtg to go; pin opponent deep rather than risking short-field turnover."
        }

        return FourthDownRecommendation(
            recommendedCall = best.first,
            winProbDeltaPct = max(0.3, wpDelta),
            conversionProbPct = baseConv,
            fieldGoalDistanceYards = fgDistance,
            fieldGoalMakeProbPct = fgMakeProb,
            tacticalRationale = rationale
        )
    }

    /**
     * Evaluates 2-Point Conversion vs 1-Point PAT using modern analytics (including Down-8 -> Go for 2 on first TD!).
     * [scoreDiffAfterSix] = (myScore - oppScore) immediately AFTER scoring the 6-point touchdown, BEFORE PAT/2-Pt.
     */
    fun evaluateTwoPointChart(
        scoreDiffAfterSix: Int,
        quarter: Int,
        clockSecondsRemaining: Int
    ): TwoPointDecision = when (scoreDiffAfterSix) {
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
            val goForWinWalkOff = quarter >= 4 && clockSecondsRemaining <= 25
            if (goForWinWalkOff) {
                TwoPointDecision(
                    shouldGoForTwo = true,
                    headline = "WALK-OFF 2-PT CALL (<= 0:25 Left)",
                    rationale = "52%+ 2-Pt play in your red-zone bag beats 50/50 overtime coin-toss variance."
                )
            } else {
                TwoPointDecision(
                    shouldGoForTwo = false,
                    headline = "KICK 1-PT PAT (Tie Game)",
                    rationale = "Take the high-percentage PAT to level the score with time remaining."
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

    /**
     * End-of-half / End-of-game clock burn & Victory Formation kneel-down solver.
     */
    fun calculateClockBurn(
        gameTitle: GameTitle,
        leadPoints: Int,
        clockSecondsRemaining: Int,
        oppTimeouts: Int,
        currentDown: Int,
        playClockSeconds: Int = 40
    ): ClockBurnPlan {
        val clampedTimeouts = oppTimeouts.coerceIn(0, 3)
        val clampedDown = currentDown.coerceIn(1, 4)
        val snapsAvailableToKneel = (4 - clampedDown).coerceAtLeast(0) // Kneel on 1st, 2nd, 3rd (punt/FG on 4th)
        val playDurationSec = 4

        // Two-Minute Automatic Stoppage check (CFB 27 Two-Minute Timeout & Madden 27 Two-Minute Warning at 120s)
        val crossesTwoMinuteStop = clockSecondsRemaining > 120

        // Calculate seconds burned if we kneel remaining downs right now without getting another first down
        var simClock = clockSecondsRemaining
        var remTimeouts = clampedTimeouts
        for (snapIdx in 0 until snapsAvailableToKneel) {
            val preSnapClock = simClock
            simClock = max(0, simClock - playDurationSec)
            val hitTwoMin = preSnapClock > 120 && simClock <= 120
            val isLastAvailableKneel = snapIdx == snapsAvailableToKneel - 1
            if (hitTwoMin) {
                simClock = 120
            } else if (remTimeouts > 0 && !isLastAvailableKneel) {
                remTimeouts -= 1
            } else {
                // Full play-clock runoff after kneel
                simClock = max(0, simClock - playClockSeconds)
            }
        }

        val canKneelNow = leadPoints > 0 && simClock == 0 && snapsAvailableToKneel > 0

        // Estimate how many first downs are needed to exhaust opponent timeouts + remaining clock
        val effectiveRunoffPerDown = playClockSeconds + playDurationSec
        val freeStops = clampedTimeouts + (if (crossesTwoMinuteStop) 1 else 0)
        val unburnedPlaysNeeded = ((clockSecondsRemaining + effectiveRunoffPerDown - 1) / effectiveRunoffPerDown) + freeStops
        val firstDownsToIce = if (canKneelNow) {
            0
        } else {
            max(1, (unburnedPlaysNeeded - snapsAvailableToKneel + 2) / 3)
        }

        val kneelsAfterFreshSet = min(3, max(1, (clockSecondsRemaining + playClockSeconds - 1) / (playClockSeconds + 2)))
        val burnedThisSeries = clockSecondsRemaining - simClock

        val directive = when {
            leadPoints <= 0 ->
                "Trailing/Tied (${leadPoints} pts): Preserve YOUR timeouts & attack boundary/2-minute Tempo."
            canKneelNow ->
                "VICTORY FORMATION: Kneel $snapsAvailableToKneel× right now (${gameTitle.shortLabel} clock hits 0:00). Do NOT risk a handoff fumble!"
            else ->
                "Need $firstDownsToIce First Down(s) to force all $clampedTimeouts opp TOs${if (crossesTwoMinuteStop) " + 2:00 Stop" else ""}, then $kneelsAfterFreshSet× Kneel."
        }

        return ClockBurnPlan(
            canKneelOutImmediately = canKneelNow,
            kneelsRequiredIfFirstDownNow = kneelsAfterFreshSet,
            maxClockBurnSecondsCurrentSeries = burnedThisSeries,
            projectedClockRemainingAfterSeries = simClock,
            firstDownsNeededToIce = firstDownsNeededToIce,
            directive = directive
        )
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
