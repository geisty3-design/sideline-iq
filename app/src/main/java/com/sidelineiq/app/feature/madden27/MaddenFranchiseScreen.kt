package com.sidelineiq.app.feature.madden27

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
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.domain.madden27.MaddenCapAndDraftEngines

@Composable
fun ColumnScope.MaddenFranchiseTopReadOnlyHud(state: MaddenFranchiseUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "MADDEN 27 FRONT OFFICE & SCOUTING",
                style = MaterialTheme.typography.labelSmall,
                color = MaddenElectricBlue
            )
            Text(
                text = "EFFECTIVE CAP: $${state.effectiveCapSpaceMillions}M (BASE $${state.baseCapSpaceMillions}M)",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "${if (state.projectedCapSavingsMillions >= 0) "+" else ""}$${state.projectedCapSavingsMillions}M",
            style = MaterialTheme.typography.labelLarge,
            color = if (state.projectedCapSavingsMillions >= 0) CfbEmerald else AlertCrimson
        )
    }

    HudReadoutCard(
        title = "AGE / DEV-TRAIT REGRESSION & CAP PLANNER",
        primaryValue = if (state.regressionCliffCount > 0) "${state.regressionCliffCount} CLIFF WATCH" else "ROSTER PRIME",
        secondaryLine = state.lastActionBanner
            ?: "Simulate Restructure, Extend, Trade, or Post-June 1 Cut below to preview instant cap delta.",
        accentColor = if (state.regressionCliffCount > 0) TacticalAmber else MaddenElectricBlue
    )

    HudReadoutCard(
        title = "DRAFT BOARD & EA COMPANION WEBHOOK",
        primaryValue = "${state.linkedCfbStorylinesCount} CFB STORYLINE(S)",
        secondaryLine = state.webhookCursor?.syncStatusMessage
            ?: "Firebase Cloud Function Webhook ready for Madden 27 Franchise Data Export.",
        accentColor = CfbEmerald
    )
}

@Composable
fun ColumnScope.MaddenFranchiseBottomThumbDeck(
    state: MaddenFranchiseUiState,
    onSelectTab: (MaddenOfficeDeckTab) -> Unit,
    onSelectCapMove: (MaddenPlayerContractEntity, CapActionType) -> Unit,
    onImportCfbStorylines: () -> Unit,
    onPullLiveWebhook: () -> Unit,
    onSimulateWebhookPayload: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        MaddenOfficeDeckTab.entries.forEach { tab ->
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
                    if (selected) MaddenElectricBlue else SidelineCardBorder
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
            MaddenOfficeDeckTab.CAP_STRATEGIST -> {
                state.contracts.forEach { player ->
                    val sim = MaddenCapAndDraftEngines.simulateCapMove(player)
                    val accent = if (sim.isRegressionCliffAlert) TacticalAmber else MaddenElectricBlue

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${player.position}${player.depthOrder} ${player.fullName} (${player.overallRating} OVR • Age ${player.age})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$${sim.currentCapHitMillions}M → $${sim.projectedNewCapHitMillions}M",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CfbEmerald
                                )
                            }
                            Text(
                                text = "${player.devTrait.label} • ${player.contractYearsLeft} yr(s) left • Dead Penalty $${player.totalPenaltyDeadCapMillions}M",
                                style = MaterialTheme.typography.labelSmall,
                                color = HudMutedText
                            )
                            Text(
                                text = sim.summaryNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CapActionType.entries.forEach { action ->
                                    val chosen = player.plannedCapAction == action
                                    OutlinedButton(
                                        onClick = { onSelectCapMove(player, action) },
                                        modifier = Modifier.heightIn(min = 44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = if (chosen) MaddenElectricBlue else MaterialTheme.colorScheme.surface,
                                            contentColor = if (chosen) Color.Black else Color.White
                                        ),
                                        border = BorderStroke(1.dp, if (chosen) MaddenElectricBlue else SidelineCardBorder),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = action.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MaddenOfficeDeckTab.DRAFT_BOARD -> {
                BigThumbButton(
                    text = "Import Graduating CFB 27 Storylines",
                    subLabel = "Links tagged Dynasty stars directly into Draft Board",
                    onClick = onImportCfbStorylines,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = TacticalAmber,
                    contentColor = Color.Black
                )

                state.draftProspects.forEach { prospect ->
                    val grade = MaddenCapAndDraftEngines.gradeDraftProspect(prospect)
                    val isLinked = prospect.linkedCfbRecruitId != null
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, if (isLinked) TacticalAmber else MaddenElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "#${prospect.customBoardRank} ${prospect.position} ${prospect.fullName} (${prospect.college})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${prospect.scoutingLetterGrade} (${grade.trueTalentScore})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isLinked) TacticalAmber else CfbEmerald
                                )
                            }
                            Text(
                                text = "${prospect.archetype} • Proj Rd ${prospect.projectedRound} • ${grade.projectedTierLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaddenElectricBlue
                            )
                            Text(
                                text = grade.archetypeFitNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            MaddenOfficeDeckTab.WEBHOOK_SYNC -> {
                val cur = state.webhookCursor
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SidelineCard,
                    border = BorderStroke(1.dp, SidelineCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Madden NFL 27 Companion Webhook Endpoint",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = cur?.firebaseWebhookUrl ?: "https://us-east1-sideline-iq-sync.cloudfunctions.net/madden27ExportWebhook",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaddenElectricBlue
                        )
                        Text(
                            text = "League: ${cur?.franchiseLeagueId ?: "EAGLES_FRANCHISE_2027"} • Last SHA: ${cur?.lastExportSha256?.take(12) ?: "none"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudMutedText
                        )
                    }
                }

                BigThumbButton(
                    text = "Pull Latest Webhook Export",
                    subLabel = "Fetch staged rosterInfoList JSON from Cloud Function",
                    onClick = onPullLiveWebhook,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaddenElectricBlue,
                    contentColor = Color.Black
                )

                BigThumbButton(
                    text = "Test Offline Companion JSON Upsert",
                    subLabel = "Inject sample Madden 27 Companion rosterInfoList payload",
                    onClick = onSimulateWebhookPayload,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black
                )
            }
        }
    }
}
