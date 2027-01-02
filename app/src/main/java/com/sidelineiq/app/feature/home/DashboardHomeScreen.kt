package com.sidelineiq.app.feature.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.AlertCrimson
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.DynastyNavTab
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineCardElevated
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.feature.career.CareerVaultUiState
import com.sidelineiq.app.feature.cfb27.CfbDynastyUiState
import com.sidelineiq.app.feature.gameday.GameDayUiState
import com.sidelineiq.app.feature.madden27.MaddenFranchiseUiState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private val OFF_POS_SET = setOf("QB", "RB", "HB", "FB", "WR", "TE", "LT", "LG", "C", "RG", "RT", "OT", "OG", "OL")
private val DEF_POS_SET = setOf("LE", "RE", "DT", "EDGE", "DE", "DL", "LOLB", "MLB", "ROLB", "LB", "CB", "FS", "SS", "S", "DB")

/**
 * Tab 1 — Modern Dynasty Dashboard Home Screen.
 * Clean, spacious, visual overview of your Team, Next Matchup, Season Schedule & Recaps,
 * Standings/Scoring Snapshot, Roster Leaders, and Dynasty Vault — zero clutter, zero split-screen wall.
 */
@Composable
fun DashboardHomeScreen(
    contentPadding: PaddingValues,
    activeGame: GameTitle,
    gameDayState: GameDayUiState,
    cfbState: CfbDynastyUiState,
    maddenState: MaddenFranchiseUiState,
    careerState: CareerVaultUiState,
    onSaveTeamProfile: (String, String, Int, Int, String, String, String?) -> Unit,
    onQuickLogGameScore: (String, Int, Int, String) -> Unit,
    onOpenLiveCoach: () -> Unit,
    onNavigateToTab: (DynastyNavTab) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val program = gameDayState.program
    val activeSession = gameDayState.session
    val archivedGames = gameDayState.archivedScheduleGames
    val accent = MaterialTheme.colorScheme.primary

    var showEditTeamSheet by rememberSaveable { mutableStateOf(false) }
    var showLogScoreSheet by rememberSaveable { mutableStateOf(false) }

    // Direct tap-on-crest photo picker for instant custom logo selection
    val quickCrestPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(context, uri, "team_logo")?.let { path ->
                    onSaveTeamProfile(
                        program?.teamName ?: "My Team",
                        program?.conferenceOrDivision.orEmpty(),
                        program?.seasonYear ?: 2027,
                        program?.weekNumber ?: 1,
                        program?.offensivePlaybook.orEmpty(),
                        program?.defensivePlaybook.orEmpty(),
                        path
                    )
                }
            }
        }
    }

    // Compute clean Team Ratings & Record
    val wins = archivedGames.count { it.myScore > it.oppScore }
    val losses = archivedGames.count { it.myScore < it.oppScore }
    val ties = archivedGames.count { it.myScore == it.oppScore }
    val recordLabel = if (ties > 0) "$wins-$losses-$ties" else "$wins-$losses"

    val (ovrDisplay, offDisplay, defDisplay, bankTitle, bankDisplay) = if (activeGame == GameTitle.MADDEN_27) {
        val contracts = maddenState.contracts
        val ovr = if (contracts.isNotEmpty()) "${contracts.map { it.overallRating }.average().roundToInt()}" else "--"
        val offList = contracts.filter { it.position.uppercase(Locale.US) in OFF_POS_SET }
        val defList = contracts.filter { it.position.uppercase(Locale.US) in DEF_POS_SET }
        val off = if (offList.isNotEmpty()) "${offList.map { it.overallRating }.average().roundToInt()}" else "--"
        val def = if (defList.isNotEmpty()) "${defList.map { it.overallRating }.average().roundToInt()}" else "--"
        RatingRowValues(
            ovr = ovr,
            off = off,
            def = def,
            bankLabel = "Cap Space",
            bankValue = "\$${maddenState.effectiveCapSpaceMillions}M"
        )
    } else {
        val recruits = cfbState.recruits
        val avgStar = if (recruits.isNotEmpty()) {
            String.format(Locale.US, "%.1f★", recruits.map { it.starRating }.average())
        } else "--"
        val commits = recruits.count { it.stage == RecruitStage.VERBAL_COMMIT || it.stage == RecruitStage.HARD_COMMIT }
        val nilTotalK = cfbState.nilValuations.sumOf { it.offeredNilThousands }
        val ptsLeft = cfbState.budgetSummary?.remainingPoints
        RatingRowValues(
            ovr = avgStar,
            off = "$commits Signed",
            def = "${cfbState.totalWeeklyHoursUsed}h",
            bankLabel = if (nilTotalK > 0) "NIL Offered" else "Dynasty Pts",
            bankValue = when {
                nilTotalK > 0 -> "\$${nilTotalK}K"
                ptsLeft != null -> "$ptsLeft Pts"
                else -> "--"
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ==================== 1. HERO TEAM BANNER CARD ====================
        val heroGradient = Brush.linearGradient(
            colors = listOf(
                accent.copy(alpha = 0.22f),
                SidelineCard,
                SidelineCardElevated
            )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(heroGradient)
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.clickable {
                            quickCrestPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        SidelineTradingCardAvatar(
                            imagePath = program?.teamLogoPath.orEmpty(),
                            monogramText = program?.teamName?.take(3)?.uppercase(Locale.US)
                                ?: if (activeGame == GameTitle.CFB_27) "CFB" else "NFL",
                            accentColor = accent,
                            size = 64.dp
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = if (program != null) {
                                buildString {
                                    append("${program.seasonYear} • Week ${program.weekNumber}")
                                    if (program.conferenceOrDivision.isNotBlank()) {
                                        append(" • ${program.conferenceOrDivision}")
                                    }
                                }
                            } else {
                                "${activeGame.fullTitle} • ${activeGame.modeLabel}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        Text(
                            text = program?.teamName ?: "Set Up Your Team",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (program != null) {
                                "Season Record: $recordLabel"
                            } else {
                                "Tap Edit Team or your logo to add your school or franchise"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudMutedText
                        )
                    }

                    OutlinedButton(
                        onClick = { showEditTeamSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = OledTrueBlack.copy(alpha = 0.55f),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (program == null) Icons.Default.Add else Icons.Default.Edit,
                            contentDescription = "Edit Team",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (program == null) "Set Up" else "Edit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // 4 Clean Dynasty Dashboard Stat Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroMetricBox(
                        label = if (activeGame == GameTitle.MADDEN_27) "Overall" else "Avg Class",
                        value = ovrDisplay,
                        valueColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricBox(
                        label = if (activeGame == GameTitle.MADDEN_27) "Offense" else "Commits",
                        value = offDisplay,
                        valueColor = CfbEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricBox(
                        label = if (activeGame == GameTitle.MADDEN_27) "Defense" else "Wk Hours",
                        value = defDisplay,
                        valueColor = MaddenElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricBox(
                        label = bankTitle,
                        value = bankDisplay,
                        valueColor = TacticalAmber,
                        modifier = Modifier.weight(1.15f)
                    )
                }
            }
        }

        // ==================== 2. WEEKLY MATCHUP & QUICK SCORE CARD ====================
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, SidelineCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeSession != null) {
                            "Active Matchup • Week ${program?.weekNumber ?: 1}"
                        } else {
                            "Week ${program?.weekNumber ?: 1} Matchup"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    if (activeSession != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(CfbEmerald.copy(alpha = 0.16f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "In Progress • Q${activeSession.quarter}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CfbEmerald
                            )
                        }
                    }
                }

                if (activeSession != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(OledTrueBlack)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = program?.teamName ?: "My Team",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "vs ${activeSession.opponentName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HudMutedText
                            )
                        }
                        Text(
                            text = "${activeSession.myScore} – ${activeSession.oppScore}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = accent
                        )
                    }
                } else {
                    Text(
                        text = "Finished a game or kicking off now? Log your final score in seconds or open the Live Game-Day Coach.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudMutedText
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showLogScoreSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Log Game Score",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenLiveCoach,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = SidelineCardElevated,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.SportsFootball,
                            contentDescription = null,
                            tint = TacticalAmber,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Live Coach",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // ==================== 3. SEASON SCHEDULE & RECENT RECAPS ====================
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, SidelineCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionHeaderRow(
                    title = "Season Schedule & Recaps",
                    actionLabel = "Full Schedule",
                    onAction = { onNavigateToTab(DynastyNavTab.GAMES) }
                )

                if (archivedGames.isEmpty()) {
                    Text(
                        text = "No games logged this season yet. Tap 'Log Game Score' above after each game to build your season scoreboard and recaps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudMutedText
                    )
                } else {
                    val totalPf = archivedGames.sumOf { it.myScore }
                    val totalPa = archivedGames.sumOf { it.oppScore }
                    val avgPf = (totalPf * 10.0 / archivedGames.size).roundToInt() / 10.0
                    val avgPa = (totalPa * 10.0 / archivedGames.size).roundToInt() / 10.0
                    val diff = totalPf - totalPa

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroMetricBox("Record", recordLabel, CfbEmerald, Modifier.weight(1f))
                        HeroMetricBox("Pts / Gm", "$avgPf", Color.White, Modifier.weight(1f))
                        HeroMetricBox("Allowed", "$avgPa", HudMutedText, Modifier.weight(1f))
                        HeroMetricBox(
                            "Diff",
                            if (diff >= 0) "+$diff" else "$diff",
                            if (diff >= 0) CfbEmerald else AlertCrimson,
                            Modifier.weight(1f)
                        )
                    }

                    archivedGames.takeLast(4).reversed().forEach { game ->
                        val won = game.myScore > game.oppScore
                        val lost = game.myScore < game.oppScore
                        val badgeColor = if (won) CfbEmerald else if (lost) AlertCrimson else TacticalAmber
                        val badgeChar = if (won) "W" else if (lost) "L" else "T"
                        val recapClean = game.completedRecapHeadline
                            .split("|")
                            .drop(1)
                            .joinToString(" • ")
                            .trim()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(OledTrueBlack)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(badgeColor.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = badgeChar,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = badgeColor
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Week ${game.sessionWeekNumber} vs ${game.opponentName}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        if (recapClean.isNotBlank()) {
                                            Text(
                                                text = recapClean,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = HudMutedText,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${game.myScore}–${game.oppScore}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // ==================== 4. ROSTER & SCOUTING SNAPSHOT ====================
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = { onNavigateToTab(DynastyNavTab.ROSTER) },
                shape = RoundedCornerShape(20.dp),
                color = SidelineCard,
                border = BorderStroke(1.dp, SidelineCardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Team Roster",
                        style = MaterialTheme.typography.labelMedium,
                        color = accent
                    )
                    Text(
                        text = if (activeGame == GameTitle.MADDEN_27) {
                            "${maddenState.contracts.size} Players"
                        } else {
                            "${cfbState.nilValuations.size} NIL Players"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Depth chart, contracts & 3-player compare",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudMutedText
                    )
                }
            }

            Surface(
                onClick = { onNavigateToTab(DynastyNavTab.SCOUTING) },
                shape = RoundedCornerShape(20.dp),
                color = SidelineCard,
                border = BorderStroke(1.dp, SidelineCardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (activeGame == GameTitle.CFB_27) "Recruiting" else "Draft & Trades",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalAmber
                    )
                    Text(
                        text = if (activeGame == GameTitle.CFB_27) {
                            "${cfbState.recruits.size} Targets"
                        } else {
                            "${maddenState.draftProspects.size} Prospects"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = if (activeGame == GameTitle.CFB_27) {
                            "5-stage board & budget planner"
                        } else {
                            "Draft board & 2-team trade calculator"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudMutedText
                    )
                }
            }
        }

        // ==================== 5. CAREER VAULT, STATS & SPREADSHEETS CARD ====================
        Surface(
            onClick = { onNavigateToTab(DynastyNavTab.VAULT) },
            shape = RoundedCornerShape(20.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, SidelineCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(TacticalAmber.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = TacticalAmber,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Dynasty Vault, Stats & Spreadsheets",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        val sum = careerState.summary
                        Text(
                            text = "${sum.totalCampaigns} Saves • ${sum.allTimeWins}-${sum.allTimeLosses} Career • ${sum.totalChampionships} Titles • ${sum.totalStatLinesLogged} Stat Cards",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudMutedText
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open Vault",
                    tint = HudMutedText
                )
            }
        }
    }

    // ==================== FAST 4-FIELD TEAM SETUP SHEET ====================
    if (showEditTeamSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var name by remember { mutableStateOf(program?.teamName.orEmpty()) }
        var conf by remember { mutableStateOf(program?.conferenceOrDivision.orEmpty()) }
        var year by remember { mutableStateOf((program?.seasonYear ?: 2027).toString()) }
        var week by remember { mutableStateOf((program?.weekNumber ?: 1).toString()) }
        var offPb by remember { mutableStateOf(program?.offensivePlaybook.orEmpty()) }
        var defPb by remember { mutableStateOf(program?.defensivePlaybook.orEmpty()) }
        var logoPath by remember { mutableStateOf(program?.teamLogoPath.orEmpty()) }

        val sheetLogoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    SidelineMediaStore.importPickerPhotoToInternalMedia(context, uri, "team_logo")?.let {
                        logoPath = it
                    }
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showEditTeamSheet = false },
            sheetState = sheetState,
            containerColor = SidelineSurfaceColor()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (program == null) "Set Up Your ${activeGame.shortLabel} Team" else "Edit Team Profile",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SidelineTradingCardAvatar(
                        imagePath = logoPath,
                        monogramText = name.ifBlank { activeGame.shortLabel }.take(3).uppercase(Locale.US),
                        accentColor = accent,
                        size = 58.dp
                    )
                    OutlinedButton(
                        onClick = {
                            sheetLogoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (logoPath.isBlank()) "Choose Team Logo Photo" else "Change Logo Photo")
                    }
                }

                SidelineTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = if (activeGame == GameTitle.CFB_27) "School Name (e.g. Ohio State)" else "Team Name (e.g. Philadelphia Eagles)"
                )
                SidelineTextField(
                    value = conf,
                    onValueChange = { conf = it },
                    label = if (activeGame == GameTitle.CFB_27) "Conference (e.g. Big Ten / SEC)" else "Division (e.g. NFC East)"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(
                        value = year,
                        onValueChange = { year = it },
                        label = "Season Year",
                        isNumeric = true,
                        modifier = Modifier.weight(1f)
                    )
                    SidelineTextField(
                        value = week,
                        onValueChange = { week = it },
                        label = "Current Week",
                        isNumeric = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(
                        value = offPb,
                        onValueChange = { offPb = it },
                        label = "Offense Scheme (optional)",
                        modifier = Modifier.weight(1f)
                    )
                    SidelineTextField(
                        value = defPb,
                        onValueChange = { defPb = it },
                        label = "Defense Scheme (optional)",
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        onSaveTeamProfile(
                            name,
                            conf,
                            year.toIntOrNull() ?: 2027,
                            week.toIntOrNull() ?: 1,
                            offPb,
                            defPb,
                            logoPath.ifBlank { null }
                        )
                        showEditTeamSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Team", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // ==================== FAST 4-SECOND LOG GAME SCORE SHEET ====================
    if (showLogScoreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var oppName by remember { mutableStateOf(activeSession?.opponentName.orEmpty()) }
        var myPts by remember { mutableStateOf(activeSession?.myScore?.toString().orEmpty()) }
        var oppPts by remember { mutableStateOf(activeSession?.oppScore?.toString().orEmpty()) }
        var recapNote by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { showLogScoreSheet = false },
            sheetState = sheetState,
            containerColor = SidelineSurfaceColor()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Log Week ${program?.weekNumber ?: 1} Game Result",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Automatically updates your Schedule, Season W–L Record, and Spreadsheets.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HudMutedText
                )
                SidelineTextField(
                    value = oppName,
                    onValueChange = { oppName = it },
                    label = "Opponent Team Name"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(
                        value = myPts,
                        onValueChange = { myPts = it },
                        label = "${program?.teamName ?: "My"} Score",
                        isNumeric = true,
                        modifier = Modifier.weight(1f)
                    )
                    SidelineTextField(
                        value = oppPts,
                        onValueChange = { oppPts = it },
                        label = "Opponent Score",
                        isNumeric = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                SidelineTextField(
                    value = recapNote,
                    onValueChange = { recapNote = it },
                    label = "Game Recap / Highlight Note (optional)"
                )
                Button(
                    onClick = {
                        onQuickLogGameScore(
                            oppName,
                            myPts.toIntOrNull() ?: 0,
                            oppPts.toIntOrNull() ?: 0,
                            recapNote
                        )
                        showLogScoreSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Game Result", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private data class RatingRowValues(
    val ovr: String,
    val off: String,
    val def: String,
    val bankLabel: String,
    val bankValue: String
)

@Composable
private fun SidelineSurfaceColor(): Color = MaterialTheme.colorScheme.surface

@Composable
internal fun HeroMetricBox(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(OledTrueBlack.copy(alpha = 0.65f))
            .border(1.dp, SidelineCardBorder.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = HudMutedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun SectionHeaderRow(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White
        )
        if (actionLabel != null && onAction != null) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
