package com.sidelineiq.app.domain.career

import androidx.compose.runtime.Immutable
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.CustomSpreadsheetRowEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import java.util.Locale
import kotlin.math.roundToInt

enum class SpreadsheetWorkbookTab(val label: String, val slug: String) {
    GAMING_DYNASTY_LIST("Gaming & Dynasties", "gaming_dynasty_list"),
    SEASON_LEDGER("Season W-L Ledger", "season_ledger"),
    PLAYER_GAME_STATS("Player & Game Stats", "player_game_stats"),
    RECRUITING_AND_CAP("Recruits & Cap Sheet", "recruiting_cap_sheet"),
    CUSTOM_FREEFORM("Custom Spreadsheet", "custom_spreadsheet")
}

@Immutable
data class CareerVaultSummary(
    val totalCampaigns: Int = 0,
    val activeCampaignsCount: Int = 0,
    val totalSeasonsLogged: Int = 0,
    val allTimeWins: Int = 0,
    val allTimeLosses: Int = 0,
    val allTimeTies: Int = 0,
    val careerWinPct: Double = 0.0,
    val totalChampionships: Int = 0,
    val totalPointsFor: Int = 0,
    val totalPointsAgainst: Int = 0,
    val totalStatLinesLogged: Int = 0,
    val topStatLeaderHeadline: String = "No stats logged yet — add your first player or game line below."
)

@Immutable
data class SpreadsheetTableGrid(
    val tab: SpreadsheetWorkbookTab,
    val sheetTitle: String,
    val headers: List<String>,
    val rows: List<List<String>>
)

/**
 * Pure Kotlin Career Rollup, Football Stat Efficiency, and RFC-4180 CSV / Google-Sheets TSV Engine.
 * Columns align 1-to-1 with the user's Sideline IQ Master Google Sheet workbook.
 */
object CareerSpreadsheetEngine {

    const val DEFAULT_MASTER_GOOGLE_SHEET_URL: String =
        "https://docs.google.com/spreadsheets/d/1vCyTJLC_o0TSHcE-Mrp7CRHXvUk3Zhz-onqA4t1GqR0/edit"

    fun summarizeCareerVault(
        campaigns: List<GamingCampaignEntity>,
        seasons: List<DynastySeasonRecordEntity>,
        stats: List<PlayerStatLineEntity>
    ): CareerVaultSummary {
        val activeCount = campaigns.count {
            it.statusLabel.equals("ACTIVE", ignoreCase = true) ||
                it.statusLabel.equals("ONLINE LEAGUE", ignoreCase = true)
        }
        val wins = seasons.sumOf { it.wins }
        val losses = seasons.sumOf { it.losses }
        val ties = seasons.sumOf { it.ties }
        val totalGames = wins + losses + ties
        val winPct = if (totalGames > 0) {
            (((wins + ties * 0.5) / totalGames.toDouble()) * 1000.0).roundToInt() / 10.0
        } else 0.0

        val titles = seasons.count { it.wonChampionship }
        val pf = seasons.sumOf { it.pointsFor }
        val pa = seasons.sumOf { it.pointsAgainst }

        val topPasser = stats.filter { it.passYards > 0 }.maxByOrNull { it.passYards }
        val topRusher = stats.filter { it.rushYards > 0 }.maxByOrNull { it.rushYards }
        val topDef = stats.filter { it.totalTackles > 0 || it.sacksTenths > 0 || it.defensiveInterceptions > 0 }
            .maxByOrNull { it.totalTackles + (it.sacksTenths / 2) + (it.defensiveInterceptions * 8) }

        val leaderLine = buildList {
            topPasser?.let { add("Pass: ${it.playerName} ${it.passYards}y/${it.passTouchdowns}TD") }
            topRusher?.let { add("Rush: ${it.playerName} ${it.rushYards}y/${it.rushTouchdowns}TD") }
            topDef?.let { add("Def: ${it.playerName} ${it.totalTackles}TKL/${formatSacksTenths(it.sacksTenths)}SK") }
        }.joinToString(" • ").ifBlank {
            "0 premade rows • Add your own players, game stats, or dynasty seasons below."
        }

        return CareerVaultSummary(
            totalCampaigns = campaigns.size,
            activeCampaignsCount = activeCount,
            totalSeasonsLogged = seasons.size,
            allTimeWins = wins,
            allTimeLosses = losses,
            allTimeTies = ties,
            careerWinPct = winPct,
            totalChampionships = titles,
            totalPointsFor = pf,
            totalPointsAgainst = pa,
            totalStatLinesLogged = stats.size,
            topStatLeaderHeadline = leaderLine
        )
    }

    fun computeCompletionPct(completions: Int, attempts: Int): Double {
        if (attempts <= 0) return 0.0
        return ((completions.toDouble() / attempts.toDouble()) * 1000.0).roundToInt() / 10.0
    }

    fun computeYardsPerAttempt(yards: Int, attempts: Int): Double {
        if (attempts <= 0) return 0.0
        return ((yards.toDouble() / attempts.toDouble()) * 10.0).roundToInt() / 10.0
    }

    /**
     * Standard NFL Passer Rating (0.0 .. 158.3).
     */
    fun computeNflPasserRating(
        completions: Int,
        attempts: Int,
        yards: Int,
        touchdowns: Int,
        interceptions: Int
    ): Double {
        if (attempts <= 0) return 0.0
        val att = attempts.toDouble()
        val a = (((completions / att) - 0.3) * 5.0).coerceIn(0.0, 2.375)
        val b = (((yards / att) - 3.0) * 0.25).coerceIn(0.0, 2.375)
        val c = ((touchdowns / att) * 20.0).coerceIn(0.0, 2.375)
        val d = (2.375 - ((interceptions / att) * 25.0)).coerceIn(0.0, 2.375)
        val rtg = ((a + b + c + d) / 6.0) * 100.0
        return (rtg * 10.0).roundToInt() / 10.0
    }

    /**
     * Standard NCAA / CFB 27 Passing Efficiency Rating.
     */
    fun computeCfbPassEfficiency(
        completions: Int,
        attempts: Int,
        yards: Int,
        touchdowns: Int,
        interceptions: Int
    ): Double {
        if (attempts <= 0) return 0.0
        val raw = ((8.4 * yards) + (330.0 * touchdowns) + (100.0 * completions) - (200.0 * interceptions)) /
            attempts.toDouble()
        return (raw * 10.0).roundToInt() / 10.0
    }

    fun formatSacksTenths(sacksTenths: Int): String =
        String.format(Locale.US, "%.1f", sacksTenths / 10.0)

    fun parseSacksInputToTenths(raw: String): Int {
        val v = raw.trim().toDoubleOrNull() ?: 0.0
        return (v * 10.0).roundToInt().coerceAtLeast(0)
    }

    fun buildSpreadsheetGrid(
        tab: SpreadsheetWorkbookTab,
        campaigns: List<GamingCampaignEntity>,
        seasons: List<DynastySeasonRecordEntity>,
        stats: List<PlayerStatLineEntity>,
        recruits: List<CfbRecruitEntity>,
        nilValuations: List<NilValuationEntity>,
        contracts: List<MaddenPlayerContractEntity>,
        draftProspects: List<MaddenDraftProspectEntity>,
        customRows: List<CustomSpreadsheetRowEntity>,
        activeCustomSheetName: String
    ): SpreadsheetTableGrid {
        val campaignById = campaigns.associateBy { it.id }

        return when (tab) {
            SpreadsheetWorkbookTab.GAMING_DYNASTY_LIST -> {
                val headers = listOf(
                    "Save / Dynasty Name",
                    "Game Title",
                    "Team / Character",
                    "Coach / Handle",
                    "Current Year",
                    "Status",
                    "Difficulty / Sliders",
                    "Record (W-L-T)",
                    "Championships",
                    "Goals & Notes"
                )
                val rows = campaigns.map { c ->
                    val campSeasons = seasons.filter { it.campaignId == c.id }
                    val w = campSeasons.sumOf { it.wins }
                    val l = campSeasons.sumOf { it.losses }
                    val t = campSeasons.sumOf { it.ties }
                    val titles = campSeasons.count { it.wonChampionship }
                    val recText = if (t > 0) "$w-$l-$t" else "$w-$l"
                    listOf(
                        c.campaignTitle,
                        c.gameName,
                        c.teamOrCharacterName,
                        c.coachOrHandleName,
                        c.currentSeasonYear.toString(),
                        c.statusLabel,
                        c.difficultyOrSliders,
                        recText,
                        titles.toString(),
                        c.careerNotesAndGoals
                    )
                }
                SpreadsheetTableGrid(tab, "Gaming_Dynasty_List", headers, rows)
            }

            SpreadsheetWorkbookTab.SEASON_LEDGER -> {
                val headers = listOf(
                    "Save / Dynasty",
                    "Season Year",
                    "Team",
                    "Wins",
                    "Losses",
                    "Ties",
                    "Win %",
                    "Conf W-L",
                    "Points For",
                    "Points Against",
                    "Point Diff",
                    "Postseason Result",
                    "Championship",
                    "Recruiting / Draft & Awards"
                )
                val rows = seasons.map { s ->
                    val saveName = campaignById[s.campaignId]?.campaignTitle ?: "Dynasty #${s.campaignId}"
                    val total = s.wins + s.losses + s.ties
                    val pct = if (total > 0) {
                        String.format(Locale.US, "%.1f%%", ((s.wins + s.ties * 0.5) / total) * 100.0)
                    } else "0.0%"
                    val diff = s.pointsFor - s.pointsAgainst
                    val diffText = if (diff >= 0) "+$diff" else "$diff"
                    val extra = listOf(s.recruitingOrDraftRank, s.awardOrStorylineNotes)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    listOf(
                        saveName,
                        s.seasonYear.toString(),
                        s.teamName,
                        s.wins.toString(),
                        s.losses.toString(),
                        s.ties.toString(),
                        pct,
                        "${s.confWins}-${s.confLosses}",
                        s.pointsFor.toString(),
                        s.pointsAgainst.toString(),
                        diffText,
                        s.postseasonResult,
                        if (s.wonChampionship) "CHAMPION" else "-",
                        extra
                    )
                }
                SpreadsheetTableGrid(tab, "Season_Ledger", headers, rows)
            }

            SpreadsheetWorkbookTab.PLAYER_GAME_STATS -> {
                val headers = listOf(
                    "Save / Dynasty",
                    "Year",
                    "Scope",
                    "Player Name",
                    "Pos",
                    "Class/Age",
                    "GP",
                    "Pass CMP",
                    "Pass ATT",
                    "Pass Yds",
                    "Pass TD",
                    "INT",
                    "Passer Rtg",
                    "Rush ATT",
                    "Rush Yds",
                    "YPC",
                    "Rush TD",
                    "REC",
                    "Rec Yds",
                    "Rec TD",
                    "Tackles",
                    "Sacks",
                    "DEF INT / Notes"
                )
                val rows = stats.map { st ->
                    val saveName = st.campaignId?.let { campaignById[it]?.campaignTitle }
                        ?: st.campaignTag.ifBlank { "My Save" }
                    val rtg = computeNflPasserRating(
                        st.passCompletions,
                        st.passAttempts,
                        st.passYards,
                        st.passTouchdowns,
                        st.interceptionsThrown
                    )
                    val ypc = computeYardsPerAttempt(st.rushYards, st.rushAttempts)
                    val defNotes = buildString {
                        append("${st.defensiveInterceptions} INT")
                        if (st.forcedFumbles > 0) append(" / ${st.forcedFumbles} FF")
                        if (st.fieldGoalsAttempted > 0) append(" / ${st.fieldGoalsMade}-${st.fieldGoalsAttempted} FG")
                        if (st.honorsOrNotes.isNotBlank()) append(" • ${st.honorsOrNotes}")
                    }
                    listOf(
                        saveName,
                        st.seasonYear.toString(),
                        st.scopeLabel,
                        st.playerName,
                        st.position,
                        st.classOrAgeLabel,
                        st.gamesPlayed.toString(),
                        st.passCompletions.toString(),
                        st.passAttempts.toString(),
                        st.passYards.toString(),
                        st.passTouchdowns.toString(),
                        st.interceptionsThrown.toString(),
                        rtg.toString(),
                        st.rushAttempts.toString(),
                        st.rushYards.toString(),
                        ypc.toString(),
                        st.rushTouchdowns.toString(),
                        st.receptions.toString(),
                        st.receivingYards.toString(),
                        st.receivingTouchdowns.toString(),
                        st.totalTackles.toString(),
                        formatSacksTenths(st.sacksTenths),
                        defNotes
                    )
                }
                SpreadsheetTableGrid(tab, "Player_Game_Stats", headers, rows)
            }

            SpreadsheetWorkbookTab.RECRUITING_AND_CAP -> {
                val headers = listOf(
                    "Game Mode",
                    "Name",
                    "Pos",
                    "Stage / Dev Trait",
                    "Rating / Stars",
                    "NIL / Cap Hit",
                    "Action / Dealbreaker",
                    "Notes"
                )
                val rows = buildList {
                    recruits.forEach { r ->
                        add(
                            listOf(
                                "CFB 27 Recruit",
                                r.fullName,
                                r.position,
                                r.stage.label,
                                "${r.starRating}★ ${r.archetype}",
                                "${r.weeklyHoursAllocated} hrs/wk",
                                "${r.dealbreakerName} (${r.myDealbreakerGrade.display})",
                                "vs ${r.rivalSchoolName} (${r.leadMarginPoints} pts)"
                            )
                        )
                    }
                    nilValuations.forEach { n ->
                        add(
                            listOf(
                                "CFB 27 NIL",
                                n.athleteName,
                                n.position,
                                if (n.isReturningPlayer) "Retention" else "Portal/HS",
                                n.overallOrStarLabel,
                                "Offer ${n.offeredNilThousands}K (Exp ${n.expectedNilThousands}K)",
                                n.riskLevel.label,
                                ""
                            )
                        )
                    }
                    contracts.forEach { c ->
                        val hit = ((c.baseSalaryMillions + c.proratedBonusMillions) * 10.0).roundToInt() / 10.0
                        add(
                            listOf(
                                "Madden 27 Cap",
                                c.fullName,
                                c.position,
                                c.devTrait.label,
                                "${c.overallRating} OVR (Age ${c.age})",
                                "${hit}M (${c.contractYearsLeft}y left)",
                                c.plannedCapAction.label,
                                "Dead Cap ${c.totalPenaltyDeadCapMillions}M"
                            )
                        )
                    }
                    draftProspects.forEach { p ->
                        add(
                            listOf(
                                "Madden 27 Draft",
                                p.fullName,
                                p.position,
                                "Rank #${p.customBoardRank} (Rd ${p.projectedRound})",
                                "${p.scoutingLetterGrade} (${p.fortyYardDashSeconds}s 40)",
                                p.college,
                                p.archetype,
                                p.cfbStorylineNotes.orEmpty()
                            )
                        )
                    }
                }
                SpreadsheetTableGrid(tab, "Recruiting_Cap_Sheet", headers, rows)
            }

            SpreadsheetWorkbookTab.CUSTOM_FREEFORM -> {
                val filtered = customRows.filter {
                    activeCustomSheetName.isBlank() || it.sheetName.equals(activeCustomSheetName, ignoreCase = true)
                }
                val headerEntity = filtered.firstOrNull { it.isHeaderRow }
                val headers = if (headerEntity != null) {
                    listOf(
                        headerEntity.colA.ifBlank { "Column A" },
                        headerEntity.colB.ifBlank { "Column B" },
                        headerEntity.colC.ifBlank { "Column C" },
                        headerEntity.colD.ifBlank { "Column D" },
                        headerEntity.colE.ifBlank { "Column E" },
                        headerEntity.colF.ifBlank { "Column F" }
                    )
                } else {
                    listOf("Col A", "Col B", "Col C", "Col D", "Col E", "Col F")
                }
                val dataRows = filtered.filter { !it.isHeaderRow }.map { r ->
                    listOf(r.colA, r.colB, r.colC, r.colD, r.colE, r.colF)
                }
                val title = activeCustomSheetName.ifBlank { "Custom_Spreadsheet" }
                SpreadsheetTableGrid(tab, title, headers, dataRows)
            }
        }
    }

    /**
     * Encodes [grid] into RFC-4180 compliant CSV ready for Google Sheets / Excel.
     */
    fun encodeToCsv(grid: SpreadsheetTableGrid): String {
        val sb = StringBuilder()
        sb.appendLine(grid.headers.joinToString(",") { escapeCsvCell(it) })
        grid.rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { escapeCsvCell(it) })
        }
        return sb.toString()
    }

    /**
     * Encodes [grid] into Tab-Separated Values (TSV) so pasting into cell A1 or A2 in Google Sheets
     * splits every column cleanly with zero formula disruption.
     */
    fun encodeToTsv(grid: SpreadsheetTableGrid, includeHeaders: Boolean = false): String {
        val sb = StringBuilder()
        if (includeHeaders) {
            sb.appendLine(grid.headers.joinToString("\t") { sanitizeTsvCell(it) })
        }
        grid.rows.forEach { row ->
            sb.appendLine(row.joinToString("\t") { sanitizeTsvCell(it) })
        }
        return sb.toString()
    }

    /**
     * Parses RFC-4180 CSV text (supporting quoted commas and escaped double quotes) into rows of cells.
     */
    fun parseCsv(rawCsv: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        val normalized = rawCsv.replace("\r\n", "\n").replace('\r', '\n')

        while (i < normalized.length) {
            val ch = normalized[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < normalized.length && normalized[i + 1] == '"') {
                            cell.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        cell.append(ch)
                    }
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                }
                ch == '\n' -> {
                    currentRow.add(cell.toString().trim())
                    cell.clear()
                    if (currentRow.any { it.isNotBlank() }) {
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> cell.append(ch)
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString().trim())
            if (currentRow.any { it.isNotBlank() }) {
                rows.add(currentRow.toList())
            }
        }
        return rows
    }

    private fun escapeCsvCell(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun sanitizeTsvCell(value: String): String =
        value.replace('\t', ' ').replace('\n', ' ')
}
