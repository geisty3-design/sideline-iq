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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.AlertCrimson
import com.sidelineiq.app.core.designsystem.BigThumbButton
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.HudReadoutCard
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.data.local.entity.CfbRecruitEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.domain.cfb27.DynastyAndRecruitingEngines

@Composable
fun ColumnScope.CfbDynastyTopReadOnlyHud(state: CfbDynastyUiState) {
    val b = state.budget
    val summary = state.budgetSummary

    // Row 1: Dynasty Points & Weekly Recruiting Hours Header
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "CFB 27 DYNASTY HUB • ${b?.seasonYear ?: 2027} SEASON",
                style = MaterialTheme.typography.labelSmall,
                color = CfbEmerald
            )
            Text(
                text = "DYNASTY PTS: ${summary?.allocatedPoints ?: 0} / ${b?.totalDynastyPoints ?: 1600} (${summary?.remainingPoints ?: 0} LEFT)",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "${state.totalWeeklyHoursUsed}/800 HRS",
            style = MaterialTheme.typography.labelLarge,
            color = TacticalAmber
        )
    }

    // Row 2: Smart NIL Floor Guardrail Live Status
    val nilAccent = if (state.floorInflationAlertsCount > 0) AlertCrimson else CfbEmerald
    HudReadoutCard(
        title = "SMART NIL FLOOR GUARDRAIL • STAFF ${summary?.staffSharePct ?: 0}% | FAC ${summary?.facilitiesAndEquipSharePct ?: 0}% | NIL ${summary?.nilTotalSharePct ?: 0}%",
        primaryValue = if (state.floorInflationAlertsCount > 0) {
            "${state.floorInflationAlertsCount} FLOOR ALERT(S)"
        } else {
            "NIL FLOORS SAFE"
        },
        secondaryLine = summary?.healthAdvisory ?: "Evaluating Dynasty blueprint allocations...",
        accentColor = nilAccent
    )

    // Row 3: 5-Stage Recruiting Funnel & Verbal Commit Flip-Risk Radar
    val topFlip = state.highFlipRiskRecruits.firstOrNull()
    HudReadoutCard(
        title = "RECRUITING FLIP RADAR (VERBAL -> HARD COMMIT GATE)",
        primaryValue = if (topFlip != null) "${state.highFlipRiskRecruits.size} FLIP RISK!" else "COMMITS STABLE",
        secondaryLine = if (topFlip != null) {
            "${topFlip.starRating}★ ${topFlip.position} ${topFlip.fullName}: Only +${topFlip.leadMarginPoints} pts over ${topFlip.rivalSchoolName} (${topFlip.recommendedAction.label})"
        } else {
            "All Verbal Commits hold >250 pt cushion ahead of Early Signing Day."
        },
        accentColor = if (topFlip != null) TacticalAmber else CfbEmerald
    )
}

@Composable
fun ColumnScope.CfbDynastyBottomThumbDeck(
    state: CfbDynastyUiState,
    onSelectTab: (CfbDynastyDeckTab) -> Unit,
    onSelectStageFilter: (RecruitStage?) -> Unit,
    onStepBudgetBucket: (Int, Int) -> Unit,
    onStepNilOffer: (NilValuationEntity, Int) -> Unit,
    onStepRecruitStage: (CfbRecruitEntity, Int) -> Unit,
    onStepRecruitHours: (CfbRecruitEntity, Int) -> Unit,
    onToggleMaddenTag: (CfbRecruitEntity) -> Unit
) {
    // Sub-tab thumb bar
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
                val buckets = listOf(
                    Triple(0, "Coaching Staff & Support Buffs", (b?.coordinatorStaffPts ?: 0) + (b?.supportStaffBuffPts ?: 0)),
                    Triple(1, "Facilities & Equipment Tiers", (b?.facilitiesTierPts ?: 0) + (b?.equipmentTierPts ?: 0)),
                    Triple(2, "Recruiting & Portal NIL Pool", b?.recruitingNilPts ?: 0),
                    Triple(3, "Roster Retention NIL Pool", b?.rosterRetentionNilPts ?: 0)
                )
                buckets.forEach { (idx, title, pts) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                Text(text = "$pts pts", style = MaterialTheme.typography.labelLarge, color = CfbEmerald)
                            }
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

            CfbDynastyDeckTab.SMART_NIL -> {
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
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.position} ${item.athleteName} (${if (item.isReturningPlayer) "Retention" else "Recruit"})",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.overallOrStarLabel} • Expected: $${item.expectedNilThousands}K | Offered: $${item.offeredNilThousands}K",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HudMutedText
                                    )
                                }
                                Text(
                                    text = "${if (eval.overpayPct >= 0) "+" else ""}${eval.overpayPct}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = borderColor
                                )
                            }
                            Text(
                                text = eval.warningMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = borderColor
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BigThumbButton(
                                    text = "−$25K Offer",
                                    onClick = { onStepNilOffer(item, -25) },
                                    modifier = Modifier.weight(1f),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = Color.White
                                )
                                BigThumbButton(
                                    text = "+$25K Offer",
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
                // Horizontal 5-stage thumb filter strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, cardAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${rec.starRating}★ ${rec.position} ${rec.fullName} (Pipe T${rec.pipelineTier})",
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
                            Text(
                                text = "Dealbreaker: ${rec.dealbreakerName} (Ours ${rec.myDealbreakerGrade.display} / Min ${rec.requiredDealbreakerGrade.display}) • Pitch ${rec.motivatorGrade1.display}/${rec.motivatorGrade2.display}/${rec.motivatorGrade3.display} • ${rec.weeklyHoursAllocated}/${rec.maxHoursCap} Hrs",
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
                                    text = "−10 Hrs",
                                    onClick = { onStepRecruitHours(rec, -10) },
                                    modifier = Modifier.weight(1f),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = Color.White
                                )
                                BigThumbButton(
                                    text = "+10 Hrs",
                                    onClick = { onStepRecruitHours(rec, 10) },
                                    modifier = Modifier.weight(1f),
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = CfbEmerald
                                )
                                BigThumbButton(
                                    text = "Next Stage →",
                                    onClick = { onStepRecruitStage(rec, 1) },
                                    modifier = Modifier.weight(1.2f),
                                    containerColor = CfbEmerald,
                                    contentColor = Color.Black
                                )
                            }
                            OutlinedButton(
                                onClick = { onToggleMaddenTag(rec) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, TacticalAmber.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = if (rec.exportToMaddenDraftStoryline != null) {
                                        "✓ Linked to Madden 27 Draft Storylines"
                                    } else {
                                        "+ Tag Storyline for Madden 27 Draft Class"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                            }
                        }
                    }
                }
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
