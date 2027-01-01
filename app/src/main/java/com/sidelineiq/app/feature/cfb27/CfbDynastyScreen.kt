package com.sidelineiq.app.feature.cfb27

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.AlertCrimson
import com.sidelineiq.app.core.designsystem.BigThumbButton
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.DdBentoMetric
import com.sidelineiq.app.core.designsystem.DdComparablePlayer
import com.sidelineiq.app.core.designsystem.DynastyDashboardBentoStatRow
import com.sidelineiq.app.core.designsystem.DynastyDashboardTeamHeaderCard
import com.sidelineiq.app.core.designsystem.DynastyDashboardThreePlayerCompareCard
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.HudReadoutCard
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineHapticCue
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.designsystem.VisualGaugeRing
import com.sidelineiq.app.core.designsystem.VisualStatBar
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.DynastyBudgetEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.domain.cfb27.DynastyAndRecruitingEngines

@Composable
fun ColumnScope.CfbDynastyTopReadOnlyHud(state: CfbDynastyUiState) {
    val b = state.budget
    val summary = state.budgetSummary
    val allocFraction = if (b != null && summary != null && b.totalDynastyPoints > 0) {
        summary.allocatedPoints.toFloat() / b.totalDynastyPoints.toFloat()
    } else 0.05f

    val avgStars = if (state.recruits.isNotEmpty()) {
        String.format(java.util.Locale.US, "%.1f★", state.recruits.map { it.starRating }.average())
    } else "--"
    val commitsCount = state.recruits.count { it.stage == RecruitStage.VERBAL_COMMIT || it.stage == RecruitStage.HARD_COMMIT }
    val totalNilK = state.nilValuations.sumOf { it.offeredNilThousands }

    DynastyDashboardTeamHeaderCard(
        crestImagePath = "",
        crestMonogram = "CFB",
        leagueBadge = "CFB 27 DYNASTY DASHBOARD ${b?.let { "• ${it.seasonYear}" } ?: "• CLEAN SLATE"}",
        teamHeadline = if (b != null && summary != null) {
            "Pts ${summary.allocatedPoints}/${b.totalDynastyPoints} (${summary.remainingPoints} Left)"
        } else {
            "Dynasty Program Office"
        },
        ovrLabel = avgStars,
        offLabel = summary?.let { "${it.staffSharePct}%STF" } ?: "--",
        defLabel = summary?.let { "${it.facilitiesAndEquipSharePct}%FAC" } ?: "--",
        capOrNilPill = if (totalNilK > 0) "\$${totalNilK}K NIL" else "${state.totalWeeklyHoursUsed} HRS",
        gaugeValueText = if (b != null && summary != null && b.totalDynastyPoints > 0) "${(allocFraction * 100).toInt()}%" else "0%",
        gaugeCaption = "Pts",
        gaugeProgress = allocFraction,
        accentColor = CfbEmerald
    )

    DynastyDashboardBentoStatRow(
        metrics = listOf(
            DdBentoMetric("RECRUITS", "${state.recruits.size}", CfbEmerald),
            DdBentoMetric("COMMITS", "$commitsCount", MaddenElectricBlue),
            DdBentoMetric("WK HOURS", "${state.totalWeeklyHoursUsed}", TacticalAmber),
            DdBentoMetric(
                "ALERTS",
                "${state.floorInflationAlertsCount + state.highFlipRiskRecruits.size}",
                if (state.floorInflationAlertsCount + state.highFlipRiskRecruits.size > 0) AlertCrimson else CfbEmerald
            )
        )
    )

    val topFlip = state.highFlipRiskRecruits.firstOrNull()
    HudReadoutCard(
        title = "NIL FLOOR & FLIP-RISK MONITOR",
        primaryValue = when {
            topFlip != null -> "${state.highFlipRiskRecruits.size} FLIP RISK!"
            state.floorInflationAlertsCount > 0 -> "${state.floorInflationAlertsCount} NIL ALERT!"
            state.recruits.isEmpty() && state.nilValuations.isEmpty() -> "CLEAN SLATE"
            else -> "BOARD HEALTHY"
        },
        secondaryLine = when {
            topFlip != null -> "${topFlip.starRating}★ ${topFlip.position} ${topFlip.fullName}: +${topFlip.leadMarginPoints} pts vs ${topFlip.rivalSchoolName}"
            summary != null -> summary.healthAdvisory
            else -> "Add your own Budget, NIL deals, or Recruits below—or snap your TV board with 5× OCR."
        },
        accentColor = if (topFlip != null || state.floorInflationAlertsCount > 0) AlertCrimson else CfbEmerald
    )
}

@Composable
fun ColumnScope.CfbDynastyBottomThumbDeck(
    state: CfbDynastyUiState,
    onSelectTab: (CfbDynastyDeckTab) -> Unit,
    onSelectStageFilter: (RecruitStage?) -> Unit,
    onSaveBudget: (Int, Int, Int, Int, Int, Int, Int, Int, String) -> Unit,
    onStepBudgetBucket: (Int, Int) -> Unit,
    onAddNilPlayer: (String, String, Boolean, String, Int, Int) -> Unit,
    onStepNilOffer: (NilValuationEntity, Int) -> Unit,
    onDeleteNilPlayer: (NilValuationEntity) -> Unit,
    onAddRecruit: (String, String, Int, String, RecruitStage, Int, Int, Int, String, SchoolGrade, SchoolGrade, String, SchoolGrade, SchoolGrade, SchoolGrade, Int, String, Int) -> Unit,
    onStepRecruitStage: (CfbRecruitEntity, Int) -> Unit,
    onStepRecruitHours: (CfbRecruitEntity, Int) -> Unit,
    onToggleMaddenTag: (CfbRecruitEntity) -> Unit,
    onDeleteRecruit: (CfbRecruitEntity) -> Unit
) {
    var showBudgetSheet by rememberSaveable { mutableStateOf(false) }
    var showAddNilSheet by rememberSaveable { mutableStateOf(false) }
    var showAddRecruitSheet by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CfbDynastyDeckTab.entries.forEach { tab ->
            val selected = state.selectedTab == tab
            OutlinedButton(
                onClick = { onSelectTab(tab) },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else SidelineCard,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else HudMutedText
                ),
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else SidelineCardBorder
                ),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (state.selectedTab) {
            CfbDynastyDeckTab.BLUEPRINT_BUDGET -> {
                val b = state.budget
                BigThumbButton(
                    text = if (b == null) "+ Set Up My Dynasty Points Budget" else "Edit Total Dynasty Points & Staff Buffs",
                    onClick = { showBudgetSheet = true },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black,
                    hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                )

                if (b != null) {
                    val buckets = listOf(
                        Triple(0, "Coaching Staff & Support Buffs", b.coordinatorStaffPts + b.supportStaffBuffPts),
                        Triple(1, "Facilities & Equipment Tiers", b.facilitiesTierPts + b.equipmentTierPts),
                        Triple(2, "Recruiting & Portal NIL Pool", b.recruitingNilPts),
                        Triple(3, "Roster Retention NIL Pool", b.rosterRetentionNilPts)
                    )
                    val totalCap = b.totalDynastyPoints.coerceAtLeast(1).toFloat()
                    buckets.forEach { (idx, title, pts) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.dp, SidelineCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                VisualStatBar(
                                    label = title,
                                    valueLabel = "$pts / ${b.totalDynastyPoints} pts",
                                    fraction = pts / totalCap,
                                    barColor = CfbEmerald
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    BigThumbButton(
                                        text = "−20 Pts",
                                        onClick = { onStepBudgetBucket(idx, -20) },
                                        modifier = Modifier.weight(1f),
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = Color.White
                                    )
                                    BigThumbButton(
                                        text = "+20 Pts",
                                        onClick = { onStepBudgetBucket(idx, 20) },
                                        modifier = Modifier.weight(1f),
                                        containerColor = CfbEmerald,
                                        contentColor = Color.Black
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CfbDynastyDeckTab.SMART_NIL -> {
                BigThumbButton(
                    text = "+ Add NIL Recruit / Returning Starter",
                    onClick = { showAddNilSheet = true },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black,
                    hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                )

                state.nilValuations.forEach { item ->
                    val eval = DynastyAndRecruitingEngines.evaluateNilOffer(
                        position = item.position,
                        expectedNilThousands = item.expectedNilThousands,
                        offeredNilThousands = item.offeredNilThousands
                    )
                    val borderColor = when (eval.riskLevel) {
                        NilRiskLevel.FLOOR_INFLATION_ALERT -> AlertCrimson
                        NilRiskLevel.CAUTION -> TacticalAmber
                        NilRiskLevel.SAFE -> CfbEmerald
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SidelineTradingCardAvatar(
                                    imagePath = "",
                                    monogramText = item.position,
                                    accentColor = borderColor,
                                    size = 44.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.position} ${item.athleteName} (${if (item.isReturningPlayer) "Retention" else "Recruit"})",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.overallOrStarLabel} • Expected: \$${item.expectedNilThousands}K | Offered: \$${item.offeredNilThousands}K",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HudMutedText
                                    )
                                }
                                OutlinedButton(onClick = { onDeleteNilPlayer(item) }) {
                                    Text("Del", color = AlertCrimson, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            VisualStatBar(
                                label = "NIL Offer vs Expected Ratio",
                                valueLabel = "\$${item.offeredNilThousands}K / \$${item.expectedNilThousands}K",
                                fraction = item.offeredNilThousands.toFloat() / (item.expectedNilThousands.coerceAtLeast(1) * 1.4f),
                                barColor = borderColor
                            )
                            Text(
                                text = eval.warningMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = borderColor
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BigThumbButton(
                                    text = "−\$25K",
                                    onClick = { onStepNilOffer(item, -25) },
                                    modifier = Modifier.weight(1f),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = Color.White
                                )
                                BigThumbButton(
                                    text = "+\$25K",
                                    onClick = { onStepNilOffer(item, 25) },
                                    modifier = Modifier.weight(1f),
                                    containerColor = borderColor,
                                    contentColor = Color.Black
                                )
                            }
                        }
                    }
                }
            }

            CfbDynastyDeckTab.RECRUITING_FUNNEL -> {
                BigThumbButton(
                    text = "+ Add Recruit to My Board",
                    onClick = { showAddRecruitSheet = true },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black,
                    hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .systemGestureExclusion()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StageFilterChip(
                        label = "All",
                        selected = state.stageFilter == null,
                        onClick = { onSelectStageFilter(null) }
                    )
                    RecruitStage.entries.forEach { stg ->
                        StageFilterChip(
                            label = stg.label,
                            selected = state.stageFilter == stg,
                            onClick = { onSelectStageFilter(stg) }
                        )
                    }
                }

                // Dynasty Dashboard Signature Feature: Compare up to 3 Recruits Side-by-Side
                DynastyDashboardThreePlayerCompareCard(
                    sectionTitle = "Compare Recruits (Stars / Pipe / Lead)",
                    players = state.recruits.map { rec ->
                        DdComparablePlayer(
                            idKey = "rec_${rec.id}",
                            fullName = rec.fullName,
                            positionTag = rec.position,
                            badgeMonogram = "${rec.starRating}★",
                            metric1Label = "Stars",
                            metric1Numeric = rec.starRating.toDouble(),
                            metric1Display = "${rec.starRating}★",
                            metric2Label = "Pipe",
                            metric2Numeric = rec.pipelineTier.toDouble(),
                            metric2Display = "Tier ${rec.pipelineTier}",
                            metric3Label = "Lead",
                            metric3Numeric = rec.leadMarginPoints.toDouble(),
                            metric3Display = "+${rec.leadMarginPoints}"
                        )
                    },
                    accentColor = CfbEmerald
                )

                state.recruits.forEach { rec ->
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
                    val stageFrac = (RecruitStage.entries.indexOf(rec.stage) + 1) / RecruitStage.entries.size.toFloat()

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, cardAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SidelineTradingCardAvatar(
                                    imagePath = "",
                                    monogramText = "${rec.starRating}★",
                                    accentColor = cardAccent,
                                    size = 44.dp
                                )
                                Text(
                                    text = "${rec.position} ${rec.fullName} (Pipe T${rec.pipelineTier})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = rec.stage.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = cardAccent
                                )
                            }
                            VisualStatBar(
                                label = "Funnel Stage & Weekly Hours (${rec.weeklyHoursAllocated}/${rec.maxHoursCap}h)",
                                valueLabel = rec.stage.label,
                                fraction = stageFrac,
                                barColor = cardAccent
                            )
                            Text(
                                text = "Dealbreaker: ${rec.dealbreakerName} (${rec.myDealbreakerGrade.display}/${rec.requiredDealbreakerGrade.display}) • Pitch ${rec.motivatorGrade1.display}/${rec.motivatorGrade2.display}/${rec.motivatorGrade3.display}",
                                style = MaterialTheme.typography.labelSmall,
                                color = HudMutedText
                            )
                            Text(
                                text = "${rec.recommendedAction.label}: ${eval.coachingNote}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BigThumbButton(
                                    text = "−10h",
                                    onClick = { onStepRecruitHours(rec, -10) },
                                    modifier = Modifier.weight(0.8f),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = Color.White
                                )
                                BigThumbButton(
                                    text = "+10h",
                                    onClick = { onStepRecruitHours(rec, 10) },
                                    modifier = Modifier.weight(0.8f),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = CfbEmerald
                                )
                                BigThumbButton(
                                    text = "←",
                                    onClick = { onStepRecruitStage(rec, -1) },
                                    modifier = Modifier.weight(0.6f),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = Color.White
                                )
                                BigThumbButton(
                                    text = "Stage →",
                                    onClick = { onStepRecruitStage(rec, 1) },
                                    modifier = Modifier.weight(1f),
                                    containerColor = CfbEmerald,
                                    contentColor = Color.Black
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleMaddenTag(rec) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = if (rec.exportToMaddenDraftStoryline != null) "✓ Madden Draft Tagged" else "+ Tag for Madden Draft",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TacticalAmber
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onDeleteRecruit(rec) },
                                    modifier = Modifier.heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, AlertCrimson.copy(alpha = 0.6f))
                                ) {
                                    Text("Del", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBudgetSheet) {
        DynastyBudgetEditorSheet(
            existing = state.budget,
            onDismiss = { showBudgetSheet = false },
            onSave = { yr, tot, staff, sup, fac, eq, recNil, retNil, notes ->
                onSaveBudget(yr, tot, staff, sup, fac, eq, recNil, retNil, notes)
                showBudgetSheet = false
            }
        )
    }

    if (showAddNilSheet) {
        AddNilPlayerSheet(
            onDismiss = { showAddNilSheet = false },
            onSave = { name, pos, ret, label, exp, off ->
                onAddNilPlayer(name, pos, ret, label, exp, off)
                showAddNilSheet = false
            }
        )
    }

    if (showAddRecruitSheet) {
        AddRecruitSheet(
            onDismiss = { showAddRecruitSheet = false },
            onSave = { name, pos, stars, arch, stg, hrs, cap, pipe, dbName, myG, reqG, pitch, g1, g2, g3, known, rival, lead ->
                onAddRecruit(name, pos, stars, arch, stg, hrs, cap, pipe, dbName, myG, reqG, pitch, g1, g2, g3, known, rival, lead)
                showAddRecruitSheet = false
            }
        )
    }
}

@Composable
private fun DynastyBudgetEditorSheet(
    existing: DynastyBudgetEntity?,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, Int, Int, Int, Int, Int, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var season by remember { mutableStateOf((existing?.seasonYear ?: 2027).toString()) }
    var totalPts by remember { mutableStateOf((existing?.totalDynastyPoints ?: 1000).toString()) }
    var staffPts by remember { mutableStateOf((existing?.coordinatorStaffPts ?: 0).toString()) }
    var supportPts by remember { mutableStateOf((existing?.supportStaffBuffPts ?: 0).toString()) }
    var facPts by remember { mutableStateOf((existing?.facilitiesTierPts ?: 0).toString()) }
    var equipPts by remember { mutableStateOf((existing?.equipmentTierPts ?: 0).toString()) }
    var recNilPts by remember { mutableStateOf((existing?.recruitingNilPts ?: 0).toString()) }
    var retNilPts by remember { mutableStateOf((existing?.rosterRetentionNilPts ?: 0).toString()) }
    var notes by remember { mutableStateOf(existing?.activeStaffBuffSummary.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("SET UP DYNASTY POINTS BUDGET", style = MaterialTheme.typography.titleMedium, color = CfbEmerald)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = season, onValueChange = { season = it }, label = "Season Year", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = totalPts, onValueChange = { totalPts = it }, label = "Total Dynasty Pts", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = staffPts, onValueChange = { staffPts = it }, label = "Coordinator Pts", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = supportPts, onValueChange = { supportPts = it }, label = "Support Buff Pts", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = facPts, onValueChange = { facPts = it }, label = "Facilities Pts", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = equipPts, onValueChange = { equipPts = it }, label = "Equipment Pts", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = recNilPts, onValueChange = { recNilPts = it }, label = "Recruiting NIL Pts", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = retNilPts, onValueChange = { retNilPts = it }, label = "Retention NIL Pts", isNumeric = true, modifier = Modifier.weight(1f))
            }
            SidelineTextField(value = notes, onValueChange = { notes = it }, label = "Coordinator / Staff Buff Notes")
            BigThumbButton(
                text = "Save My Dynasty Budget",
                onClick = {
                    onSave(
                        season.toIntOrNull() ?: 2027,
                        totalPts.toIntOrNull() ?: 1000,
                        staffPts.toIntOrNull() ?: 0,
                        supportPts.toIntOrNull() ?: 0,
                        facPts.toIntOrNull() ?: 0,
                        equipPts.toIntOrNull() ?: 0,
                        recNilPts.toIntOrNull() ?: 0,
                        retNilPts.toIntOrNull() ?: 0,
                        notes
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = CfbEmerald,
                contentColor = Color.Black,
                hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
            )
        }
    }
}

@Composable
private fun AddNilPlayerSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean, String, Int, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("QB") }
    var isReturning by remember { mutableStateOf(false) }
    var ovrOrStar by remember { mutableStateOf("") }
    var expectedK by remember { mutableStateOf("") }
    var offeredK by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ADD NIL VALUATION TARGET", style = MaterialTheme.typography.titleMedium, color = CfbEmerald)
            SidelineTextField(value = name, onValueChange = { name = it }, label = "Player / Prospect Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = position, onValueChange = { position = it }, label = "Position (QB, LT, WR...)", modifier = Modifier.weight(1f))
                SidelineTextField(value = ovrOrStar, onValueChange = { ovrOrStar = it }, label = "OVR / Star Note", modifier = Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Returning Starter (Retention NIL)?", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isReturning, onCheckedChange = { isReturning = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = expectedK, onValueChange = { expectedK = it }, label = "Expected NIL (\$K)", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = offeredK, onValueChange = { offeredK = it }, label = "Offered NIL (\$K)", isNumeric = true, modifier = Modifier.weight(1f))
            }
            BigThumbButton(
                text = "Save NIL Player",
                onClick = {
                    val exp = expectedK.toIntOrNull() ?: 100
                    val off = offeredK.toIntOrNull() ?: exp
                    onSave(name, position, isReturning, ovrOrStar, exp, off)
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = CfbEmerald,
                contentColor = Color.Black,
                hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
            )
        }
    }
}

@Composable
private fun AddRecruitSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, RecruitStage, Int, Int, Int, String, SchoolGrade, SchoolGrade, String, SchoolGrade, SchoolGrade, SchoolGrade, Int, String, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var position by remember { mutableStateOf("QB") }
    var stars by remember { mutableStateOf("4") }
    var archetype by remember { mutableStateOf("") }
    var stage by remember { mutableStateOf(RecruitStage.OPEN) }
    var hours by remember { mutableStateOf("50") }
    var maxCap by remember { mutableStateOf("65") }
    var pipeline by remember { mutableStateOf("3") }
    var dealbreaker by remember { mutableStateOf("") }
    var myGrade by remember { mutableStateOf(SchoolGrade.A) }
    var reqGrade by remember { mutableStateOf(SchoolGrade.B) }
    var pitchName by remember { mutableStateOf("") }
    var m1 by remember { mutableStateOf(SchoolGrade.A) }
    var m2 by remember { mutableStateOf(SchoolGrade.B_PLUS) }
    var m3 by remember { mutableStateOf(SchoolGrade.B) }
    var knownCount by remember { mutableStateOf("2") }
    var rival by remember { mutableStateOf("") }
    var leadPts by remember { mutableStateOf("100") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ADD RECRUIT TO 5-STAGE BOARD", style = MaterialTheme.typography.titleMedium, color = CfbEmerald)
            SidelineTextField(value = name, onValueChange = { name = it }, label = "Recruit Full Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = position, onValueChange = { position = it }, label = "Position", modifier = Modifier.weight(1f))
                SidelineTextField(value = stars, onValueChange = { stars = it }, label = "Stars (1-5)", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = pipeline, onValueChange = { pipeline = it }, label = "Pipe (0-5)", isNumeric = true, modifier = Modifier.weight(1f))
            }
            SidelineTextField(value = archetype, onValueChange = { archetype = it }, label = "Archetype (e.g. Field General / Deep Threat)")
            Text("Current Funnel Stage:", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RecruitStage.entries.forEach { stg ->
                    OutlinedButton(
                        onClick = { stage = stg },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (stage == stg) CfbEmerald else SidelineCard,
                            contentColor = if (stage == stg) Color.Black else Color.White
                        )
                    ) { Text(stg.label, style = MaterialTheme.typography.labelSmall) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = hours, onValueChange = { hours = it }, label = "Weekly Hrs", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = maxCap, onValueChange = { maxCap = it }, label = "Max Hr Cap", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = knownCount, onValueChange = { knownCount = it }, label = "Known ✓ (0-3)", isNumeric = true, modifier = Modifier.weight(1f))
            }
            SidelineTextField(value = dealbreaker, onValueChange = { dealbreaker = it }, label = "Dealbreaker (e.g. Pro Potential / Playing Time)")
            GradePickerRow("My Dealbreaker Grade:", myGrade) { myGrade = it }
            GradePickerRow("Min Required Grade:", reqGrade) { reqGrade = it }
            GradePickerRow("Pitch Motivator #1 Grade:", m1) { m1 = it }
            GradePickerRow("Pitch Motivator #2 Grade:", m2) { m2 = it }
            GradePickerRow("Pitch Motivator #3 Grade:", m3) { m3 = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = rival, onValueChange = { rival = it }, label = "Top Rival School", modifier = Modifier.weight(1.2f))
                SidelineTextField(value = leadPts, onValueChange = { leadPts = it }, label = "Lead Margin Pts", isNumeric = true, modifier = Modifier.weight(1f))
            }
            BigThumbButton(
                text = "Save Recruit to My Board",
                onClick = {
                    onSave(
                        name,
                        position,
                        stars.toIntOrNull() ?: 4,
                        archetype,
                        stage,
                        hours.toIntOrNull() ?: 0,
                        maxCap.toIntOrNull() ?: 65,
                        pipeline.toIntOrNull() ?: 3,
                        dealbreaker,
                        myGrade,
                        reqGrade,
                        pitchName,
                        m1,
                        m2,
                        m3,
                        knownCount.toIntOrNull() ?: 0,
                        rival,
                        leadPts.toIntOrNull() ?: 0
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = CfbEmerald,
                contentColor = Color.Black,
                hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
            )
        }
    }
}

@Composable
private fun GradePickerRow(
    label: String,
    selected: SchoolGrade,
    onSelect: (SchoolGrade) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = HudMutedText)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SchoolGrade.entries.forEach { g ->
                OutlinedButton(
                    onClick = { onSelect(g) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (selected == g) CfbEmerald else SidelineCard,
                        contentColor = if (selected == g) Color.Black else Color.White
                    )
                ) { Text(g.display, style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

@Composable
private fun StageFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 42.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) CfbEmerald else SidelineCard,
            contentColor = if (selected) Color.Black else Color.White
        ),
        border = BorderStroke(1.dp, if (selected) CfbEmerald else SidelineCardBorder),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}
