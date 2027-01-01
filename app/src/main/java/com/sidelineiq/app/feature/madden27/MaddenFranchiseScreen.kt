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
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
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
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.data.local.entity.MaddenDraftProspectEntity
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.domain.madden27.MaddenCapAndDraftEngines

private val OFF_POSITIONS = setOf("QB", "RB", "HB", "FB", "WR", "TE", "LT", "LG", "C", "RG", "RT", "OT", "OG", "OL")
private val DEF_POSITIONS = setOf("LE", "RE", "DT", "EDGE", "DE", "DL", "LOLB", "MLB", "ROLB", "LB", "CB", "FS", "SS", "S", "DB")

@Composable
fun ColumnScope.MaddenFranchiseTopReadOnlyHud(state: MaddenFranchiseUiState) {
    val capRingFrac = ((state.effectiveCapSpaceMillions.toFloat() / 60f)).coerceIn(0.05f, 1.0f)
    val rosterOvr = if (state.contracts.isNotEmpty()) "${state.contracts.map { it.overallRating }.average().toInt()}" else "--"
    val offContracts = state.contracts.filter { it.position.uppercase() in OFF_POSITIONS }
    val defContracts = state.contracts.filter { it.position.uppercase() in DEF_POSITIONS }
    val offOvr = if (offContracts.isNotEmpty()) "${offContracts.map { it.overallRating }.average().toInt()}" else "--"
    val defOvr = if (defContracts.isNotEmpty()) "${defContracts.map { it.overallRating }.average().toInt()}" else "--"
    val tradeBlockCount = state.contracts.count { it.plannedCapAction == CapActionType.TRADE }

    DynastyDashboardTeamHeaderCard(
        crestImagePath = "",
        crestMonogram = "NFL",
        leagueBadge = "MADDEN 27 DYNASTY DASHBOARD • ${state.contracts.size} CONTRACTS",
        teamHeadline = "Effective Cap: \$${state.effectiveCapSpaceMillions}M (Base \$${state.baseCapSpaceMillions}M)",
        ovrLabel = rosterOvr,
        offLabel = offOvr,
        defLabel = defOvr,
        capOrNilPill = "\$${state.effectiveCapSpaceMillions}M",
        gaugeValueText = "\$${state.effectiveCapSpaceMillions.toInt()}M",
        gaugeCaption = "Cap",
        gaugeProgress = capRingFrac,
        accentColor = if (state.effectiveCapSpaceMillions >= 0) MaddenElectricBlue else AlertCrimson
    )

    DynastyDashboardBentoStatRow(
        metrics = listOf(
            DdBentoMetric("SAVINGS", "${if (state.projectedCapSavingsMillions >= 0) "+" else ""}\$${state.projectedCapSavingsMillions}M", CfbEmerald),
            DdBentoMetric("TRADE BLK", "$tradeBlockCount", TacticalAmber),
            DdBentoMetric("AGE CLIFF", "${state.regressionCliffCount}", if (state.regressionCliffCount > 0) AlertCrimson else MaddenElectricBlue),
            DdBentoMetric("CFB LINKS", "${state.linkedCfbStorylinesCount}", CfbEmerald)
        )
    )

    HudReadoutCard(
        title = "DRAFT BOARD (${state.draftProspects.size}) & EA WEBHOOK",
        primaryValue = when {
            state.regressionCliffCount > 0 -> "${state.regressionCliffCount} CLIFF WATCH"
            state.contracts.isEmpty() -> "CLEAN SLATE"
            else -> "ROSTER PRIME"
        },
        secondaryLine = state.lastActionBanner
            ?: state.webhookCursor?.syncStatusMessage
            ?: "Enter your Base Cap, Contracts & Draft Board below—or sync via 5× TV OCR / EA Webhook.",
        accentColor = if (state.regressionCliffCount > 0) TacticalAmber else MaddenElectricBlue
    )
}

@Composable
fun ColumnScope.MaddenFranchiseBottomThumbDeck(
    state: MaddenFranchiseUiState,
    onSelectTab: (MaddenOfficeDeckTab) -> Unit,
    onSaveBaseCap: (Double) -> Unit,
    onAddContract: (String, String, Int, Int, Int, MaddenDevTrait, Int, Double, Double, Double) -> Unit,
    onSelectCapMove: (MaddenPlayerContractEntity, CapActionType) -> Unit,
    onDeleteContract: (MaddenPlayerContractEntity) -> Unit,
    onAddDraftProspect: (String, String, String, String, Int, Int, Double, Int, String, String) -> Unit,
    onDeleteDraftProspect: (MaddenDraftProspectEntity) -> Unit,
    onImportCfbStorylines: () -> Unit,
    onSaveWebhookConfig: (String, String) -> Unit,
    onPullLiveWebhook: () -> Unit,
    onImportRawJson: (String) -> Unit
) {
    var showAddContractSheet by rememberSaveable { mutableStateOf(false) }
    var showBaseCapSheet by rememberSaveable { mutableStateOf(false) }
    var showAddProspectSheet by rememberSaveable { mutableStateOf(false) }

    var webhookUrlInput by rememberSaveable { mutableStateOf(state.webhookCursor?.firebaseWebhookUrl.orEmpty()) }
    var leagueIdInput by rememberSaveable { mutableStateOf(state.webhookCursor?.franchiseLeagueId.orEmpty()) }
    var rawJsonPasteInput by rememberSaveable { mutableStateOf("") }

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
                border = BorderStroke(1.dp, if (selected) MaddenElectricBlue else SidelineCardBorder),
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "Base Cap (\$${state.baseCapSpaceMillions}M)",
                        onClick = { showBaseCapSheet = true },
                        modifier = Modifier.weight(1f),
                        containerColor = SidelineCard,
                        contentColor = MaddenElectricBlue
                    )
                    BigThumbButton(
                        text = "+ Add Contract",
                        onClick = { showAddContractSheet = true },
                        modifier = Modifier.weight(1f),
                        containerColor = MaddenElectricBlue,
                        contentColor = Color.Black,
                        hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                    )
                }

                // Dynasty Dashboard Signature Feature: Compare up to 3 Roster Contracts Side-by-Side
                DynastyDashboardThreePlayerCompareCard(
                    sectionTitle = "Compare Players (OVR / Cap Hit / Age)",
                    players = state.contracts.map { c ->
                        val capHit = ((c.baseSalaryMillions + c.proratedBonusMillions) * 10.0).toInt() / 10.0
                        DdComparablePlayer(
                            idKey = "nfl_${c.id}",
                            fullName = c.fullName,
                            positionTag = c.position,
                            badgeMonogram = "${c.overallRating}",
                            metric1Label = "OVR",
                            metric1Numeric = c.overallRating.toDouble(),
                            metric1Display = "${c.overallRating} OVR",
                            metric2Label = "Cap Hit",
                            metric2Numeric = capHit,
                            metric2Display = "\$${capHit}M",
                            metric3Label = "Prime Left",
                            metric3Numeric = (c.devTrait.primeCeilingAge - c.age).toDouble(),
                            metric3Display = "Age ${c.age}",
                            higherMetric2IsBetter = false
                        )
                    },
                    accentColor = MaddenElectricBlue
                )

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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SidelineTradingCardAvatar(
                                    imagePath = "",
                                    monogramText = "${player.overallRating}",
                                    accentColor = accent,
                                    size = 44.dp
                                )
                                Text(
                                    text = "${player.position}${player.depthOrder} ${player.fullName} (Age ${player.age})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                OutlinedButton(onClick = { onDeleteContract(player) }) {
                                    Text("Del", color = AlertCrimson, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            VisualStatBar(
                                label = "${player.devTrait.label} • ${player.contractYearsLeft} yr(s) • Dead \$${player.totalPenaltyDeadCapMillions}M",
                                valueLabel = "\$${sim.currentCapHitMillions}M → \$${sim.projectedNewCapHitMillions}M",
                                fraction = (sim.projectedNewCapHitMillions / 45.0).toFloat(),
                                barColor = CfbEmerald
                            )
                            Text(
                                text = sim.summaryNote,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .systemGestureExclusion()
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "+ Add Prospect",
                        onClick = { showAddProspectSheet = true },
                        modifier = Modifier.weight(1f),
                        containerColor = MaddenElectricBlue,
                        contentColor = Color.Black,
                        hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                    )
                    BigThumbButton(
                        text = "Import CFB 27",
                        subLabel = "Tagged graduates",
                        onClick = onImportCfbStorylines,
                        modifier = Modifier.weight(1f),
                        containerColor = TacticalAmber,
                        contentColor = Color.Black
                    )
                }

                state.draftProspects.forEach { prospect ->
                    val grade = MaddenCapAndDraftEngines.gradeDraftProspect(prospect)
                    val isLinked = prospect.linkedCfbRecruitId != null
                    val pAccent = if (isLinked) TacticalAmber else MaddenElectricBlue
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, pAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SidelineTradingCardAvatar(
                                    imagePath = "",
                                    monogramText = prospect.scoutingLetterGrade,
                                    accentColor = pAccent,
                                    size = 44.dp
                                )
                                Text(
                                    text = "#${prospect.customBoardRank} ${prospect.position} ${prospect.fullName} (${prospect.college})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                OutlinedButton(onClick = { onDeleteDraftProspect(prospect) }) {
                                    Text("Del", color = AlertCrimson, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            VisualStatBar(
                                label = "${prospect.archetype} • Proj Rd ${prospect.projectedRound}",
                                valueLabel = "True Talent ${grade.trueTalentScore}",
                                fraction = grade.trueTalentScore / 100f,
                                barColor = pAccent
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
                SidelineTextField(
                    value = webhookUrlInput,
                    onValueChange = { webhookUrlInput = it },
                    label = "Your Firebase Cloud Function Webhook URL"
                )
                SidelineTextField(
                    value = leagueIdInput,
                    onValueChange = { leagueIdInput = it },
                    label = "Your Madden 27 League ID"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "Save Endpoint",
                        onClick = { onSaveWebhookConfig(webhookUrlInput, leagueIdInput) },
                        modifier = Modifier.weight(1f),
                        containerColor = SidelineCard,
                        contentColor = Color.White
                    )
                    BigThumbButton(
                        text = "Pull Webhook",
                        onClick = onPullLiveWebhook,
                        modifier = Modifier.weight(1f),
                        containerColor = MaddenElectricBlue,
                        contentColor = Color.Black,
                        hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                    )
                }

                SidelineTextField(
                    value = rawJsonPasteInput,
                    onValueChange = { rawJsonPasteInput = it },
                    label = "Or Paste Raw Companion rosterInfoList JSON"
                )
                if (rawJsonPasteInput.isNotBlank()) {
                    BigThumbButton(
                        text = "Import Pasted Roster JSON",
                        onClick = {
                            onImportRawJson(rawJsonPasteInput)
                            rawJsonPasteInput = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = CfbEmerald,
                        contentColor = Color.Black
                    )
                }
            }
        }
    }

    if (showBaseCapSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var capStr by remember { mutableStateOf(state.baseCapSpaceMillions.toString()) }
        ModalBottomSheet(onDismissRequest = { showBaseCapSheet = false }, sheetState = sheetState, containerColor = OledTrueBlack) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("SET YOUR CURRENT MADDEN 27 CAP SPACE", style = MaterialTheme.typography.titleMedium, color = MaddenElectricBlue)
                SidelineTextField(value = capStr, onValueChange = { capStr = it }, label = "Available Cap Space (\$M, e.g. 28.4)", isNumeric = true)
                BigThumbButton(
                    text = "Save Base Cap Space",
                    onClick = {
                        onSaveBaseCap(capStr.toDoubleOrNull() ?: 0.0)
                        showBaseCapSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaddenElectricBlue,
                    contentColor = Color.Black
                )
            }
        }
    }

    if (showAddContractSheet) {
        AddMaddenContractSheet(
            onDismiss = { showAddContractSheet = false },
            onSave = { name, pos, depth, age, ovr, dev, yrs, base, bonus, dead ->
                onAddContract(name, pos, depth, age, ovr, dev, yrs, base, bonus, dead)
                showAddContractSheet = false
            }
        )
    }

    if (showAddProspectSheet) {
        AddMaddenProspectSheet(
            nextRank = state.draftProspects.size + 1,
            onDismiss = { showAddProspectSheet = false },
            onSave = { name, col, pos, arch, rd, rank, forty, comb, grade, notes ->
                onAddDraftProspect(name, col, pos, arch, rd, rank, forty, comb, grade, notes)
                showAddProspectSheet = false
            }
        )
    }
}

@Composable
private fun AddMaddenContractSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int, Int, MaddenDevTrait, Int, Double, Double, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var pos by remember { mutableStateOf("QB") }
    var depth by remember { mutableStateOf("1") }
    var age by remember { mutableStateOf("26") }
    var ovr by remember { mutableStateOf("85") }
    var dev by remember { mutableStateOf(MaddenDevTrait.STAR) }
    var years by remember { mutableStateOf("3") }
    var baseM by remember { mutableStateOf("") }
    var bonusM by remember { mutableStateOf("") }
    var deadM by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ADD MADDEN 27 PLAYER CONTRACT", style = MaterialTheme.typography.titleMedium, color = MaddenElectricBlue)
            SidelineTextField(value = name, onValueChange = { name = it }, label = "Player Full Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = pos, onValueChange = { pos = it }, label = "Position", modifier = Modifier.weight(1f))
                SidelineTextField(value = depth, onValueChange = { depth = it }, label = "Depth (1-4)", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = age, onValueChange = { age = it }, label = "Age", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = ovr, onValueChange = { ovr = it }, label = "OVR Rating", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = years, onValueChange = { years = it }, label = "Years Left", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Text("Dev Trait:", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MaddenDevTrait.entries.forEach { d ->
                    OutlinedButton(
                        onClick = { dev = d },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (dev == d) MaddenElectricBlue else SidelineCard,
                            contentColor = if (dev == d) Color.Black else Color.White
                        )
                    ) { Text(d.label, style = MaterialTheme.typography.labelSmall) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = baseM, onValueChange = { baseM = it }, label = "Base (\$M)", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = bonusM, onValueChange = { bonusM = it }, label = "Bonus/yr (\$M)", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = deadM, onValueChange = { deadM = it }, label = "Dead Cap (\$M)", isNumeric = true, modifier = Modifier.weight(1f))
            }
            BigThumbButton(
                text = "Save Player Contract",
                onClick = {
                    onSave(
                        name,
                        pos,
                        depth.toIntOrNull() ?: 1,
                        age.toIntOrNull() ?: 26,
                        ovr.toIntOrNull() ?: 80,
                        dev,
                        years.toIntOrNull() ?: 1,
                        baseM.toDoubleOrNull() ?: 1.5,
                        bonusM.toDoubleOrNull() ?: 0.0,
                        deadM.toDoubleOrNull() ?: 0.0
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaddenElectricBlue,
                contentColor = Color.Black,
                hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
            )
        }
    }
}

@Composable
private fun AddMaddenProspectSheet(
    nextRank: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int, Int, Double, Int, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var college by remember { mutableStateOf("") }
    var pos by remember { mutableStateOf("EDGE") }
    var arch by remember { mutableStateOf("") }
    var round by remember { mutableStateOf("1") }
    var rank by remember { mutableStateOf(nextRank.toString()) }
    var forty by remember { mutableStateOf("4.50") }
    var combineScore by remember { mutableStateOf("88") }
    var letterGrade by remember { mutableStateOf("A") }
    var notes by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ADD MADDEN 27 DRAFT PROSPECT", style = MaterialTheme.typography.titleMedium, color = MaddenElectricBlue)
            SidelineTextField(value = name, onValueChange = { name = it }, label = "Prospect Full Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = college, onValueChange = { college = it }, label = "College", modifier = Modifier.weight(1.3f))
                SidelineTextField(value = pos, onValueChange = { pos = it }, label = "Position", modifier = Modifier.weight(0.8f))
            }
            SidelineTextField(value = arch, onValueChange = { arch = it }, label = "Archetype (e.g. Speed Rusher / Zone CB)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = rank, onValueChange = { rank = it }, label = "My Rank #", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = round, onValueChange = { round = it }, label = "Proj Rd (1-7)", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = letterGrade, onValueChange = { letterGrade = it }, label = "Grade (A+..D)", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = forty, onValueChange = { forty = it }, label = "40-Yd Dash", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = combineScore, onValueChange = { combineScore = it }, label = "Combine (50-99)", isNumeric = true, modifier = Modifier.weight(1f))
            }
            SidelineTextField(value = notes, onValueChange = { notes = it }, label = "Combine / Scouting Notes")
            BigThumbButton(
                text = "Save Prospect to My Draft Board",
                onClick = {
                    onSave(
                        name,
                        college,
                        pos,
                        arch,
                        round.toIntOrNull() ?: 1,
                        rank.toIntOrNull() ?: nextRank,
                        forty.toDoubleOrNull() ?: 4.55,
                        combineScore.toIntOrNull() ?: 85,
                        letterGrade,
                        notes
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaddenElectricBlue,
                contentColor = Color.Black,
                hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
            )
        }
    }
}
