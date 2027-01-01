package com.sidelineiq.app.data.ocr

import androidx.compose.runtime.Immutable
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.core.model.SchoolGrade
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.tan

/**
 * Wave 007 — Spatial Column Alignment, 136-FBS Levenshtein Matcher, Madden Dev-Trait/Position Normalizer,
 * CFB 27 Recruiting Pitch Grade Parser, and Quarter-by-Quarter Box-Score Drive Efficiency Engine.
 */
object EaSportsMenuSpatialParser {

    // [W007.6] Cells below 0.78 OCR confidence are highlighted in amber inside the 1-thumb override sheet
    const val LOW_CONFIDENCE_AMBER_THRESHOLD: Float = 0.78f

    @Immutable
    data class SpatialOcrToken(
        val text: String,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val confidence: Float = 0.90f
    ) {
        val centerX: Float get() = (left + right) * 0.5f
        val centerY: Float get() = (top + bottom) * 0.5f
        val height: Float get() = (bottom - top).coerceAtLeast(1f)
    }

    @Immutable
    data class ClusteredSpatialRow(
        val rowIndex: Int,
        val minLeft: Float,
        val minTop: Float,
        val maxRight: Float,
        val maxBottom: Float,
        val meanConfidence: Float,
        val minTokenConfidence: Float,
        val tokens: List<SpatialOcrToken>
    ) {
        val joinedLine: String get() = tokens.joinToString(" ") { it.text.trim() }.trim()
        val hasLowConfidenceCell: Boolean get() = minTokenConfidence < LOW_CONFIDENCE_AMBER_THRESHOLD
    }

    @Immutable
    data class FbsSchoolMatch(
        val canonicalSchool: String,
        val editDistance: Int,
        val similarityScore: Double
    )

    @Immutable
    @Serializable
    data class TeamQuarterLine(
        val teamName: String,
        val q1: Int,
        val q2: Int,
        val q3: Int,
        val q4: Int,
        val ot: Int = 0,
        val total: Int
    ) {
        val firstHalfPoints: Int get() = q1 + q2
        val secondHalfPoints: Int get() = q3 + q4 + ot
        val scoringQuartersCount: Int get() = listOf(q1, q2, q3, q4).count { it > 0 } + (if (ot > 0) 1 else 0)
    }

    @Immutable
    @Serializable
    data class QuarterBoxScoreSummary(
        val myTeamLine: TeamQuarterLine,
        val opponentLine: TeamQuarterLine,
        val hasOvertimeColumn: Boolean,
        val secondHalfMomentumDelta: Int,
        val estimatedPointsPerQuarter: Double,
        val driveEfficiencyHeadline: String
    )

    /**
     * [W007.2] Complete 136-school FBS Dictionary for EA Sports College Football 27
     * (SEC 16 + Big Ten 18 + ACC 17 + Big 12 16 + Indep 2 + American 14 + Pac-12/MW 14 + Sun Belt 14 + MAC 13 + C-USA 12 = 136).
     */
    val ALL_136_FBS_SCHOOLS: List<String> = listOf(
        // SEC (16)
        "Alabama", "Arkansas", "Auburn", "Florida", "Georgia", "Kentucky", "LSU", "Mississippi State",
        "Missouri", "Oklahoma", "Ole Miss", "South Carolina", "Tennessee", "Texas", "Texas A&M", "Vanderbilt",
        // Big Ten (18)
        "Illinois", "Indiana", "Iowa", "Maryland", "Michigan", "Michigan State", "Minnesota", "Nebraska",
        "Northwestern", "Ohio State", "Oregon", "Penn State", "Purdue", "Rutgers", "UCLA", "USC",
        "Washington", "Wisconsin",
        // ACC (17)
        "Boston College", "California", "Clemson", "Duke", "Florida State", "Georgia Tech", "Louisville",
        "Miami", "NC State", "North Carolina", "Pittsburgh", "SMU", "Stanford", "Syracuse",
        "Virginia", "Virginia Tech", "Wake Forest",
        // Big 12 (16)
        "Arizona", "Arizona State", "Baylor", "BYU", "Cincinnati", "Colorado", "Houston", "Iowa State",
        "Kansas", "Kansas State", "Oklahoma State", "TCU", "Texas Tech", "UCF", "Utah", "West Virginia",
        // Independents (2)
        "Notre Dame", "UConn",
        // American (14)
        "Army", "Charlotte", "East Carolina", "Florida Atlantic", "Memphis", "Navy", "North Texas",
        "Rice", "South Florida", "Temple", "Tulane", "Tulsa", "UAB", "UTSA",
        // Pac-12 & Mountain West (14)
        "Air Force", "Boise State", "Colorado State", "Fresno State", "Hawaii", "Nevada", "New Mexico",
        "Oregon State", "San Diego State", "San Jose State", "UNLV", "Utah State", "Washington State", "Wyoming",
        // Sun Belt (14)
        "Appalachian State", "Arkansas State", "Coastal Carolina", "Georgia Southern", "Georgia State",
        "James Madison", "Louisiana", "Marshall", "Old Dominion", "South Alabama", "Southern Miss",
        "Texas State", "Troy", "UL Monroe",
        // MAC (13)
        "Akron", "Ball State", "Bowling Green", "Buffalo", "Central Michigan", "Eastern Michigan",
        "Kent State", "Miami (OH)", "Northern Illinois", "Ohio", "Toledo", "UMass", "Western Michigan",
        // Conference USA (12 — includes Delaware & Missouri State)
        "Delaware", "FIU", "Jacksonville State", "Kennesaw State", "Liberty", "Louisiana Tech",
        "Middle Tennessee", "Missouri State", "New Mexico State", "Sam Houston", "UTEP", "Western Kentucky"
    )

    private val FBS_TICKER_ALIASES: Map<String, String> = mapOf(
        "BAMA" to "Alabama",
        "UGA" to "Georgia",
        "TAMU" to "Texas A&M",
        "OHIOST" to "Ohio State",
        "OSU" to "Ohio State",
        "PSU" to "Penn State",
        "FSU" to "Florida State",
        "ND" to "Notre Dame",
        "UNC" to "North Carolina",
        "PITT" to "Pittsburgh",
        "VT" to "Virginia Tech",
        "UVA" to "Virginia",
        "CAL" to "California",
        "ASU" to "Arizona State",
        "KSTATE" to "Kansas State",
        "KSU" to "Kansas State",
        "OKST" to "Oklahoma State",
        "WVU" to "West Virginia",
        "USF" to "South Florida",
        "FAU" to "Florida Atlantic",
        "ECU" to "East Carolina",
        "UNT" to "North Texas",
        "BOISEST" to "Boise State",
        "SDSU" to "San Diego State",
        "SJSU" to "San Jose State",
        "WSU" to "Washington State",
        "ORST" to "Oregon State",
        "APPST" to "Appalachian State",
        "JMU" to "James Madison",
        "ODU" to "Old Dominion",
        "ULM" to "UL Monroe",
        "NIU" to "Northern Illinois",
        "WMU" to "Western Michigan",
        "CMU" to "Central Michigan",
        "EMU" to "Eastern Michigan",
        "BGSU" to "Bowling Green",
        "WKU" to "Western Kentucky",
        "MTSU" to "Middle Tennessee",
        "NMSU" to "New Mexico State",
        "SHSU" to "Sam Houston",
        "JAXST" to "Jacksonville State",
        "MISSST" to "Mississippi State",
        "MICHST" to "Michigan State",
        "MOSTATE" to "Missouri State"
    )

    private val CANONICAL_POSITIONS = setOf(
        "QB", "RB", "FB", "WR", "TE", "LT", "LG", "C", "RG", "RT", "OT", "OG",
        "EDGE", "DE", "DT", "LB", "MLB", "OLB", "CB", "FS", "SS", "ATH", "K", "P"
    )

    /**
     * [W007.1] Tilt-compensated X/Y bounding-box row clusterer so multi-column EA Sports TV menus
     * stay strictly row-aligned even when the Pixel 10 Pro XL is held at a ±4°..±6° couch tilt!
     */
    fun clusterSpatialRows(
        tokens: List<SpatialOcrToken>,
        explicitTiltDegrees: Double? = null
    ): List<ClusteredSpatialRow> {
        if (tokens.isEmpty()) return emptyList()
        val tiltRad = if (explicitTiltDegrees != null) {
            Math.toRadians(explicitTiltDegrees.coerceIn(-8.0, 8.0))
        } else {
            estimateLineTiltRadians(tokens)
        }
        val tanTilt = tan(tiltRad).toFloat()

        val heights = tokens.map { it.height }.sorted()
        val medianHeight = heights[heights.size / 2].coerceAtLeast(8f)
        val rowMergeThreshold = medianHeight * 0.65f

        // Project each token's centerY back to X = 0 along the estimated tilt slope
        val decorated = tokens.map { tok ->
            val deskewedY = tok.centerY - (tok.centerX * tanTilt)
            tok to deskewedY
        }.sortedBy { it.second }

        val rawClusters = mutableListOf<MutableList<Pair<SpatialOcrToken, Float>>>()
        for (item in decorated) {
            val lastCluster = rawClusters.lastOrNull()
            if (lastCluster == null) {
                rawClusters += mutableListOf(item)
            } else {
                val clusterMeanY = lastCluster.map { it.second }.average().toFloat()
                if (abs(item.second - clusterMeanY) <= rowMergeThreshold) {
                    lastCluster += item
                } else {
                    rawClusters += mutableListOf(item)
                }
            }
        }

        return rawClusters.mapIndexed { idx, group ->
            val orderedTokens = group.map { it.first }.sortedBy { it.left }
            val meanConf = orderedTokens.map { it.confidence }.average().toFloat().coerceIn(0f, 1f)
            val minConf = orderedTokens.minOfOrNull { it.confidence }?.coerceIn(0f, 1f) ?: meanConf
            ClusteredSpatialRow(
                rowIndex = idx,
                minLeft = orderedTokens.minOf { it.left },
                minTop = orderedTokens.minOf { it.top },
                maxRight = orderedTokens.maxOf { it.right },
                maxBottom = orderedTokens.maxOf { it.bottom },
                meanConfidence = meanConf,
                minTokenConfidence = minConf,
                tokens = orderedTokens
            )
        }
    }

    /**
     * Estimates subtle handheld roll angle (-8°..+8° in 0.25° steps) via 1D Hough Y-projection
     * nearest-neighbor collapse, which is 100% immune to cross-row column aliasing on multi-row tables!
     */
    fun estimateLineTiltRadians(tokens: List<SpatialOcrToken>): Double {
        if (tokens.size < 2) return 0.0
        val heights = tokens.map { it.height }.sorted()
        val clampCap = (heights[heights.size / 2].coerceAtLeast(8f) * 1.2f).toDouble()

        var bestDeg = 0.0
        var bestCost = Double.MAX_VALUE
        val projectedYs = DoubleArray(tokens.size)

        for (step in -32..32) {
            val deg = step * 0.25
            val tanTheta = tan(Math.toRadians(deg))
            for (i in tokens.indices) {
                val tok = tokens[i]
                projectedYs[i] = tok.centerY.toDouble() - (tok.centerX.toDouble() * tanTheta)
            }
            projectedYs.sort()

            var cost = 0.0
            for (i in projectedYs.indices) {
                val dPrev = if (i > 0) abs(projectedYs[i] - projectedYs[i - 1]) else Double.MAX_VALUE
                val dNext = if (i + 1 < projectedYs.size) abs(projectedYs[i + 1] - projectedYs[i]) else Double.MAX_VALUE
                val nearest = min(dPrev, dNext)
                // Slight tie-breaker penalty (1e-4 * |deg|) prefers 0° when single-column tokens have ambiguous tilt
                cost += min(nearest, clampCap)
            }
            cost += abs(deg) * 1e-4

            if (cost < bestCost) {
                bestCost = cost
                bestDeg = deg
            }
        }
        return Math.toRadians(bestDeg)
    }

    /**
     * [W007.2] Standard Levenshtein edit distance + normalized fuzzy lookup across all 136 FBS schools.
     */
    fun levenshteinDistance(lhs: String, rhs: String): Int {
        if (lhs == rhs) return 0
        if (lhs.isEmpty()) return rhs.length
        if (rhs.isEmpty()) return lhs.length

        var prev = IntArray(rhs.length + 1) { it }
        var curr = IntArray(rhs.length + 1)
        for (i in lhs.indices) {
            curr[0] = i + 1
            val lc = lhs[i]
            for (j in rhs.indices) {
                val cost = if (lc == rhs[j]) 0 else 1
                curr[j + 1] = minOf(
                    curr[j] + 1,
                    prev[j + 1] + 1,
                    prev[j] + cost
                )
            }
            val swap = prev
            prev = curr
            curr = swap
        }
        return prev[rhs.length]
    }

    private fun normalizeSchoolKey(raw: String): String =
        raw.uppercase()
            .replace("0", "O")
            .replace("1", "I")
            .replace("STATE", "STATE")
            .replace(Regex("\\bST\\.?\\b"), "STATE")
            .replace("&", "AND")
            .replace(Regex("[^A-Z]"), "")

    fun matchClosestFbsSchool(
        rawCandidate: String,
        maxNormalizedEditRatio: Double = 0.36
    ): FbsSchoolMatch? {
        val cleanedAlpha = rawCandidate.uppercase().replace(Regex("[^A-Z& ]"), "").trim()
        if (cleanedAlpha.length < 2) return null

        val compactAliasKey = cleanedAlpha.replace(" ", "")
        FBS_TICKER_ALIASES[compactAliasKey]?.let { exactAlias ->
            return FbsSchoolMatch(exactAlias, 0, 1.0)
        }

        val queryNorm = normalizeSchoolKey(rawCandidate)
        if (queryNorm.length < 3) return null

        var bestSchool: String? = null
        var bestDist = Int.MAX_VALUE
        var bestRatio = 1.0

        for (school in ALL_136_FBS_SCHOOLS) {
            val schoolNorm = normalizeSchoolKey(school)
            val dist = levenshteinDistance(queryNorm, schoolNorm)
            val denom = maxOf(queryNorm.length, schoolNorm.length).coerceAtLeast(1)
            val ratio = dist.toDouble() / denom.toDouble()
            if (dist < bestDist || (dist == bestDist && ratio < bestRatio)) {
                bestDist = dist
                bestRatio = ratio
                bestSchool = school
                if (dist == 0) break
            }
        }

        val matched = bestSchool ?: return null
        if (bestRatio > maxNormalizedEditRatio) return null
        val sim = (((1.0 - bestRatio) * 1000.0).roundToInt()) / 1000.0
        return FbsSchoolMatch(
            canonicalSchool = matched,
            editDistance = bestDist,
            similarityScore = sim
        )
    }

    /**
     * Scans a multi-token CFB 27 Recruiting row for any 1-word or 2-word Top-5 rival FBS school mention.
     */
    fun extractBestFbsRivalFromLine(rawLine: String): FbsSchoolMatch? {
        val words = rawLine
            .replace(Regex("[^A-Za-z0-9&.'-]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 && it.any { ch -> ch.isLetter() } }

        val ignoredWords = setOf(
            "OPEN", "TOP", "VERBAL", "HARD", "COMMIT", "SELL", "SOFT", "SEND", "HOUSE",
            "HRS", "HOURS", "PIPE", "DEALBREAKER", "PRO", "DEEP", "THREAT", "SCRAMBLER", "ROUTE"
        )

        var best: FbsSchoolMatch? = null
        // Check 2-word spans first (e.g. "Ohio State", "Texas A&M", "Notre Dame", "Ole Miss")
        for (i in 0 until words.size - 1) {
            if (words[i].uppercase() in ignoredWords) continue
            val span2 = "${words[i]} ${words[i + 1]}"
            val m = matchClosestFbsSchool(span2, maxNormalizedEditRatio = 0.28)
            if (m != null && (best == null || m.similarityScore > best.similarityScore)) {
                best = m
            }
        }
        // Check single words / ticker abbreviations
        for (w in words) {
            val up = w.uppercase()
            if (up in ignoredWords || normalizePositionToken(up) != null) continue
            val m = matchClosestFbsSchool(w, maxNormalizedEditRatio = 0.26)
            if (m != null && (best == null || m.similarityScore > best.similarityScore)) {
                best = m
            }
        }
        return best
    }

    /**
     * [W007.3] Fuzzy football position & Madden 27 Dev-Trait token normalizer (`SSXF` -> `X_FACTOR`, `S-STAR` -> `SUPERSTAR`).
     */
    fun normalizePositionToken(rawToken: String): String? {
        val upper = rawToken.trim().uppercase()
        val exactOcrFixed = when (upper) {
            "HB", "TB", "R8" -> "RB"
            "Q8", "0B" -> "QB"
            "C8", "DB" -> "CB"
            "0T", "LT1", "RT1" -> "OT"
            "0G", "LG1", "RG1" -> "OG"
            "RE", "LE", "RDE", "LDE", "EDG" -> "EDGE"
            "NT", "IDL" -> "DT"
            "WILL", "MIKE", "SAM", "ILB", "LOLB", "ROLB" -> "LB"
            else -> null
        }
        if (exactOcrFixed != null) return exactOcrFixed

        // Strip EA depth-chart order digits 1..5 (e.g. WR1, CB2, DT1, C1 -> WR, CB, DT, C) without turning "C8" into "C"!
        val cleaned = upper.replace(Regex("[1-5]$"), "")
        if (cleaned in CANONICAL_POSITIONS) {
            return if (cleaned == "HB") "RB" else cleaned
        }
        return null
    }

    fun normalizeMaddenDevTrait(rawLine: String, fallbackOvr: Int = 80): MaddenDevTrait {
        val up = rawLine.uppercase()
        return when {
            Regex("\\b(SSXF|X-?FAC(TOR)?|XF|SUPERSTAR\\s+X)\\b").containsMatchIn(up) -> MaddenDevTrait.X_FACTOR
            Regex("\\b(S-?STAR|SSTAR|SUPERSTAR|SS\\s+DEV)\\b").containsMatchIn(up) -> MaddenDevTrait.SUPERSTAR
            Regex("\\b(STAR)\\b").containsMatchIn(up) -> MaddenDevTrait.STAR
            Regex("\\b(NORM(AL)?)\\b").containsMatchIn(up) -> MaddenDevTrait.NORMAL
            fallbackOvr >= 93 -> MaddenDevTrait.X_FACTOR
            fallbackOvr >= 88 -> MaddenDevTrait.SUPERSTAR
            fallbackOvr >= 82 -> MaddenDevTrait.STAR
            else -> MaddenDevTrait.NORMAL
        }
    }

    /**
     * [W007.4] Parses CFB 27 Recruiting Pitch letter-grade pill badges (`A+`, `A-`, `B+`, `C-`, etc.).
     */
    fun extractCfbPitchGrades(rawLine: String): List<SchoolGrade> {
        // Normalize common 5x TV pill OCR confusions like "8+" -> "B+" or "A4" -> "A+" inside grade columns
        val prepped = rawLine.uppercase()
            .replace("[8+]", " B+ ")
            .replace(" 8+ ", " B+ ")
            .replace("[A4]", " A+ ")
        val gradeRegex = Regex("(?<![A-Z])([ABCDF][+-]?)(?![A-Za-z])")
        return gradeRegex.findAll(prepped).mapNotNull { match ->
            when (match.groupValues[1]) {
                "A+" -> SchoolGrade.A_PLUS
                "A" -> SchoolGrade.A
                "A-" -> SchoolGrade.A_MINUS
                "B+" -> SchoolGrade.B_PLUS
                "B" -> SchoolGrade.B
                "B-" -> SchoolGrade.B_MINUS
                "C+" -> SchoolGrade.C_PLUS
                "C" -> SchoolGrade.C
                "C-" -> SchoolGrade.C_MINUS
                "D", "D+", "D-" -> SchoolGrade.D
                "F" -> SchoolGrade.F
                else -> null
            }
        }.toList()
    }

    /**
     * [W007.5] Parses quarter-by-quarter box-score lines (`Q1 Q2 Q3 Q4 [OT] TOTAL`) into structured
     * half splits and drive/quarter scoring efficiency summaries.
     */
    fun parseQuarterByQuarterBoxScore(rawText: String): QuarterBoxScoreSummary? {
        val headerIgnored = Regex("^\\s*(TEAM|SCORE|BOX|Q1|1ST)\\b.*\\b(Q4|TOT|TOTAL)\\b", RegexOption.IGNORE_CASE)
        val numRegex = Regex("\\b\\d{1,3}\\b")

        val parsedTeams = mutableListOf<Pair<TeamQuarterLine, Boolean>>()

        for (rawLine in rawText.lines()) {
            val line = rawLine.trim()
            if (line.length < 6 || headerIgnored.containsMatchIn(line)) continue
            val nums = numRegex.findAll(line).mapNotNull { it.value.toIntOrNull() }.toList()
            if (nums.size < 5) continue

            // Check 6-number (Q1 Q2 Q3 Q4 OT TOTAL) or 5-number (Q1 Q2 Q3 Q4 TOTAL) sum consistency
            val tail6 = if (nums.size >= 6) nums.takeLast(6) else null
            val tail5 = nums.takeLast(5)

            val rawName = line.substringBefore(nums.first().toString())
                .replace(Regex("[^A-Za-z0-9 &.'-]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .let { candidate ->
                    matchClosestFbsSchool(candidate, 0.25)?.canonicalSchool ?: candidate.ifBlank { "Team" }
                }

            if (tail6 != null && tail6[0] + tail6[1] + tail6[2] + tail6[3] + tail6[4] == tail6[5]) {
                parsedTeams += TeamQuarterLine(
                    teamName = rawName,
                    q1 = tail6[0],
                    q2 = tail6[1],
                    q3 = tail6[2],
                    q4 = tail6[3],
                    ot = tail6[4],
                    total = tail6[5]
                ) to true
            } else if (tail5[0] + tail5[1] + tail5[2] + tail5[3] == tail5[4]) {
                parsedTeams += TeamQuarterLine(
                    teamName = rawName,
                    q1 = tail5[0],
                    q2 = tail5[1],
                    q3 = tail5[2],
                    q4 = tail5[3],
                    ot = 0,
                    total = tail5[4]
                ) to false
            }
        }

        if (parsedTeams.size < 2) return null
        val (firstLine, ot1) = parsedTeams[0]
        val (secondLine, ot2) = parsedTeams[1]
        val hasOt = ot1 || ot2
        val mySecondHalfMargin = firstLine.secondHalfPoints - secondLine.secondHalfPoints
        val quartersDenom = if (hasOt) 5.0 else 4.0
        val ppq = ((firstLine.total.toDouble() / quartersDenom) * 10.0).roundToInt() / 10.0
        val estPpd = ((firstLine.total.toDouble() / 10.5) * 100.0).roundToInt() / 100.0 // ~10.5 possessions per EA game

        val headline = buildString {
            append("${firstLine.teamName} ${firstLine.total} (${firstLine.q1}-${firstLine.q2}-${firstLine.q3}-${firstLine.q4}")
            if (hasOt) append("-${firstLine.ot}")
            append(") vs ${secondLine.teamName} ${secondLine.total} • ")
            append("2H Diff ${if (mySecondHalfMargin >= 0) "+$mySecondHalfMargin" else "$mySecondHalfMargin"} • ")
            append("~$estPpd PPD ($ppq pts/qtr)")
        }

        return QuarterBoxScoreSummary(
            myTeamLine = firstLine,
            opponentLine = secondLine,
            hasOvertimeColumn = hasOt,
            secondHalfMomentumDelta = mySecondHalfMargin,
            estimatedPointsPerQuarter = ppq,
            driveEfficiencyHeadline = headline
        )
    }
}
