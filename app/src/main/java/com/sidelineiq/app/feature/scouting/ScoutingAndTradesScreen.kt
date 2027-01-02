package com.sidelineiq.app.feature.scouting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.DynastyEmptyStateCard
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.LocalSportsPalette
import com.sidelineiq.app.core.designsystem.SportsCard
import com.sidelineiq.app.core.designsystem.SportsTextField
import com.sidelineiq.app.core.designsystem.TeamCrestBadge
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.core.model.TeamCatalog
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.feature.cfb27.CfbDynastyUiState
import com.sidelineiq.app.feature.madden27.MaddenFranchiseUiState
import kotlin.math.abs

private val SCOUT_POSITIONS = listOf("QB", "RB", "WR", "TE", "OT", "IOL", "EDGE", "DT", "LB", "CB", "S", "ATH")
private val DRAFT_PICK_VALUES = mapOf(
    "R1 (Top 10)" to 1450,
    "R1 (Mid)" to 950,
    "R1 (Late)" to 640,
    "Round 2" to 380,
    "Round 3" to 195,
    "Round 4" to 95,
    "Round 5" to 45,
    "Round 6" to 22,
    "Round 7" to 10
)

/**
 * Tab 4 — Clean Apple Sports / Sleeper Recruiting & NFL Draft Hub:
 * - CFB 27: 5-Stage Recruiting Board + Program Points Budget
 * - Madden 27: NFL Draft Board (with real College team crests!) + 2-Team Trade Calculator + EA Sync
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
    val palette = LocalSportsPalette.current
    var cfbSubTab by rememberSaveable { mutableIntStateOf(0) }
    var maddenSubTab by rememberSaveable { mutableIntStateOf(0) }

    var showAddRecruitSheet by rememberSaveable { mutableStateOf(false) }
    var showBudgetSheet by rememberSaveable { mutableStateOf(false) }
    var showAddProspectSheet by rememberSaveable { mutableStateOf(false) }

    val sendSideItems = remember { mutableStateListOf<Pair<String, Int>>() }
    val receiveSideItems = remember { mutableStateListOf<Pair<String, Int>>() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (activeGame == GameTitle.CFB_27) {
            item {
                DynastySegmentedPills(
                    options = listOf("Recruiting (${cfbState.recruits.size})", "Program Budget"),
                    selectedIndex = cfbSubTab,
                    onSelect = { cfbSubTab = it }
                )
            }

            if (cfbSubTab == 0) {
                val commits = cfbState.recruits.count {
                    it.stage == RecruitStage.VERBAL_COMMIT || it.stage == RecruitStage.HARD_COMMIT
                }
                item {
                    SportsCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Recruiting Board",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "$commits Commits • ${cfbState.totalWeeklyHoursUsed} Weekly Hours",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                            }
                            Button(
                                onClick = { showAddRecruitSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.teamAccent,
                                    contentColor = palette.onTeamAccent
                                )
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Recruit", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val stages: List<Pair<String, RecruitStage?>> = listOf(
                            "All" to null,
                            "Open" to RecruitStage.OPEN,
                            "Top 5" to RecruitStage.TOP_5,
                            "Top 3" to RecruitStage.TOP_3,
                            "Verbal" to RecruitStage.VERBAL_COMMIT,
                            "Signed" to RecruitStage.HARD_COMMIT
                        )
                        stages.forEach { (label, st) ->
                            FilterChip(
                                selected = cfbState.stageFilter == st,
                                onClick = { onSelectStageFilter(st) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.teamAccent.copy(alpha = 0.15f),
                                    selectedLabelColor = palette.teamAccent
                                )
                            )
                        }
                    }
                }

                val visibleRecruits = cfbState.recruits.filter {
                    cfbState.stageFilter == null || it.stage == cfbState.stageFilter
                }
                if (visibleRecruits.isEmpty()) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Build Your Recruiting Class",
                            subtitle = "Track 3-star, 4-star, and 5-star targets, weekly hours, stage progress, and graduating NFL Draft storylines.",
                            ctaLabel = "+ Add First Recruit",
                            onCtaClick = { showAddRecruitSheet = true }
                        )
                    }
                } else {
                    items(visibleRecruits, key = { it.id }) { r ->
                        CleanRecruitCard(
                            recruit = r,
                            onStepHours = { delta -> onStepRecruitHours(r, delta) },
                            onAdvanceStage = { onStepRecruitStage(r, 1) },
                            onStepBackStage = { onStepRecruitStage(r, -1) },
                            onToggleDraftLink = { onToggleMaddenTag(r) },
                            onDelete = { onDeleteRecruit(r) }
                        )
                    }
                }
            } else {
                // CFB Program Budget
                val b = cfbState.budget
                if (b == null) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Program Points Planner",
                            subtitle = "Allocate your seasonal Dynasty Points across Coordinators, Staff, Facilities, Recruiting, and Retention.",
                            ctaLabel = "Set Up Points Budget",
                            onCtaClick = { showBudgetSheet = true }
                        )
                    }
                } else {
                    val sum = cfbState.budgetSummary
                    item {
                        SportsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${b.seasonYear} Program Budget",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${sum?.allocatedPoints ?: 0} / ${b.totalDynastyPoints} Points Allocated (${sum?.remainingPoints ?: 0} Left)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { showBudgetSheet = true },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.hairline)
                                    ) {
                                        Text("Edit Pool", color = palette.textPrimary)
                                    }
                                }
                                HorizontalDivider(color = palette.hairline)
                                val buckets = listOf(
                                    Triple(0, "Coordinators", b.coordinatorStaffPts),
                                    Triple(1, "Support Staff", b.supportStaffBuffPts),
                                    Triple(2, "Facilities", b.facilitiesTierPts),
                                    Triple(3, "Equipment", b.equipmentTierPts),
                                    Triple(4, "Recruiting", b.recruitingNilPts),
                                    Triple(5, "Retention", b.rosterRetentionNilPts)
                                )
                                buckets.forEach { (idx, title, pts) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { onStepBudgetBucket(idx, -50) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, palette.hairline)
                                            ) { Text("-50", color = palette.textPrimary) }
                                            Text(
                                                text = "$pts",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.teamAccent
                                            )
                                            OutlinedButton(
                                                onClick = { onStepBudgetBucket(idx, 50) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, palette.hairline)
                                            ) { Text("+50", color = palette.textPrimary) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // =========================================================================
            // MADDEN NFL 27: DRAFT BOARD | TRADE CALCULATOR | EA SYNC
            // =========================================================================
            item {
                DynastySegmentedPills(
                    options = listOf("Draft (${maddenState.draftProspects.size})", "Trade Machine", "EA Sync"),
                    selectedIndex = maddenSubTab,
                    onSelect = { maddenSubTab = it }
                )
            }

            when (maddenSubTab) {
                0 -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showAddProspectSheet = true },
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.teamAccent,
                                    contentColor = palette.onTeamAccent
                                )
                            ) {
                                Text("+ Add Prospect", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onImportCfbStorylines,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, palette.hairline)
                            ) {
                                Text("Import CFB Alumni", color = palette.textPrimary)
                            }
                        }
                    }

                    maddenState.lastActionBanner?.let { msg ->
                        item {
                            SportsCard(contentPadding = 12.dp) {
                                Text(msg, style = MaterialTheme.typography.bodySmall, color = palette.teamAccent)
                            }
                        }
                    }

                    if (maddenState.draftProspects.isEmpty()) {
                        item {
                            DynastyEmptyStateCard(
                                title = "Your NFL Draft Big Board",
                                subtitle = "Scout prospects with real college team crests, 40-yard times, projected rounds, and imported CFB 27 alumni.",
                                ctaLabel = "+ Add Draft Prospect",
                                onCtaClick = { showAddProspectSheet = true }
                            )
                        }
                    } else {
                        items(maddenState.draftProspects, key = { it.id }) { p ->
                            val collegePreset = TeamCatalog.resolveTeam(p.college, GameTitle.CFB_27)
                            SportsCard(contentPadding = 14.dp) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TeamCrestBadge(teamPreset = collegePreset, size = 44.dp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "#${p.customBoardRank} ${p.fullName}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "${p.position} • ${collegePreset.name} • Proj Rd ${p.projectedRound} • ${p.fortyYardDashSeconds}s 40",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                        p.cfbStorylineNotes?.takeIf { it.isNotBlank() }?.let { note ->
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.teamAccent
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.teamAccent.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = p.scoutingLetterGrade,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = palette.teamAccent,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    IconButton(onClick = { onDeleteDraftProspect(p) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = palette.textSecondary)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        val sendPts = sendSideItems.sumOf { it.second }
                        val recvPts = receiveSideItems.sumOf { it.second }
                        val diff = recvPts - sendPts
                        val verdict = when {
                            sendPts == 0 && recvPts == 0 -> "Tap picks or players below to evaluate a trade"
                            abs(diff) <= 120 -> "Fair & Balanced Trade"
                            diff > 120 -> "Favors Your Team (+$diff pts)"
                            else -> "Overpay Warning ($diff pts)"
                        }
                        val verdictColor = when {
                            sendPts == 0 && recvPts == 0 -> palette.textSecondary
                            abs(diff) <= 120 || diff > 120 -> palette.winGreen
                            else -> palette.lossRed
                        }

                        SportsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "2-Team Trade Evaluator",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    if (sendSideItems.isNotEmpty() || receiveSideItems.isNotEmpty()) {
                                        TextButton(onClick = {
                                            sendSideItems.clear()
                                            receiveSideItems.clear()
                                        }) {
                                            Text("Clear", color = palette.textSecondary)
                                        }
                                    }
                                }

                                Text(
                                    text = verdict,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = verdictColor
                                )

                                val total = (sendPts + recvPts).coerceAtLeast(1)
                                val recvRatio = (recvPts.toFloat() / total.toFloat()).coerceIn(0.08f, 0.92f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(palette.surfaceMuted)
                                ) {
                                    if (sendPts > 0 || recvPts > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(recvRatio)
                                                .fillMaxHeight()
                                                .background(verdictColor)
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TradeColumnBox(
                                        title = "You Send ($sendPts)",
                                        items = sendSideItems,
                                        onRemoveAt = { sendSideItems.removeAt(it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    TradeColumnBox(
                                        title = "You Receive ($recvPts)",
                                        items = receiveSideItems,
                                        onRemoveAt = { receiveSideItems.removeAt(it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider(color = palette.hairline)
                                Text("Add Draft Picks", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DRAFT_PICK_VALUES.forEach { (lbl, pts) ->
                                        OutlinedButton(
                                            onClick = { sendSideItems.add(lbl to pts) },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.hairline),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("Send $lbl", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                                        }
                                        OutlinedButton(
                                            onClick = { receiveSideItems.add(lbl to pts) },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, palette.hairline),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("Get $lbl", style = MaterialTheme.typography.labelSmall, color = palette.teamAccent)
                                        }
                                    }
                                }

                                if (maddenState.contracts.isNotEmpty()) {
                                    Text("Add Roster Players", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        maddenState.contracts.forEach { c ->
                                            val valPts = ((c.overallRating - 65).coerceAtLeast(1) * 28 - (c.age - 24).coerceAtLeast(0) * 18)
                                                .coerceAtLeast(25)
                                            FilterChip(
                                                selected = false,
                                                onClick = { sendSideItems.add("${c.fullName} (${c.overallRating})" to valPts) },
                                                label = { Text("Send ${c.fullName}") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        var webhookUrl by rememberSaveable { mutableStateOf(maddenState.webhookCursor?.firebaseWebhookUrl.orEmpty()) }
                        var pastedJson by rememberSaveable { mutableStateOf("") }
                        SportsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = "Madden Companion Data Import",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Sync roster & contracts from a Madden 27 Companion webhook URL or paste a raw JSON export.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )
                                SportsTextField(
                                    value = webhookUrl,
                                    onValueChange = { webhookUrl = it },
                                    label = "Webhook URL (Optional)"
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onSaveWebhookConfig(webhookUrl, "") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, palette.hairline)
                                    ) { Text("Save URL", color = palette.textPrimary) }
                                    Button(
                                        onClick = onPullLiveWebhook,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.teamAccent,
                                            contentColor = palette.onTeamAccent
                                        )
                                    ) { Text("Pull Roster", fontWeight = FontWeight.Bold) }
                                }
                                HorizontalDivider(color = palette.hairline)
                                SportsTextField(
                                    value = pastedJson,
                                    onValueChange = { pastedJson = it },
                                    label = "Or paste raw Madden roster JSON"
                                )
                                if (pastedJson.isNotBlank()) {
                                    Button(
                                        onClick = {
                                            onImportRawJson(pastedJson)
                                            pastedJson = ""
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.teamAccent,
                                            contentColor = palette.onTeamAccent
                                        )
                                    ) {
                                        Text("Import JSON", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRecruitSheet) {
        SimpleAddRecruitSheet(
            onDismiss = { showAddRecruitSheet = false },
            onSave = { name, pos, stars, stage, hours, rival ->
                onAddRecruit(
                    name,
                    pos,
                    stars,
                    "Balanced",
                    stage,
                    hours,
                    65,
                    3,
                    "Playing Time",
                    SchoolGrade.A,
                    SchoolGrade.B,
                    "Program Tradition",
                    SchoolGrade.A,
                    SchoolGrade.A_MINUS,
                    SchoolGrade.B_PLUS,
                    3,
                    rival,
                    120
                )
                showAddRecruitSheet = false
            }
        )
    }

    if (showBudgetSheet) {
        SimpleDynastyBudgetSheet(
            currentTotal = cfbState.budget?.totalDynastyPoints ?: 1000,
            onDismiss = { showBudgetSheet = false },
            onSave = { total ->
                val b = cfbState.budget
                onSaveDynastyBudget(
                    2027,
                    total,
                    b?.coordinatorStaffPts ?: 200,
                    b?.supportStaffBuffPts ?: 100,
                    b?.facilitiesTierPts ?: 150,
                    b?.equipmentTierPts ?: 100,
                    b?.recruitingNilPts ?: 250,
                    b?.rosterRetentionNilPts ?: 200,
                    ""
                )
                showBudgetSheet = false
            }
        )
    }

    if (showAddProspectSheet) {
        SimpleAddDraftProspectSheet(
            nextRank = maddenState.draftProspects.size + 1,
            onDismiss = { showAddProspectSheet = false },
            onSave = { name, college, pos, round, forty, grade ->
                onAddDraftProspect(
                    name,
                    college,
                    pos,
                    "Playmaker",
                    round,
                    maddenState.draftProspects.size + 1,
                    forty,
                    85,
                    grade,
                    ""
                )
                showAddProspectSheet = false
            }
        )
    }
}

@Composable
private fun CleanRecruitCard(
    recruit: CfbRecruitEntity,
    onStepHours: (Int) -> Unit,
    onAdvanceStage: () -> Unit,
    onStepBackStage: () -> Unit,
    onToggleDraftLink: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalSportsPalette.current
    val stars = "★".repeat(recruit.starRating.coerceIn(1, 5))
    val isCommitted = recruit.stage == RecruitStage.VERBAL_COMMIT || recruit.stage == RecruitStage.HARD_COMMIT

    SportsCard(contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = recruit.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = stars,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.goldStar
                        )
                    }
                    Text(
                        text = buildString {
                            append("${recruit.position} • ${recruit.stage.label}")
                            if (recruit.rivalSchoolName.isNotBlank()) append(" • vs ${recruit.rivalSchoolName}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isCommitted) palette.winGreen else palette.textSecondary
                    )
                    if (recruit.flipRiskLevel == FlipRiskLevel.HIGH_FLIP_ALERT) {
                        Text(
                            text = "Flip Risk Warning — keep hours on this verbal commit",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.lossRed
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = palette.textSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onStepHours(-10) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.hairline),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) { Text("-10h", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary) }
                    Text(
                        text = "${recruit.weeklyHoursAllocated}h",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.teamAccent
                    )
                    OutlinedButton(
                        onClick = { onStepHours(10) },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, palette.hairline),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) { Text("+10h", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary) }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onToggleDraftLink) {
                        Text(
                            text = if (recruit.exportToMaddenDraftStoryline != null) "NFL Linked ✓" else "+ NFL Link",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (recruit.exportToMaddenDraftStoryline != null) palette.winGreen else palette.textSecondary
                        )
                    }
                    if (recruit.stage != RecruitStage.OPEN) {
                        OutlinedButton(
                            onClick = onStepBackStage,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, palette.hairline),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) { Text("Back", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary) }
                    }
                    if (recruit.stage != RecruitStage.HARD_COMMIT) {
                        Surface(
                            onClick = onAdvanceStage,
                            shape = RoundedCornerShape(8.dp),
                            color = palette.teamAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (recruit.stage == RecruitStage.TOP_3) "Commit!" else "Next Stage",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.teamAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TradeColumnBox(
    title: String,
    items: List<Pair<String, Int>>,
    onRemoveAt: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceMuted,
        border = BorderStroke(1.dp, palette.hairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            if (items.isEmpty()) {
                Text("Empty", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
            } else {
                items.forEachIndexed { index, (name, _) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onRemoveAt(index) },
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("✕", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleAddRecruitSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, RecruitStage, Int, String) -> Unit
) {
    val palette = LocalSportsPalette.current
    var name by rememberSaveable { mutableStateOf("") }
    var pos by rememberSaveable { mutableStateOf("QB") }
    var stars by rememberSaveable { mutableIntStateOf(4) }
    var stage by rememberSaveable { mutableStateOf(RecruitStage.TOP_5) }
    var hours by rememberSaveable { mutableStateOf("50") }
    var rival by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add Recruit", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SCOUT_POSITIONS.forEach { p ->
                    FilterChip(selected = pos == p, onClick = { pos = p }, label = { Text(p) })
                }
            }
            SportsTextField(value = name, onValueChange = { name = it }, label = "Prospect Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (3..5).forEach { s ->
                    FilterChip(
                        selected = stars == s,
                        onClick = { stars = s },
                        label = { Text("$s ★") }
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecruitStage.entries.forEach { st ->
                    FilterChip(selected = stage == st, onClick = { stage = st }, label = { Text(st.label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(value = hours, onValueChange = { hours = it }, label = "Weekly Hours", isNumeric = true, modifier = Modifier.weight(1f))
                SportsTextField(value = rival, onValueChange = { rival = it }, label = "Main Rival School", modifier = Modifier.weight(1.3f))
            }
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), pos, stars, stage, hours.toIntOrNull() ?: 40, rival.trim())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Add to Recruiting Board", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SimpleDynastyBudgetSheet(
    currentTotal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val palette = LocalSportsPalette.current
    var totalText by rememberSaveable { mutableStateOf(currentTotal.toString()) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Total Seasonal Program Points", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            SportsTextField(value = totalText, onValueChange = { totalText = it }, label = "Total Points", isNumeric = true)
            Button(
                onClick = { onSave(totalText.toIntOrNull() ?: 1000) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Save Budget", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SimpleAddDraftProspectSheet(
    nextRank: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Double, String) -> Unit
) {
    val palette = LocalSportsPalette.current
    var name by rememberSaveable { mutableStateOf("") }
    var college by rememberSaveable { mutableStateOf("Ohio State") }
    var pos by rememberSaveable { mutableStateOf("QB") }
    var roundText by rememberSaveable { mutableStateOf("1") }
    var fortyText by rememberSaveable { mutableStateOf("4.45") }
    var grade by rememberSaveable { mutableStateOf("A") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Add Draft Prospect (#$nextRank)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SCOUT_POSITIONS.dropLast(1).forEach { p ->
                    FilterChip(selected = pos == p, onClick = { pos = p }, label = { Text(p) })
                }
            }
            SportsTextField(value = name, onValueChange = { name = it }, label = "Prospect Name")
            SportsTextField(value = college, onValueChange = { college = it }, label = "College (e.g. Ohio State, Georgia, Texas)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SportsTextField(value = roundText, onValueChange = { roundText = it }, label = "Proj Round", isNumeric = true, modifier = Modifier.weight(1f))
                SportsTextField(value = fortyText, onValueChange = { fortyText = it }, label = "40-Yd Dash", isNumeric = true, modifier = Modifier.weight(1f))
                SportsTextField(value = grade, onValueChange = { grade = it }, label = "Grade", modifier = Modifier.weight(0.8f))
            }
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name.trim(),
                            college.trim().ifBlank { "FBS" },
                            pos,
                            (roundText.toIntOrNull() ?: 1).coerceIn(1, 7),
                            fortyText.toDoubleOrNull() ?: 4.50,
                            grade.trim().ifBlank { "B+" }
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Save Prospect", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
