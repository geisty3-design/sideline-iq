package com.sidelineiq.app.feature.scouting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.AlertCrimson
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.designsystem.VisualStatBar
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.domain.cfb27.DynastyAndRecruitingEngines
import com.sidelineiq.app.feature.cfb27.CfbDynastyUiState
import com.sidelineiq.app.feature.home.HeroMetricBox
import com.sidelineiq.app.feature.madden27.MaddenFranchiseUiState
import com.sidelineiq.app.feature.roster.EmptyRosterPrompt
import kotlin.math.abs

private val SCOUT_POSITIONS = listOf("QB", "RB", "WR", "TE", "OT", "IOL", "EDGE", "DT", "LB", "CB", "S", "ATH")
private val DRAFT_PICK_VALUES = mapOf(
    "Round 1 (Top 10)" to 1450,
    "Round 1 (Mid)" to 950,
    "Round 1 (Late)" to 640,
    "Round 2" to 380,
    "Round 3" to 195,
    "Round 4" to 95,
    "Round 5" to 45,
    "Round 6" to 22,
    "Round 7" to 10
)

/**
 * Tab 3 — Dynasty Dashboard Recruiting & Scouting Hub:
 * - CFB 27: Spacious 5-Stage Recruiting Board + Dynasty Points Budget Planner
 * - Madden 27: NFL Draft Big Board + Interactive 2-Team Trade Calculator + EA Companion Sync
 */
@Composable
fun ScoutingAndTradesScreen(
    contentPadding: PaddingValues,
    activeGame: GameTitle,
    cfbState: CfbDynastyUiState,
    maddenState: MaddenFranchiseUiState,
    onSelectStageFilter: (RecruitStage?) -> Unit,
    onAddRecruit: (String, String, Int, String, RecruitStage, Int, Int, Int, String, SchoolGrade, SchoolGrade, String, SchoolGrade, SchoolGrade, SchoolGrade, Int, String, Int) -> Unit,
    onStepRecruitStage: (CfbRecruitEntity, Int) -> Unit,
    onStepRecruitHours: (CfbRecruitEntity, Int) -> Unit,
    onToggleMaddenTag: (CfbRecruitEntity) -> Unit,
    onDeleteRecruit: (CfbRecruitEntity) -> Unit,
    onSaveDynastyBudget: (Int, Int, Int, Int, Int, Int, Int, Int, String) -> Unit,
    onStepBudgetBucket: (Int, Int) -> Unit,
    onAddDraftProspect: (String, String, String, String, Int, Int, Double, Int, String, String) -> Unit,
    onDeleteDraftProspect: (MaddenDraftProspectEntity) -> Unit,
    onImportCfbStorylines: () -> Unit,
    onSaveWebhookConfig: (String, String) -> Unit,
    onPullLiveWebhook: () -> Unit,
    onImportRawJson: (String) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    var cfbSubTab by rememberSaveable { mutableIntStateOf(0) }
    var maddenSubTab by rememberSaveable { mutableIntStateOf(0) }

    var showAddRecruitSheet by rememberSaveable { mutableStateOf(false) }
    var showBudgetSheet by rememberSaveable { mutableStateOf(false) }
    var showAddProspectSheet by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (activeGame == GameTitle.CFB_27) {
            DynastySegmentedPills(
                options = listOf("Recruiting Board", "Dynasty Budget"),
                selectedIndex = cfbSubTab,
                onSelect = { cfbSubTab = it }
            )

            if (cfbSubTab == 0) {
                val commits = cfbState.recruits.count {
                    it.stage == RecruitStage.VERBAL_COMMIT || it.stage == RecruitStage.HARD_COMMIT
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SidelineCard,
                    border = BorderStroke(1.dp, SidelineCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroMetricBox("Targets", "${cfbState.recruits.size}", Color.White, Modifier.weight(1f))
                            HeroMetricBox("Commits", "$commits", CfbEmerald, Modifier.weight(1f))
                            HeroMetricBox("Wk Hours", "${cfbState.totalWeeklyHoursUsed}", TacticalAmber, Modifier.weight(1f))
                            HeroMetricBox(
                                "Flip Watch",
                                "${cfbState.highFlipRiskRecruits.size}",
                                if (cfbState.highFlipRiskRecruits.isNotEmpty()) AlertCrimson else CfbEmerald,
                                Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = { showAddRecruitSheet = true },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Recruit to Board", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Stage Filter Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = cfbState.stageFilter == null
                    StagePill("All", allSelected) { onSelectStageFilter(null) }
                    RecruitStage.entries.forEach { stg ->
                        StagePill(stg.label, cfbState.stageFilter == stg) { onSelectStageFilter(stg) }
                    }
                }

                if (cfbState.recruits.isEmpty()) {
                    EmptyRosterPrompt(
                        title = "Your Recruiting Board Is Empty",
                        subtitle = "Tap 'Add Recruit to Board' above or 'Scan TV' in the top bar to snap your CFB 27 Recruiting Board."
                    )
                }

                cfbState.recruits.forEach { rec ->
                    val eval = DynastyAndRecruitingEngines.evaluateRecruitFunnel(
                        stage = rec.stage,
                        knownMotivatorCount = rec.knownMotivatorCount,
                        motivator1 = rec.motivatorGrade1,
                        motivator2 = rec.motivatorGrade2,
                        motivator3 = rec.motivatorGrade3,
                        myDealbreakerGrade = rec.myDealbreakerGrade,
                        requiredDealbreakerGrade = rec.requiredDealbreakerGrade,
                        pipelineTier = rec.pipelineTier,
                        leadMarginPoints = rec.leadMarginPoints,
                        rivalSchool = rec.rivalSchoolName
                    )
                    val cardAccent = when {
                        eval.isDealbreakerViolated || rec.flipRiskLevel == FlipRiskLevel.HIGH_FLIP_ALERT -> AlertCrimson
                        rec.flipRiskLevel == FlipRiskLevel.WATCH -> TacticalAmber
                        else -> CfbEmerald
                    }
                    val starsText = "★".repeat(rec.starRating.coerceIn(1, 5))
                    val stageFrac = (RecruitStage.entries.indexOf(rec.stage) + 1) / RecruitStage.entries.size.toFloat()

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, cardAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SidelineTradingCardAvatar(
                                    imagePath = "",
                                    monogramText = rec.position,
                                    accentColor = cardAccent,
                                    size = 48.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(rec.fullName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                        Text(starsText, style = MaterialTheme.typography.labelLarge, color = TacticalAmber)
                                    }
                                    Text(
                                        text = "Pipeline Tier ${rec.pipelineTier} • vs ${rec.rivalSchoolName} (+${rec.leadMarginPoints} pts)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HudMutedText
                                    )
                                }
                                IconButton(onClick = { onDeleteRecruit(rec) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = HudMutedText)
                                }
                            }

                            VisualStatBar(
                                label = "${rec.stage.label} • ${eval.recommendedAction.label}",
                                valueLabel = "${rec.weeklyHoursAllocated} / ${rec.maxHoursCap} hrs",
                                fraction = stageFrac,
                                barColor = cardAccent
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onStepRecruitHours(rec, -10) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("−10h") }
                                OutlinedButton(
                                    onClick = { onStepRecruitHours(rec, 10) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("+10h") }
                                Button(
                                    onClick = { onStepRecruitStage(rec, 1) },
                                    modifier = Modifier.weight(1.3f),
                                    shape = RoundedCornerShape(10.dp)
                                ) { Text("Next Stage") }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(OledTrueBlack)
                                    .clickable { onToggleMaddenTag(rec) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Link to Madden 27 Future Draft Class",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HudMutedText
                                )
                                Text(
                                    text = if (rec.exportToMaddenDraftStoryline != null) "Linked ✓" else "Tap to Link",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rec.exportToMaddenDraftStoryline != null) MaddenElectricBlue else Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                // ==================== CFB DYNASTY BUDGET PLANNER ====================
                val b = cfbState.budget
                val sum = cfbState.budgetSummary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SidelineCard,
                    border = BorderStroke(1.dp, SidelineCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = if (b != null && sum != null) {
                                "${b.seasonYear} Budget • ${sum.allocatedPoints} / ${b.totalDynastyPoints} Pts Used (${sum.remainingPoints} Left)"
                            } else {
                                "Set Up Your Seasonal Dynasty Points Budget"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = { showBudgetSheet = true },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (b == null) "Create Dynasty Budget" else "Edit Total Budget", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (b != null) {
                    val buckets = listOf(
                        Triple(0, "Coaching Staff & Coordinator Buffs", b.coordinatorStaffPts + b.supportStaffBuffPts),
                        Triple(1, "Facilities & Equipment Tiers", b.facilitiesTierPts + b.equipmentTierPts),
                        Triple(2, "Recruiting & Portal NIL Pool", b.recruitingNilPts),
                        Triple(3, "Roster Retention NIL Pool", b.rosterRetentionNilPts)
                    )
                    buckets.forEach { (idx, label, pts) ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.dp, SidelineCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                VisualStatBar(
                                    label = label,
                                    valueLabel = "$pts pts",
                                    fraction = (pts.toFloat() / b.totalDynastyPoints.coerceAtLeast(1).toFloat()).coerceIn(0.05f, 1f),
                                    barColor = CfbEmerald
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { onStepBudgetBucket(idx, -20) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("−20 Pts") }
                                    Button(
                                        onClick = { onStepBudgetBucket(idx, 20) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("+20 Pts") }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // ==================== MADDEN 27: DRAFT BOARD | TRADE CALCULATOR | COMPANION SYNC ====================
            DynastySegmentedPills(
                options = listOf("Draft Board", "Trade Machine", "EA Sync"),
                selectedIndex = maddenSubTab,
                onSelect = { maddenSubTab = it }
            )

            when (maddenSubTab) {
                0 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showAddProspectSheet = true },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add Prospect", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onImportCfbStorylines,
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CfbEmerald)
                        ) {
                            Text("Import CFB Alumni", color = CfbEmerald)
                        }
                    }

                    if (maddenState.draftProspects.isEmpty()) {
                        EmptyRosterPrompt(
                            title = "Your Draft Board Is Empty",
                            subtitle = "Add prospects manually or import players you linked from your CFB 27 Dynasty Recruiting Board."
                        )
                    }

                    maddenState.draftProspects.forEach { p ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SidelineCard,
                            border = BorderStroke(
                                1.dp,
                                if (p.linkedCfbRecruitId != null) CfbEmerald else SidelineCardBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SidelineTradingCardAvatar(
                                    imagePath = "",
                                    monogramText = p.scoutingLetterGrade.take(2),
                                    accentColor = if (p.linkedCfbRecruitId != null) CfbEmerald else MaddenElectricBlue,
                                    size = 48.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "#${p.customBoardRank} ${p.fullName} (${p.position})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${p.college} • Proj Round ${p.projectedRound} • ${p.fortyYardDashSeconds}s 40-Yd",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = HudMutedText
                                    )
                                    if (!p.cfbStorylineNotes.isNullOrBlank()) {
                                        Text(
                                            text = p.cfbStorylineNotes,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CfbEmerald
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteDraftProspect(p) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = HudMutedText)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // ==================== DYNASTY DASHBOARD 2-TEAM TRADE MACHINE ====================
                    MaddenTradeMachineSection(maddenState = maddenState)
                }

                2 -> {
                    var webhookUrl by rememberSaveable { mutableStateOf(maddenState.webhookCursor?.firebaseWebhookUrl.orEmpty()) }
                    var leagueId by rememberSaveable { mutableStateOf(maddenState.webhookCursor?.franchiseLeagueId.orEmpty()) }
                    var pastedJson by rememberSaveable { mutableStateOf("") }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Madden 27 Companion App Sync", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text(
                                text = maddenState.webhookCursor?.syncStatusMessage
                                    ?: "Connect a Companion webhook URL or paste a Madden roster JSON export to auto-import your 53-man roster.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HudMutedText
                            )
                            SidelineTextField(value = webhookUrl, onValueChange = { webhookUrl = it }, label = "Companion Webhook URL")
                            SidelineTextField(value = leagueId, onValueChange = { leagueId = it }, label = "Franchise League ID")
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onSaveWebhookConfig(webhookUrl, leagueId) },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Save URL") }
                                Button(
                                    onClick = onPullLiveWebhook,
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Sync Roster", fontWeight = FontWeight.Bold) }
                            }
                            SidelineTextField(value = pastedJson, onValueChange = { pastedJson = it }, label = "Or Paste Companion Roster JSON")
                            if (pastedJson.isNotBlank()) {
                                Button(
                                    onClick = {
                                        onImportRawJson(pastedJson)
                                        pastedJson = ""
                                    },
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Import Pasted JSON") }
                            }
                        }
                    }
                }
            }
        }
    }

    // ==================== EASY ADD RECRUIT SHEET ====================
    if (showAddRecruitSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var name by remember { mutableStateOf("") }
        var pos by remember { mutableStateOf("QB") }
        var stars by remember { mutableIntStateOf(4) }
        var hours by remember { mutableStateOf("50") }
        var pipeTier by remember { mutableStateOf("4") }
        var rival by remember { mutableStateOf("") }
        var leadPts by remember { mutableStateOf("180") }

        ModalBottomSheet(
            onDismissRequest = { showAddRecruitSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Add Recruit", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                SidelineTextField(value = name, onValueChange = { name = it }, label = "Prospect Name")

                Text("Star Rating", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (5 downTo 2).forEach { s ->
                        val selected = stars == s
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) TacticalAmber else SidelineCard)
                                .clickable { stars = s }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${s}★",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.Black else Color.White
                            )
                        }
                    }
                }

                Text("Position", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SCOUT_POSITIONS.forEach { p ->
                        val selected = pos == p
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) CfbEmerald else SidelineCard)
                                .clickable { pos = p }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = p,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color(0xFF031B12) else Color.White
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(value = hours, onValueChange = { hours = it }, label = "Weekly Hours", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = pipeTier, onValueChange = { pipeTier = it }, label = "Pipeline (1–5)", isNumeric = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(value = rival, onValueChange = { rival = it }, label = "Top Rival School", modifier = Modifier.weight(1.3f))
                    SidelineTextField(value = leadPts, onValueChange = { leadPts = it }, label = "Lead Margin", isNumeric = true, modifier = Modifier.weight(1f))
                }

                Button(
                    onClick = {
                        onAddRecruit(
                            name.ifBlank { "Recruit Target" },
                            pos,
                            stars,
                            "Balanced",
                            RecruitStage.TOP_5,
                            hours.toIntOrNull() ?: 50,
                            if (stars == 5) 65 else 50,
                            (pipeTier.toIntOrNull() ?: 3).coerceIn(0, 5),
                            "Playing Time",
                            SchoolGrade.A_MINUS,
                            SchoolGrade.B,
                            "Primary Pitch",
                            SchoolGrade.A,
                            SchoolGrade.A_MINUS,
                            SchoolGrade.B_PLUS,
                            3,
                            rival.ifBlank { "Rival" },
                            leadPts.toIntOrNull() ?: 150
                        )
                        showAddRecruitSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Recruit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showBudgetSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val b = cfbState.budget
        var yr by remember { mutableStateOf((b?.seasonYear ?: 2027).toString()) }
        var tot by remember { mutableStateOf((b?.totalDynastyPoints ?: 1000).toString()) }
        var staff by remember { mutableStateOf((b?.coordinatorStaffPts ?: 250).toString()) }
        var fac by remember { mutableStateOf((b?.facilitiesTierPts ?: 250).toString()) }
        var recNil by remember { mutableStateOf((b?.recruitingNilPts ?: 250).toString()) }
        var retNil by remember { mutableStateOf((b?.rosterRetentionNilPts ?: 250).toString()) }

        ModalBottomSheet(
            onDismissRequest = { showBudgetSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Dynasty Points Budget", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(value = yr, onValueChange = { yr = it }, label = "Season Year", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = tot, onValueChange = { tot = it }, label = "Total Points", isNumeric = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(value = staff, onValueChange = { staff = it }, label = "Staff Pts", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = fac, onValueChange = { fac = it }, label = "Facilities Pts", isNumeric = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(value = recNil, onValueChange = { recNil = it }, label = "Recruit NIL Pts", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = retNil, onValueChange = { retNil = it }, label = "Retention NIL Pts", isNumeric = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onSaveDynastyBudget(
                            yr.toIntOrNull() ?: 2027,
                            tot.toIntOrNull() ?: 1000,
                            staff.toIntOrNull() ?: 250,
                            0,
                            fac.toIntOrNull() ?: 250,
                            0,
                            recNil.toIntOrNull() ?: 250,
                            retNil.toIntOrNull() ?: 250,
                            ""
                        )
                        showBudgetSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save Budget", fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (showAddProspectSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var name by remember { mutableStateOf("") }
        var school by remember { mutableStateOf("") }
        var pos by remember { mutableStateOf("QB") }
        var round by remember { mutableStateOf("1") }
        var forty by remember { mutableStateOf("4.45") }
        var grade by remember { mutableStateOf("A") }
        var notes by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { showAddProspectSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add Draft Prospect", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                SidelineTextField(value = name, onValueChange = { name = it }, label = "Prospect Name")
                SidelineTextField(value = school, onValueChange = { school = it }, label = "College")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(value = pos, onValueChange = { pos = it }, label = "Position", modifier = Modifier.weight(1f))
                    SidelineTextField(value = round, onValueChange = { round = it }, label = "Proj Round (1–7)", isNumeric = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SidelineTextField(value = forty, onValueChange = { forty = it }, label = "40-Yd Dash", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = grade, onValueChange = { grade = it }, label = "Grade (A / B+)", modifier = Modifier.weight(1f))
                }
                SidelineTextField(value = notes, onValueChange = { notes = it }, label = "Scouting Notes (optional)")
                Button(
                    onClick = {
                        onAddDraftProspect(
                            name.ifBlank { "Draft Prospect" },
                            school.ifBlank { "College" },
                            pos.uppercase(),
                            "Balanced",
                            (round.toIntOrNull() ?: 1).coerceIn(1, 7),
                            maddenState.draftProspects.size + 1,
                            forty.toDoubleOrNull() ?: 4.50,
                            88,
                            grade.ifBlank { "A-" },
                            notes
                        )
                        showAddProspectSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Save Prospect", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun StagePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CfbEmerald else SidelineCard)
            .border(1.dp, if (selected) CfbEmerald else SidelineCardBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color(0xFF031B12) else Color.White
        )
    }
}

/**
 * Dynasty Dashboard Signature 2-Team Trade Calculator:
 * Add players & draft picks to Your Package vs. Partner Package and check live Trade Balance!
 */
@Composable
private fun MaddenTradeMachineSection(maddenState: MaddenFranchiseUiState) {
    val myAssets = remember { mutableStateListOf<Pair<String, Int>>() }
    val theirAssets = remember { mutableStateListOf<Pair<String, Int>>() }

    val myTotal = myAssets.sumOf { it.second }
    val theirTotal = theirAssets.sumOf { it.second }
    val delta = theirTotal - myTotal
    val verdict = when {
        myAssets.isEmpty() && theirAssets.isEmpty() -> "Add players or draft picks below to evaluate a trade"
        abs(delta) <= 140 -> "Fair, Balanced Trade (${if (delta >= 0) "+$delta" else "$delta"} pts)"
        delta > 140 -> "Great Value for Your Team (+$delta pts)"
        else -> "Overpay Warning (${delta} pts)"
    }
    val verdictColor = when {
        myAssets.isEmpty() && theirAssets.isEmpty() -> HudMutedText
        delta >= -140 -> CfbEmerald
        else -> TacticalAmber
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SidelineCard,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("2-Team Trade Machine", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text(verdict, style = MaterialTheme.typography.titleMedium, color = verdictColor)

            val totalSum = (myTotal + theirTotal).coerceAtLeast(1)
            VisualStatBar(
                label = "You Send ($myTotal pts)",
                valueLabel = "You Receive ($theirTotal pts)",
                fraction = (theirTotal.toFloat() / totalSum.toFloat()).coerceIn(0.1f, 0.9f),
                barColor = verdictColor
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TradeColumnCard(
                    title = "You Send",
                    assets = myAssets,
                    onRemove = { idx -> myAssets.removeAt(idx) },
                    modifier = Modifier.weight(1f)
                )
                TradeColumnCard(
                    title = "You Receive",
                    assets = theirAssets,
                    onRemove = { idx -> theirAssets.removeAt(idx) },
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Tap a Draft Pick to Add:", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DRAFT_PICK_VALUES.forEach { (pickLabel, pts) ->
                    OutlinedButton(
                        onClick = { if (myAssets.size < 5) myAssets.add(pickLabel to pts) },
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("+ Send $pickLabel", style = MaterialTheme.typography.labelSmall) }
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DRAFT_PICK_VALUES.forEach { (pickLabel, pts) ->
                    OutlinedButton(
                        onClick = { if (theirAssets.size < 5) theirAssets.add(pickLabel to pts) },
                        shape = RoundedCornerShape(10.dp)
                    ) { Text("+ Get $pickLabel", style = MaterialTheme.typography.labelSmall, color = CfbEmerald) }
                }
            }

            if (maddenState.contracts.isNotEmpty()) {
                Text("Or Add From Your Roster:", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    maddenState.contracts.forEach { c ->
                        val playerVal = ((c.overallRating - 65).coerceAtLeast(5) * 28) - ((c.age - 25).coerceAtLeast(0) * 35)
                        OutlinedButton(
                            onClick = {
                                if (myAssets.size < 5) {
                                    myAssets.add("${c.position} ${c.fullName} (${c.overallRating})" to playerVal.coerceAtLeast(25))
                                }
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("+ ${c.fullName} (${c.overallRating})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (myAssets.isNotEmpty() || theirAssets.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        myAssets.clear()
                        theirAssets.clear()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Reset Trade") }
            }
        }
    }
}

@Composable
private fun TradeColumnCard(
    title: String,
    assets: List<Pair<String, Int>>,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(OledTrueBlack)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = Color.White)
        if (assets.isEmpty()) {
            Text("Empty", style = MaterialTheme.typography.bodyMedium, color = HudMutedText)
        } else {
            assets.forEachIndexed { index, (label, pts) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(SidelineCard)
                        .clickable { onRemove(index) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$label ($pts)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Text("×", color = AlertCrimson, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
