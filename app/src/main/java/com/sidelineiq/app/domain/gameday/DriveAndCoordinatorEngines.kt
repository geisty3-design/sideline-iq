package com.sidelineiq.app.domain.gameday

import androidx.compose.runtime.Immutable
import com.sidelineiq.app.core.model.AudibleSlot
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.DefensivePressurePackage
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.OpponentPersonnelGroup
import com.sidelineiq.app.core.model.OpponentThreatTell
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ==================== WAVE 011: DRIVE TRACKER & MOMENTUM ANALYTICS ====================

@Immutable
data class DriveSummaryItem(
    val driveNumber: Int,
    val startYardLine: Int,
    val endYardLine: Int,
    val playCount: Int,
    val totalYards: Int,
    val explosiveCount: Int,
    val enteredHighRedZone: Boolean,
    val enteredLowRedZone: Boolean,
    val endedInTouchdownEstimate: Boolean
)

@Immutable
data class DriveMomentumDashboard(
    val drives: List<DriveSummaryItem> = emptyList(),
    val pointsPerDrive: Double = 0.0,
    val explosivePlayCount: Int = 0,
    val explosivePlayRatePct: Int = 0,
    val stuffCount: Int = 0,
    val stuffRatePct: Int = 0,
    val firstDownOnScheduleRatePct: Int = 0,
    val firstDownRunPredictabilityAlert: String? = null,
    val highRedZoneTdPct: Int = 0,
    val lowRedZoneTdPct: Int = 0,
    val redZoneFgSettlePct: Int = 0,
    val activeDriveStartYardLine: Int = 25,
    val activeDriveCurrentYardLine: Int = 25,
    val postGameThreeBullets: List<String> = emptyList()
)

@Immutable
data class BallAdvanceOutcome(
    val updatedSession: GameSessionEntity,
    val resultedInTouchdown: Boolean,
    val resultedInFirstDown: Boolean,
    val resultedInTurnoverOnDowns: Boolean
)

// ==================== WAVE 012: DEFENSIVE CALL-SHEET & OPPONENT OFFENSE TRACKER ====================

@Immutable
data class DefensiveCallSheetSummary(
    val totalDefensiveSnaps: Int = 0,
    val dominantPersonnelLabel: String = "11 Pers",
    val personnelByDownNote: String = "Log defensive snaps to track opponent personnel by down & hash.",
    val flaggedThreatTell: OpponentThreatTell = OpponentThreatTell.NONE,
    val recommendedShellAndContain: String = "Cover 3 Sky / Base 4-Man Rush",
    val pressureWinRatesByPackage: Map<DefensivePressurePackage, Int> = emptyMap(),
    val bestPressurePackageLabel: String = "4-Man Rush",
    val cfbShellDisguiseCue: String = "Show Cover 2 -> Rotate Cover 3 Buzz at 0:06 play clock to bait RPO reads.",
    val maddenCoachingAdjustments: String = "Zone Drops: Flats 5 / Curl-Flats 20 / Hooks 10 • Ball-in-Air: Play Ball • Option: Conservative"
)

// ==================== WAVE 013: SPECIAL TEAMS, FIELD POSITION & HIDDEN-YARDS ENGINE ====================

@Immutable
data class SpecialTeamsAdvisorSnapshot(
    val kickoffDirective: String,
    val onsideVsDeep3ToComparison: String,
    val puntReturnSafeManAlert: String?,
    val wideHashCenteringRunCue: String?,
    val iceKickerDecisionPrompt: String,
    val avgMyStartYardLine: Int,
    val avgOppStartYardLine: Int,
    val hiddenYardageNetDiff: Int,
    val hiddenYardageHeadline: String,
    val hailMaryPreventAlert: String?
)

// ==================== WAVE 014: CUSTOM PLAYBOOK FORMATION & AUDIBLE BAG MANAGER ====================

@Immutable
data class FormationAudibleBag(
    val formationName: String,
    val slotAssignments: Map<AudibleSlot, BayesianRankedPlay>,
    val coversManBlitz: Boolean,
    val coversOneHighZone: Boolean,
    val coversTwoHighZone: Boolean,
    val coversMatch: Boolean,
    val blindspotWarnings: List<String>
) {
    val allFourFamiliesGreen: Boolean
        get() = coversManBlitz && coversOneHighZone && coversTwoHighZone && coversMatch
}

@Immutable
data class BayesianRankedPlay(
    val note: PlaybookCounterNoteEntity,
    val posteriorWinRatePct: Int,
    val inGameSampleCount: Int,
    val parsedHotRoutes: List<String>
)

@Serializable
data class PortablePlaybookCounterPack(
    val packVersion: Int = 1,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val entries: List<PortablePlaybookCounterEntry>
)

@Serializable
data class PortablePlaybookCounterEntry(
    val targetShell: CoverageShell,
    val preferredFieldZone: FieldZone,
    val formationName: String,
    val playName: String,
    val primaryReadAndHotRoute: String,
    val historicalWinRatePct: Int,
    val audibleSlotTag: String = "SQUARE_X",
    val hotRouteShorthand: String = "",
    val isStarredBreadAndButter: Boolean = false
)

/**
 * Pure tactical domain engine implementing Waves 011, 012, 013, and 014 (`[W011.1]..[W014.7]`):
 * - Wave 011: Drive Tracker (`Drive #1..#12`), Explosive/Stuff Rates, 1st-Down On-Schedule & Predictability Alert,
 *   High/Low Red-Zone TD vs FG Settle, Auto-Advance Ball Spot & Down/Distance, and Post-Game 3-Bullet Recap.
 * - Wave 012: Defensive Call-Sheet, Opponent Personnel (`11/12/21/Empty/5-Wide`) by Down & Hash, RPO/Scramble/Corner
 *   Contain Counter, Pressure Win Rate (`4-Man / Sim Creeper / Nickel Blitz / Cover 0 Fire`), CFB Shell Disguise,
 *   and Madden Coaching Adjustments.
 * - Wave 013: Kickoff Strategy, Onside vs Deep Kick + 3-TO inside `2:30` Q4, Punt Return Safe Man Fake-Punt Alert,
 *   College Wide-Hash FG Centering Runs, Ice-the-Kicker vs Save-TO Prompt, Hidden-Yardage Net Field Position,
 *   and `< 0:08` Hail-Mary / Lateral Prevent Reminder.
 * - Wave 014: 4-Play Formation Audible Bag (`Square/X, Triangle/Y, L1/LB, R1/RB`), 4-Family Coverage Check,
 *   Audible Blindspot Detector, Monospace Hot-Route Shorthand Parser, Portable JSON Pack Import/Export,
 *   Bayesian Live Play Ranking, and Top-6 Starred Bread-and-Butter Money Play Filter.
 */
object DriveAndCoordinatorEngines {

    private val packJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun normalizeOpponentKey(rawOpponent: String): String =
        rawOpponent.trim().uppercase(Locale.US).replace(Regex("[^A-Z0-9]"), "")

    // ==================== WAVE 011 IMPLEMENTATIONS ====================

    /**
     * [W011.2] Explosive play definition: Runs >= 12 yds; Passes / RPO / PA / Quick / Screen >= 18 yds.
     */
    fun isExplosivePlay(category: PlayCategory, yardsGained: Int): Boolean =
        when (category) {
            PlayCategory.RUN -> yardsGained >= 12
            PlayCategory.SPECIAL_TEAMS -> yardsGained >= 25
            else -> yardsGained >= 18
        }

    /**
     * [W011.1]–[W011.4] & [W011.7] Aggregates offensive `PlayCallLogEntity` rows into numbered Drives,
     * PPD, Explosive/Stuff rates, 1st-Down On-Schedule efficiency, High/Low Red-Zone splits, and 3-Bullet Recap.
     */
    fun analyzeDrivesAndMomentum(
        session: GameSessionEntity,
        allLogs: List<PlayCallLogEntity>
    ): DriveMomentumDashboard {
        val offLogs = allLogs
            .filter { !it.isDefensiveCallLog }
            .sortedBy { it.timestampEpochMs }

        if (offLogs.isEmpty()) {
            val emptyRecap = if (session.quarter >= 4 && session.clockSecondsRemaining == 0) {
                listOf(
                    "Final Score: ${session.myScore}-${session.oppScore} vs ${session.opponentName}",
                    "No individual play snaps logged during this matchup.",
                    "Archive game below to record result into your Dynasty Dashboard Schedule & Spreadsheets."
                )
            } else emptyList()
            return DriveMomentumDashboard(
                activeDriveStartYardLine = session.yardLineFromOwnGoal,
                activeDriveCurrentYardLine = session.yardLineFromOwnGoal,
                postGameThreeBullets = emptyRecap
            )
        }

        val grouped = offLogs.groupBy { it.driveNumber.coerceAtLeast(1) }.toSortedMap()
        val drives = grouped.map { (driveNum, plays) ->
            val firstSnap = plays.first()
            val lastSnap = plays.last()
            val sumYds = plays.sumOf { it.yardsGained }
            val endSpot = (lastSnap.yardLineFromOwnGoal + lastSnap.yardsGained).coerceIn(1, 100)
            val explosives = plays.count { isExplosivePlay(it.playCategory, it.yardsGained) }
            val hitHighRz = plays.any { it.yardLineFromOwnGoal in 80..89 } || endSpot in 80..89
            val hitLowRz = plays.any { it.yardLineFromOwnGoal >= 90 } || endSpot >= 90
            val tdEst = endSpot >= 100 || (hitLowRz && lastSnap.outcomeTag.isPositive && lastSnap.yardsGained >= lastSnap.distance)
            DriveSummaryItem(
                driveNumber = driveNum,
                startYardLine = firstSnap.yardLineFromOwnGoal.coerceIn(1, 99),
                endYardLine = endSpot.coerceIn(1, 100),
                playCount = plays.size,
                totalYards = sumYds,
                explosiveCount = explosives,
                enteredHighRedZone = hitHighRz,
                enteredLowRedZone = hitLowRz,
                endedInTouchdownEstimate = tdEst
            )
        }

        val driveCount = drives.size.coerceAtLeast(1)
        val ppd = ((session.myScore.toDouble() / driveCount.toDouble()) * 100.0).roundToInt() / 100.0

        val explosivePlays = offLogs.count { isExplosivePlay(it.playCategory, it.yardsGained) }
        val explosivePct = ((explosivePlays * 100.0) / offLogs.size).roundToInt()
        val stuffs = offLogs.count { it.yardsGained <= 0 }
        val stuffPct = ((stuffs * 100.0) / offLogs.size).roundToInt()

        // [W011.3] 1st-Down On-Schedule (>= 4 yds) & Predictable 1st-Down Run Alert
        val firstDownSnaps = offLogs.filter { it.down == 1 }
        val onSchedulePct = if (firstDownSnaps.isNotEmpty()) {
            ((firstDownSnaps.count { it.yardsGained >= 4 } * 100.0) / firstDownSnaps.size).roundToInt()
        } else 0
        val firstDownRuns = firstDownSnaps.count { it.playCategory == PlayCategory.RUN }
        val firstDownRunShare = if (firstDownSnaps.isNotEmpty()) (firstDownRuns * 100) / firstDownSnaps.size else 0
        val predictabilityWarning = if (firstDownSnaps.size >= 3 && firstDownRunShare >= 70 && onSchedulePct < 55) {
            "1st-Down Run Tell ($firstDownRunShare% Run, only $onSchedulePct% >=4y): Mix RPO / Play-Action before 3rd & Long blitzes!"
        } else null

        // [W011.4] High Red Zone (20–11) vs Low Red Zone (10–4 / Goal) TD % vs FG Settle %
        val rzDrives = drives.filter { it.enteredHighRedZone || it.enteredLowRedZone }
        val highRzDrives = drives.filter { it.enteredHighRedZone }
        val lowRzDrives = drives.filter { it.enteredLowRedZone }
        val highRzTdPct = if (highRzDrives.isNotEmpty()) {
            ((highRzDrives.count { it.endedInTouchdownEstimate } * 100.0) / highRzDrives.size).roundToInt()
        } else 0
        val lowRzTdPct = if (lowRzDrives.isNotEmpty()) {
            ((lowRzDrives.count { it.endedInTouchdownEstimate } * 100.0) / lowRzDrives.size).roundToInt()
        } else 0
        val rzTdTotal = rzDrives.count { it.endedInTouchdownEstimate }
        val rzFgSettlePct = if (rzDrives.isNotEmpty()) {
            (((rzDrives.size - rzTdTotal).coerceAtLeast(0) * 100.0) / rzDrives.size).roundToInt()
        } else 0

        val currentDrive = drives.lastOrNull()
        val bullets = if ((session.quarter == 4 && session.clockSecondsRemaining == 0) || session.isArchivedCompletedGame) {
            buildPostGameThreeBullets(session, ppd, explosivePct, stuffPct, offLogs)
        } else emptyList()

        return DriveMomentumDashboard(
            drives = drives,
            pointsPerDrive = ppd,
            explosivePlayCount = explosivePlays,
            explosivePlayRatePct = explosivePct,
            stuffCount = stuffs,
            stuffRatePct = stuffPct,
            firstDownOnScheduleRatePct = onSchedulePct,
            firstDownRunPredictabilityAlert = predictabilityWarning,
            highRedZoneTdPct = highRzTdPct,
            lowRedZoneTdPct = lowRzTdPct,
            redZoneFgSettlePct = rzFgSettlePct,
            activeDriveStartYardLine = currentDrive?.startYardLine ?: session.yardLineFromOwnGoal,
            activeDriveCurrentYardLine = session.yardLineFromOwnGoal,
            postGameThreeBullets = bullets
        )
    }

    /**
     * [W011.7] Generates the 3-bullet "Keys to Victory / What Burned Us" post-game recap card upon Q4 0:00.
     */
    fun buildPostGameThreeBullets(
        session: GameSessionEntity,
        pointsPerDrive: Double,
        explosivePct: Int,
        stuffPct: Int,
        offLogs: List<PlayCallLogEntity>
    ): List<String> {
        val resultWord = when {
            session.myScore > session.oppScore -> "VICTORY (${session.myScore}-${session.oppScore})"
            session.myScore < session.oppScore -> "TOUGH LOSS (${session.myScore}-${session.oppScore})"
            else -> "TIE (${session.myScore}-${session.oppScore})"
        }
        val bestPlay = offLogs.maxByOrNull { it.yardsGained }
        val worstBurn = offLogs.filter { !it.outcomeTag.isPositive }
            .groupingBy { it.opponentShell }
            .eachCount()
            .maxByOrNull { it.value }

        val bullet1 = "$resultWord vs ${session.opponentName}: $pointsPerDrive PPD • $explosivePct% Explosive Rate • $stuffPct% Stuff Rate."
        val bullet2 = bestPlay?.let {
            "Key Money Call: '${it.playConcept}' ripped +${it.yardsGained} yds vs ${it.opponentShell.shortLabel}."
        } ?: "Key Money Call: Clean ball-control execution across ${offLogs.size} snaps."
        val bullet3 = worstBurn?.let {
            "What Burned Us: ${it.key.shortLabel} caused ${it.value} negative/clamped snap(s) — add an Audible Bag hot counter!"
        } ?: "Zero major coverage/blitz breakdowns logged — offensive protection held firm!"

        return listOf(bullet1, bullet2, bullet3)
    }

    /**
     * [W011.5] Auto-advances ball spot and down/distance when logging a play with explicit yardage gain (`-5..+25+`).
     */
    fun advanceBallSpotAndDownDistance(
        session: GameSessionEntity,
        yardsGained: Int
    ): BallAdvanceOutcome {
        val rawNewSpot = session.yardLineFromOwnGoal + yardsGained
        if (rawNewSpot >= 100) {
            // Touchdown! Reset ball to 25 for next drive and increment drive number
            return BallAdvanceOutcome(
                updatedSession = session.copy(
                    myScore = session.myScore + 6,
                    currentDown = 1,
                    yardsToGain = 10,
                    yardLineFromOwnGoal = 25,
                    activeDriveNumber = session.activeDriveNumber + 1
                ),
                resultedInTouchdown = true,
                resultedInFirstDown = true,
                resultedInTurnoverOnDowns = false
            )
        }

        val clampedSpot = rawNewSpot.coerceIn(1, 99)
        val remainingToLineToGain = session.yardsToGain - yardsGained
        return if (remainingToLineToGain <= 0) {
            // Converted 1st down! Goal-to-go if inside Opp 10 (yardLine >= 90)
            val nextYtg = (100 - clampedSpot).coerceAtMost(10).coerceAtLeast(1)
            BallAdvanceOutcome(
                updatedSession = session.copy(
                    currentDown = 1,
                    yardsToGain = nextYtg,
                    yardLineFromOwnGoal = clampedSpot
                ),
                resultedInTouchdown = false,
                resultedInFirstDown = true,
                resultedInTurnoverOnDowns = false
            )
        } else if (session.currentDown >= 4) {
            // Turnover on downs -> increment drive number for next offensive series
            BallAdvanceOutcome(
                updatedSession = session.copy(
                    currentDown = 1,
                    yardsToGain = 10,
                    yardLineFromOwnGoal = 25,
                    activeDriveNumber = session.activeDriveNumber + 1
                ),
                resultedInTouchdown = false,
                resultedInFirstDown = false,
                resultedInTurnoverOnDowns = true
            )
        } else {
            BallAdvanceOutcome(
                updatedSession = session.copy(
                    currentDown = (session.currentDown + 1).coerceIn(1, 4),
                    yardsToGain = remainingToLineToGain.coerceIn(1, 45),
                    yardLineFromOwnGoal = clampedSpot
                ),
                resultedInTouchdown = false,
                resultedInFirstDown = false,
                resultedInTurnoverOnDowns = false
            )
        }
    }

    // ==================== WAVE 012 IMPLEMENTATIONS ====================

    /**
     * [W012.2]–[W012.6] Evaluates logged defensive snaps to detect opponent offensive personnel tendencies,
     * RPO / QB Scramble / Corner-Route threats, defensive pressure win rates, CFB shell disguises, and Madden adjustments.
     */
    fun analyzeDefensiveCallSheet(
        gameTitle: GameTitle,
        allLogs: List<PlayCallLogEntity>,
        selectedShell: CoverageShell,
        scoreDiff: Int,
        quarter: Int
    ): DefensiveCallSheetSummary {
        val defLogs = allLogs.filter { it.isDefensiveCallLog }

        val dominantPers = defLogs
            .groupingBy { it.oppPersonnelTag }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
            ?.let { key -> OpponentPersonnelGroup.entries.firstOrNull { it.name == key }?.label ?: key }
            ?: OpponentPersonnelGroup.PERS_11.label

        val downHashBreakdown = if (defLogs.isNotEmpty()) {
            val thirdDownPers = defLogs.filter { it.down >= 3 }
                .groupingBy { it.oppPersonnelTag }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key
                ?.let { k -> OpponentPersonnelGroup.entries.firstOrNull { it.name == k }?.label?.substringBefore(" (") ?: k }
                ?: "11 Pers"
            val hashLeader = defLogs.groupingBy { it.hashMark }.eachCount().maxByOrNull { it.value }?.key?.label ?: "Mid"
            "3rd-Dn Favorite: $thirdDownPers • Primary Hash: $hashLeader (${defLogs.size} def snaps)"
        } else {
            "Flip to DEFENSE & tap Worked/Burned to track 11/12/21/Empty/5-Wide tendencies."
        }

        // [W012.3] Flag opponent RPO / QB Scramble / Corner-Route tendencies
        val threatCounts = defLogs
            .mapNotNull { log -> OpponentThreatTell.entries.firstOrNull { it.name == log.oppThreatTag } }
            .filter { it != OpponentThreatTell.NONE }
            .groupingBy { it }
            .eachCount()
        val topThreat = threatCounts.maxByOrNull { it.value }?.key ?: OpponentThreatTell.NONE

        val counterCall = when (topThreat) {
            OpponentThreatTell.RPO_READ -> "Cover 4 Palms + Hard Flats + Pass-Commit RPO Conflict Key"
            OpponentThreatTell.QB_SCRAMBLE -> "Cover 4 Palms + QB Spy (DE Contain L1/RB -> R1/RB)"
            OpponentThreatTell.CORNER_FLOOD -> "Cover 3 Sky Mable (Curl-Flat 20y + Flat 5y Double Sideline)"
            OpponentThreatTell.NONE -> "Mix ${selectedShell.shortLabel} with timely 3rd-down Sim Creeper"
        }

        // [W012.4] Defensive pressure win rate across 4-Man Rush, Sim Creeper, Nickel Blitz, Cover 0 Fire
        val pressureWinMap = DefensivePressurePackage.entries.associateWith { pkg ->
            val snaps = defLogs.filter { it.defPressureTypeTag == pkg.name }
            if (snaps.isEmpty()) 0 else ((snaps.count { it.outcomeTag.isPositive } * 100.0) / snaps.size).roundToInt()
        }
        val bestPkg = pressureWinMap.entries
            .filter { (pkg, _) -> defLogs.any { it.defPressureTypeTag == pkg.name } }
            .maxByOrNull { it.value }
            ?.let { "${it.key.label} (${it.value}% Stop)" }
            ?: "4-Man Rush"

        // [W012.5] CFB 27 Pre-Snap Shell Disguise reminder
        val cfbDisguise = when (selectedShell) {
            CoverageShell.COVER_3_SKY, CoverageShell.MAN_COVER_1 ->
                "CFB 27 Shell Disguise: Show Cover 2 Pre-Snap -> Rotate ${selectedShell.shortLabel} Buzz to bait RPO Glance/Seam!"
            CoverageShell.COVER_2, CoverageShell.COVER_4_QUARTERS, CoverageShell.MATCH_PALMS ->
                "CFB 27 Shell Disguise: Show Cover 3 Single-High -> Bail to 2-High ${selectedShell.shortLabel} to trap deep Posts!"
            CoverageShell.COVER_0_BLITZ, CoverageShell.ZONE_FIRE_BLITZ ->
                "CFB 27 Shell Disguise: Show Base 2-High Shell -> Creep Nickel at 0:05 & drop Opposite DE into hot slant lane!"
            CoverageShell.RED_ZONE_BRACKET ->
                "CFB 27 Red-Zone Disguise: Press Show Blitz -> Bracket #1 Slot Whip/Corner!"
        }

        // [W012.6] Madden 27 Coaching Adjustments checklist
        val flatDrop = if (topThreat == OpponentThreatTell.RPO_READ) 0 else 5
        val curlFlatDrop = if (topThreat == OpponentThreatTell.CORNER_FLOOD) 25 else 20
        val ballAir = if (quarter == 4 && scoreDiff > 8) "Swat Ball (No YAC/Moss)" else "Play Ball"
        val maddenAdj = "Zone Drops: Flats ${flatDrop}y / Curl-Flats ${curlFlatDrop}y / Hooks 10y • Ball-in-Air: $ballAir • Option: Conservative"

        return DefensiveCallSheetSummary(
            totalDefensiveSnaps = defLogs.size,
            dominantPersonnelLabel = dominantPers.substringBefore(" ("),
            personnelByDownNote = downHashBreakdown,
            flaggedThreatTell = topThreat,
            recommendedShellAndContain = counterCall,
            pressureWinRatesByPackage = pressureWinMap,
            bestPressurePackageLabel = bestPkg,
            cfbShellDisguiseCue = if (gameTitle == GameTitle.CFB_27) cfbDisguise else "Pre-Snap Disguise: Base Align -> Late Safety Rotation",
            maddenCoachingAdjustments = maddenAdj
        )
    }

    // ==================== WAVE 013 IMPLEMENTATIONS ====================

    /**
     * [W013.1]–[W013.7] Special Teams, Field Position & Hidden-Yards Tactical Engine.
     */
    fun evaluateSpecialTeamsAndHiddenYards(
        gameTitle: GameTitle,
        session: GameSessionEntity,
        drives: List<DriveSummaryItem>,
        kickerKpw: Int,
        windMph: Int,
        weHavePossession: Boolean
    ): SpecialTeamsAdvisorSnapshot {
        val scoreDiff = session.myScore - session.oppScore
        val q = session.quarter
        val clk = session.clockSecondsRemaining

        // [W013.1] & [W013.2] Kickoff Strategy + Onside vs Deep Kick + 3-TO inside final 2:30 of Q4
        val insideTwoThirtyQ4 = q == 4 && clk <= 150 && scoreDiff < 0
        val onsideRecProb = if (gameTitle == GameTitle.CFB_27) 14 else 11
        val deepStopSuccessProb = when {
            session.myTimeouts >= 3 && clk >= 115 -> 44
            session.myTimeouts == 2 && clk >= 125 -> 29
            session.myTimeouts == 1 && clk >= 135 -> 16
            else -> 4
        }
        val onsideVsDeep = if (insideTwoThirtyQ4) {
            if (scoreDiff >= -8 && deepStopSuccessProb > onsideRecProb + 8) {
                "DEEP KICK + ${session.myTimeouts} TOs WINS (${deepStopSuccessProb}% Stop+Drive WP vs ${onsideRecProb}% Onside): Pin deep & force 3-and-out!"
            } else {
                "ONSIDE KICK REQUIRED (${onsideRecProb}% Recovery > ${deepStopSuccessProb}% Deep-Clock Survival): Insufficient TO/clock to kick deep!"
            }
        } else {
            "Inside 2:30 Q4 Trailing Comparator Standby (Deep+3TO = ~44% stop equity vs ~${onsideRecProb}% Onside)."
        }

        val kickoffCall = when {
            insideTwoThirtyQ4 && (scoreDiff < -8 || deepStopSuccessProb <= onsideRecProb + 8) ->
                "ONSIDE KICK (High-Bounce Drizzle • ~${onsideRecProb}% Rec)"
            windMph <= -10 ->
                "FULL POWER DEEP KICK (Headwind ${windMph}mph prevents touchback -> pin inside Opp 18!)"
            else ->
                "SKY KICK TO 5-YD COFFIN CORNER (Pin inside Own 18 vs 25/30-yd Touchback!)"
        }

        // [W013.3] Punt Return Block vs Safe Man alignment alerts on 4th-and-short midfield fake-punt danger zones
        val puntSafeAlert = if (!weHavePossession && session.currentDown == 4 && session.yardsToGain <= 4 && session.yardLineFromOwnGoal in 36..64) {
            "FAKE-PUNT DANGER ZONE (4th & ${session.yardsToGain} Midfield): Call PUNT SAFE MAN — do NOT run all-out Punt Block!"
        } else null

        // [W013.4] College wide-hash FG centering runs ("Run left sweep on 3rd & 14 to center 46-yd FG onto middle hash")
        val fgDist = (100 - session.yardLineFromOwnGoal) + 17
        val wideHashCenterCue = if (
            weHavePossession &&
            gameTitle == GameTitle.CFB_27 &&
            session.currentDown == 3 &&
            session.yardsToGain >= 8 &&
            session.currentHash != HashMark.MIDDLE &&
            fgDist in 32..(45 + (kickerKpw - 75) / 2)
        ) {
            val dir = if (session.currentHash == HashMark.RIGHT) "LEFT SWEEP / TOSS" else "RIGHT SWEEP / TOSS"
            "CFB Wide-Hash FG Centering [W013.4]: Run $dir on 3rd & ${session.yardsToGain} to center ${fgDist}-yd FG onto Middle Hash!"
        } else null

        // [W013.5] Ice the Kicker vs Save Timeout for Comeback Drive prompt
        val iceKickerPrompt = when {
            session.myTimeouts <= 0 -> "0 Timeouts Left: Cannot Ice Kicker — set FG Block Return man deep for short kick!"
            q == 4 && clk in 12..95 && scoreDiff in -3..0 ->
                "SAVE TIMEOUT FOR COMEBACK DRIVE (${session.myTimeouts} TO left, ${clk}s): Do NOT burn TO icing kicker — preserve clock for 2-minute answer!"
            q in setOf(2, 4) && clk <= 11 && fgDist >= 44 ->
                "ICE THE KICKER AT 0:02 PLAY CLOCK: ${clk}s left leaves no full drive anyway — rattle ${fgDist}-yd Stadium Pulse kick meter!"
            else -> "Hold TO unless play-clock bleed needed; save TOs for offensive 2-minute drill."
        }

        // [W013.6] Hidden-yardage net field-position differential (Avg Start Own 34 vs Opp Own 23 = +11 yds)
        val myAvgStart = if (drives.isNotEmpty()) {
            drives.map { it.startYardLine }.average().roundToInt().coerceIn(1, 99)
        } else 25
        val oppAvgStart = session.oppAvgStartYardLine.coerceIn(1, 99)
        val netHidden = myAvgStart - oppAvgStart
        val sign = if (netHidden >= 0) "+" else ""
        val hiddenHeadline = "Avg Start OWN $myAvgStart vs Opp OWN $oppAvgStart = ${sign}${netHidden} Hidden Yds"

        // [W013.7] Two-minute Hail-Mary / Lateral-Drill defensive prevent alignment reminder under 0:08 remaining
        val hailMaryAlert = if ((q == 2 || q == 4) && clk in 1..8 && (!weHavePossession || scoreDiff > 0)) {
            "UNDER 0:08 ALERT (${clk}s): Call PREVENT 3-DEEP QUARTERS + Back Off 15y + Swat Ball ONLY (No DPI / Watch Hook-and-Ladder Lateral)!"
        } else null

        return SpecialTeamsAdvisorSnapshot(
            kickoffDirective = kickoffCall,
            onsideVsDeep3ToComparison = onsideVsDeep,
            puntReturnSafeManAlert = puntSafeAlert,
            wideHashCenteringRunCue = wideHashCenterCue,
            iceKickerDecisionPrompt = iceKickerPrompt,
            avgMyStartYardLine = myAvgStart,
            avgOppStartYardLine = oppAvgStart,
            hiddenYardageNetDiff = netHidden,
            hiddenYardageHeadline = hiddenHeadline,
            hailMaryPreventAlert = hailMaryAlert
        )
    }

    // ==================== WAVE 014 IMPLEMENTATIONS ====================

    /**
     * [W014.4] Extracts clean monospace hot-route tokens (`X->Drag`, `Y->Seam`, `RB->Texas`, `Z->Smart-Out`).
     */
    fun parseHotRouteShorthandTags(rawShorthand: String, fallbackReadNote: String = ""): List<String> {
        val source = if (rawShorthand.isNotBlank()) rawShorthand else fallbackReadNote
        val arrowMatches = Regex("\\b(?:QB|RB|HB|FB|TE|WR[1-4]?|[XYZAB]|SLOT)\\s*->\\s*[A-Za-z0-9-]+", RegexOption.IGNORE_CASE)
            .findAll(source)
            .map { it.value.replace(Regex("\\s+"), "") }
            .toList()
        if (arrowMatches.isNotEmpty()) return arrowMatches.distinct().take(5)
        if (rawShorthand.isNotBlank()) {
            return rawShorthand.split(Regex("[,;|•]+"))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(4)
        }
        return emptyList()
    }

    /**
     * [W014.6] Ranks custom playbook counter notes dynamically by blending `historicalWinRatePct`
     * (Bayesian prior weight = 4 virtual snaps) with live logged `PlayCallLogEntity` outcomes!
     */
    fun rankPlaysWithBayesianLiveLogs(
        notes: List<PlaybookCounterNoteEntity>,
        logs: List<PlayCallLogEntity>,
        onlyStarredBreadAndButter: Boolean = false
    ): List<BayesianRankedPlay> {
        val offLogs = logs.filter { !it.isDefensiveCallLog }
        val filtered = if (onlyStarredBreadAndButter) {
            notes.filter { it.isStarredBreadAndButter }.take(6)
        } else notes

        return filtered.map { note ->
            val matchingLogs = offLogs.filter { log ->
                log.playConcept.contains(note.playName, ignoreCase = true) ||
                    (log.opponentShell == note.targetShell && log.playConcept.contains(note.formationName, ignoreCase = true))
            }
            val n = matchingLogs.size
            val worked = matchingLogs.count { it.outcomeTag.isPositive }
            // Bayesian posterior with prior weight k = 4 snaps
            val priorWeight = 4.0
            val posterior = (((note.historicalWinRatePct * priorWeight) + (worked * 100.0)) / (priorWeight + n))
                .roundToInt()
                .coerceIn(1, 99)

            BayesianRankedPlay(
                note = note,
                posteriorWinRatePct = posterior,
                inGameSampleCount = n,
                parsedHotRoutes = parseHotRouteShorthandTags(note.hotRouteShorthand, note.primaryReadAndHotRoute)
            )
        }.sortedWith(
            compareByDescending<BayesianRankedPlay> { it.note.isStarredBreadAndButter }
                .thenByDescending { it.posteriorWinRatePct }
                .thenByDescending { it.inGameSampleCount }
        )
    }

    /**
     * [W014.1]–[W014.3] Groups saved formation plays into 4-Play EA Audible Sets (`Square/X`, `Triangle/Y`, `L1/LB`, `R1/RB`),
     * checks green across all 4 core defensive families (`Man Blitz`, `1-High Zone`, `2-High Zone`, `Match`),
     * and flags Audible Blindspots!
     */
    fun buildFormationAudibleBags(
        rankedPlays: List<BayesianRankedPlay>
    ): List<FormationAudibleBag> {
        if (rankedPlays.isEmpty()) return emptyList()

        return rankedPlays
            .groupBy { it.note.formationName.trim().ifBlank { "Custom Formation" } }
            .map { (formation, plays) ->
                val slots = linkedMapOf<AudibleSlot, BayesianRankedPlay>()
                val usedIds = mutableSetOf<Long>()

                // First honor explicit slot assignments
                for (slot in AudibleSlot.entries) {
                    val match = plays.firstOrNull { it.note.audibleSlotTag == slot.name && it.note.id !in usedIds }
                    if (match != null) {
                        slots[slot] = match
                        usedIds += match.note.id
                    }
                }
                // Fill remaining empty audible slots with highest-posterior remaining plays in this formation
                for (slot in AudibleSlot.entries) {
                    if (slot !in slots) {
                        val next = plays.firstOrNull { it.note.id !in usedIds }
                        if (next != null) {
                            slots[slot] = next
                            usedIds += next.note.id
                        }
                    }
                }

                val shellsCovered = plays.map { it.note.targetShell }.toSet()
                val hasManBlitz = CoverageShell.COVER_0_BLITZ in shellsCovered || CoverageShell.MAN_COVER_1 in shellsCovered
                val hasOneHigh = CoverageShell.COVER_3_SKY in shellsCovered || CoverageShell.ZONE_FIRE_BLITZ in shellsCovered
                val hasTwoHigh = CoverageShell.COVER_2 in shellsCovered || CoverageShell.COVER_4_QUARTERS in shellsCovered
                val hasMatch = CoverageShell.MATCH_PALMS in shellsCovered || CoverageShell.COVER_4_QUARTERS in shellsCovered

                val hasLightBoxRun = plays.any {
                    it.note.playName.contains("Zone", ignoreCase = true) ||
                        it.note.playName.contains("Duo", ignoreCase = true) ||
                        it.note.playName.contains("Run", ignoreCase = true) ||
                        it.note.playName.contains("Power", ignoreCase = true) ||
                        it.note.playName.contains("Trap", ignoreCase = true) ||
                        it.note.playName.contains("Draw", ignoreCase = true) ||
                        it.note.playName.contains("RPO", ignoreCase = true)
                }

                val blindspots = buildList {
                    if (!hasManBlitz) add("Missing Man-Blitz Hot Beater (Cover 0 / Cover 1)")
                    if (!hasLightBoxRun) add("Missing Light-Box Run / RPO Box-Count Audible")
                    if (!hasOneHigh) add("Missing 1-High Cover 3 Beater")
                    if (!hasTwoHigh) add("Missing 2-High Cover 2/4 Beater")
                    if (!hasMatch) add("Missing Pattern-Match / Palms Breaker")
                }

                FormationAudibleBag(
                    formationName = formation,
                    slotAssignments = slots,
                    coversManBlitz = hasManBlitz,
                    coversOneHighZone = hasOneHigh,
                    coversTwoHighZone = hasTwoHigh,
                    coversMatch = hasMatch,
                    blindspotWarnings = blindspots
                )
            }
            .sortedByDescending { it.slotAssignments.size }
    }

    /**
     * [W014.5] Exports custom playbook counter notes as a portable JSON pack sharable between CFB 27 Dynasty and Madden 27 Franchise.
     */
    fun exportPlaybookCounterPackJson(notes: List<PlaybookCounterNoteEntity>): String {
        val pack = PortablePlaybookCounterPack(
            entries = notes.map { n ->
                PortablePlaybookCounterEntry(
                    targetShell = n.targetShell,
                    preferredFieldZone = n.preferredFieldZone,
                    formationName = n.formationName,
                    playName = n.playName,
                    primaryReadAndHotRoute = n.primaryReadAndHotRoute,
                    historicalWinRatePct = n.historicalWinRatePct,
                    audibleSlotTag = n.audibleSlotTag,
                    hotRouteShorthand = n.hotRouteShorthand,
                    isStarredBreadAndButter = n.isStarredBreadAndButter
                )
            }
        )
        return packJson.encodeToString(pack)
    }

    /**
     * [W014.5] Parses an imported Playbook Counter Pack JSON string into `PlaybookCounterNoteEntity` rows for [targetProgramId].
     */
    fun importPlaybookCounterPackJson(
        rawJson: String,
        targetProgramId: Long
    ): List<PlaybookCounterNoteEntity> {
        val pack = packJson.decodeFromString<PortablePlaybookCounterPack>(rawJson.trim())
        return pack.entries.take(100).map { e ->
            PlaybookCounterNoteEntity(
                programId = targetProgramId,
                targetShell = e.targetShell,
                preferredFieldZone = e.preferredFieldZone,
                formationName = e.formationName.trim().ifBlank { "Imported Formation" }.take(40),
                playName = e.playName.trim().ifBlank { "Imported Play" }.take(48),
                primaryReadAndHotRoute = e.primaryReadAndHotRoute.trim().take(120),
                historicalWinRatePct = e.historicalWinRatePct.coerceIn(1, 100),
                audibleSlotTag = AudibleSlot.entries.firstOrNull { it.name == e.audibleSlotTag }?.name ?: AudibleSlot.SQUARE_X.name,
                hotRouteShorthand = e.hotRouteShorthand.trim().take(80),
                isStarredBreadAndButter = e.isStarredBreadAndButter
            )
        }
    }
}
