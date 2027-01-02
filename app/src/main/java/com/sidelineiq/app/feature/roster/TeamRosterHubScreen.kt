package com.sidelineiq.app.feature.roster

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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.AlertCrimson
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.DdComparablePlayer
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineCardElevated
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.designsystem.VisualStatBar
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.domain.madden27.MaddenCapAndDraftEngines
import com.sidelineiq.app.feature.cfb27.CfbDynastyUiState
import com.sidelineiq.app.feature.home.HeroMetricBox
import com.sidelineiq.app.feature.madden27.MaddenFranchiseUiState
import java.util.Locale

private val POSITION_FILTER_GROUPS = listOf(
    "All" to emptySet(),
    "QB" to setOf("QB"),
    "RB" to setOf("RB", "HB", "FB"),
    "WR / TE" to setOf("WR", "TE"),
    "OL" to setOf("LT", "LG", "C", "RG", "RT", "OT", "OG", "OL"),
    "DL / EDGE" to setOf("EDGE", "DE", "LE", "RE", "DT", "DL"),
    "LB" to setOf("LB", "MLB", "LOLB", "ROLB", "OLB"),
    "DB" to setOf("CB", "FS", "SS", "S", "DB")
)

private val QUICK_POSITIONS = listOf("QB", "RB", "WR", "TE", "LT", "C", "RG", "RT", "EDGE", "DT", "LB", "CB", "FS", "SS")

/**
 * Tab 2 — Dynasty Dashboard Team Roster, Contracts/NIL, Visual Depth Chart & 3-Player Side-by-Side Comparison.
 */
@Composable
fun TeamRosterHubScreen(
    contentPadding: PaddingValues,
    activeGame: GameTitle,
    cfbState: CfbDynastyUiState,
    maddenState: MaddenFranchiseUiState,
    onSaveMaddenBaseCap: (Double) -> Unit,
    onAddMaddenContract: (String, String, Int, Int, Int, MaddenDevTrait, Int, Double, Double, Double) -> Unit,
    onSelectMaddenCapMove: (MaddenPlayerContractEntity, CapActionType) -> Unit,
    onDeleteMaddenContract: (MaddenPlayerContractEntity) -> Unit,
    onAddCfbNilPlayer: (String, String, Boolean, String, Int, Int) -> Unit,
    onStepCfbNilOffer: (NilValuationEntity, Int) -> Unit,
    onDeleteCfbNilPlayer: (NilValuationEntity) -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    var subTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var posFilterIdx by rememberSaveable { mutableIntStateOf(0) }

    var showAddPlayerSheet by rememberSaveable { mutableStateOf(false) }
    var showBaseCapSheet by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        DynastySegmentedPills(
            options = listOf(
                if (activeGame == GameTitle.MADDEN_27) "Roster & Cap" else "Roster & NIL",
                "Depth Chart",
                "Compare (3)"
            ),
            selectedIndex = subTabIndex,
            onSelect = { subTabIndex = it }
        )

        // Clean Summary Banner
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, SidelineCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (activeGame == GameTitle.MADDEN_27) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroMetricBox("Base Cap", "\$${maddenState.baseCapSpaceMillions}M", Color.White, Modifier.weight(1f))
                        HeroMetricBox(
                            "Cap Moves",
                            "${if (maddenState.projectedCapSavingsMillions >= 0) "+" else ""}\$${maddenState.projectedCapSavingsMillions}M",
                            CfbEmerald,
                            Modifier.weight(1f)
                        )
                        HeroMetricBox(
                            "Effective Cap",
                            "\$${maddenState.effectiveCapSpaceMillions}M",
                            if (maddenState.effectiveCapSpaceMillions >= 0) MaddenElectricBlue else AlertCrimson,
                            Modifier.weight(1.1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showAddPlayerSheet = true },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add Player", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showBaseCapSheet = true },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SidelineCardBorder)
                        ) {
                            Text("Set Cap Space", color = Color.White)
                        }
                    }
                } else {
                    val totalExpected = cfbState.nilValuations.sumOf { it.expectedNilThousands }
                    val totalOffered = cfbState.nilValuations.sumOf { it.offeredNilThousands }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HeroMetricBox("Players", "${cfbState.nilValuations.size}", Color.White, Modifier.weight(1f))
                        HeroMetricBox("Expected", "\$${totalExpected}K", HudMutedText, Modifier.weight(1f))
                        HeroMetricBox("Offered", "\$${totalOffered}K", CfbEmerald, Modifier.weight(1f))
                        HeroMetricBox(
                            "Overpays",
                            "${cfbState.floorInflationAlertsCount}",
                            if (cfbState.floorInflationAlertsCount > 0) AlertCrimson else CfbEmerald,
                            Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = { showAddPlayerSheet = true },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Roster / NIL Player", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        when (subTabIndex) {
            0 -> {
                // ==================== ROSTER & CONTRACTS / NIL ====================
                SidelineTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "Search player name or position..."
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    POSITION_FILTER_GROUPS.forEachIndexed { idx, (label, _) ->
                        val selected = posFilterIdx == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent else SidelineCard)
                                .border(1.dp, if (selected) accent else SidelineCardBorder, RoundedCornerShape(10.dp))
                                .clickable { posFilterIdx = idx }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White
                            )
                        }
                    }
                }

                val allowedPos = POSITION_FILTER_GROUPS[posFilterIdx].second

                if (activeGame == GameTitle.MADDEN_27) {
                    val filtered = maddenState.contracts.filter { p ->
                        (allowedPos.isEmpty() || p.position.uppercase(Locale.US) in allowedPos) &&
                            (searchQuery.isBlank() ||
                                p.fullName.contains(searchQuery, ignoreCase = true) ||
                                p.position.contains(searchQuery, ignoreCase = true))
                    }

                    if (filtered.isEmpty()) {
                        EmptyRosterPrompt(
                            title = "Your Roster Is Empty",
                            subtitle = "Tap 'Add Player' above or 'Scan TV' in the top bar to capture your Madden 27 roster and salary cap table."
                        )
                    }

                    filtered.forEach { player ->
                        val sim = MaddenCapAndDraftEngines.simulateCapMove(player)
                        val cardBorder = when {
                            player.plannedCapAction == CapActionType.TRADE -> TacticalAmber
                            sim.isRegressionCliffAlert -> AlertCrimson.copy(alpha = 0.7f)
                            else -> SidelineCardBorder
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.dp, cardBorder),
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
                                        monogramText = "${player.overallRating}",
                                        accentColor = accent,
                                        size = 48.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = player.fullName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White
                                            )
                                            if (player.plannedCapAction == CapActionType.TRADE) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(TacticalAmber.copy(alpha = 0.2f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "Trade Block",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TacticalAmber
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = "${player.position}${player.depthOrder} • Age ${player.age} • ${player.devTrait.label} • ${player.contractYearsLeft} yr left",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HudMutedText
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "\$${sim.projectedNewCapHitMillions}M",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CfbEmerald
                                        )
                                        IconButton(
                                            onClick = { onDeleteMaddenContract(player) },
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = HudMutedText)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CapActionType.entries.forEach { action ->
                                        val chosen = player.plannedCapAction == action
                                        val shortLabel = when (action) {
                                            CapActionType.KEEP -> "Keep"
                                            CapActionType.RESTRUCTURE -> "Restructure"
                                            CapActionType.EXTEND -> "Extend"
                                            CapActionType.TRADE -> "Trade Block"
                                            CapActionType.PRE_JUNE1_CUT -> "Cut"
                                            CapActionType.POST_JUNE1_CUT -> "June 1 Cut"
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(if (chosen) accent else OledTrueBlack)
                                                .border(1.dp, if (chosen) accent else SidelineCardBorder, RoundedCornerShape(9.dp))
                                                .clickable { onSelectMaddenCapMove(player, action) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = shortLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                                                color = if (chosen) MaterialTheme.colorScheme.onPrimary else Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val filteredNil = cfbState.nilValuations.filter { p ->
                        (allowedPos.isEmpty() || p.position.uppercase(Locale.US) in allowedPos) &&
                            (searchQuery.isBlank() ||
                                p.athleteName.contains(searchQuery, ignoreCase = true) ||
                                p.position.contains(searchQuery, ignoreCase = true))
                    }

                    if (filteredNil.isEmpty()) {
                        EmptyRosterPrompt(
                            title = "No Roster / NIL Players Added Yet",
                            subtitle = "Tap 'Add Roster / NIL Player' above to track returning starters, transfer targets, and NIL offers."
                        )
                    }

                    filteredNil.forEach { item ->
                        val riskAccent = when (item.riskLevel) {
                            NilRiskLevel.SAFE -> CfbEmerald
                            NilRiskLevel.CAUTION -> TacticalAmber
                            NilRiskLevel.FLOOR_INFLATION_ALERT -> AlertCrimson
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.dp, riskAccent.copy(alpha = 0.6f)),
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
                                        monogramText = item.overallOrStarLabel.take(3),
                                        accentColor = riskAccent,
                                        size = 48.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.athleteName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${item.position} • ${if (item.isReturningPlayer) "Returning Starter" else "Portal / Recruit"} • ${item.riskLevel.label}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = HudMutedText
                                        )
                                    }
                                    IconButton(onClick = { onDeleteCfbNilPlayer(item) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = HudMutedText)
                                    }
                                }
                                VisualStatBar(
                                    label = "Expected \$${item.expectedNilThousands}K",
                                    valueLabel = "Offered \$${item.offeredNilThousands}K",
                                    fraction = (item.offeredNilThousands.toFloat() / item.expectedNilThousands.coerceAtLeast(1).toFloat()).coerceIn(0.1f, 1f),
                                    barColor = riskAccent
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { onStepCfbNilOffer(item, -25) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("−\$25K") }
                                    Button(
                                        onClick = { onStepCfbNilOffer(item, 25) },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("+\$25K") }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // ==================== VISUAL POSITION-SLOT DEPTH CHART ====================
                val depthGroups = listOf(
                    "Quarterbacks (QB)" to setOf("QB"),
                    "Running Backs (RB / FB)" to setOf("RB", "HB", "FB"),
                    "Receivers & Tight Ends (WR / TE)" to setOf("WR", "TE"),
                    "Offensive Line (LT / LG / C / RG / RT)" to setOf("LT", "LG", "C", "RG", "RT", "OT", "OG", "OL"),
                    "Defensive Line & Edge" to setOf("EDGE", "DE", "LE", "RE", "DT", "DL"),
                    "Linebackers (LB)" to setOf("LB", "MLB", "LOLB", "ROLB", "OLB"),
                    "Secondary (CB / FS / SS)" to setOf("CB", "FS", "SS", "S", "DB")
                )

                depthGroups.forEach { (groupTitle, posSet) ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = groupTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = accent
                            )
                            if (activeGame == GameTitle.MADDEN_27) {
                                val slots = maddenState.contracts
                                    .filter { it.position.uppercase(Locale.US) in posSet }
                                    .sortedWith(compareBy<MaddenPlayerContractEntity> { it.depthOrder }.thenByDescending { it.overallRating })

                                if (slots.isEmpty()) {
                                    Text("No players added at this position yet.", style = MaterialTheme.typography.bodyMedium, color = HudMutedText)
                                } else {
                                    slots.forEachIndexed { idx, p ->
                                        DepthSlotRow(
                                            rankBadge = "#${idx + 1}",
                                            name = p.fullName,
                                            position = p.position,
                                            ratingBadge = "${p.overallRating} OVR",
                                            detail = "${p.devTrait.label} • \$${((p.baseSalaryMillions + p.proratedBonusMillions) * 10).toInt() / 10.0}M"
                                        )
                                    }
                                }
                            } else {
                                val slots = cfbState.nilValuations
                                    .filter { it.position.uppercase(Locale.US) in posSet }
                                    .sortedByDescending { it.offeredNilThousands }

                                if (slots.isEmpty()) {
                                    Text("No players added at this position yet.", style = MaterialTheme.typography.bodyMedium, color = HudMutedText)
                                } else {
                                    slots.forEachIndexed { idx, p ->
                                        DepthSlotRow(
                                            rankBadge = "#${idx + 1}",
                                            name = p.athleteName,
                                            position = p.position,
                                            ratingBadge = p.overallOrStarLabel,
                                            detail = "\$${p.offeredNilThousands}K NIL"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // ==================== SPACIOUS 3-PLAYER SIDE-BY-SIDE COMPARE ====================
                val candidates: List<DdComparablePlayer> = if (activeGame == GameTitle.MADDEN_27) {
                    maddenState.contracts.map { c ->
                        val capHit = ((c.baseSalaryMillions + c.proratedBonusMillions) * 10.0).toInt() / 10.0
                        DdComparablePlayer(
                            idKey = "nfl_${c.id}",
                            fullName = c.fullName,
                            positionTag = c.position,
                            badgeMonogram = "${c.overallRating}",
                            metric1Label = "Overall",
                            metric1Numeric = c.overallRating.toDouble(),
                            metric1Display = "${c.overallRating}",
                            metric2Label = "Cap Hit",
                            metric2Numeric = capHit,
                            metric2Display = "\$${capHit}M",
                            metric3Label = "Age",
                            metric3Numeric = (45 - c.age).toDouble(),
                            metric3Display = "${c.age} yrs",
                            higherMetric2IsBetter = false
                        )
                    }
                } else {
                    cfbState.nilValuations.map { n ->
                        DdComparablePlayer(
                            idKey = "nil_${n.id}",
                            fullName = n.athleteName,
                            positionTag = n.position,
                            badgeMonogram = n.overallOrStarLabel.take(3),
                            metric1Label = "Rating",
                            metric1Numeric = n.overallOrStarLabel.filter { it.isDigit() }.toDoubleOrNull() ?: 80.0,
                            metric1Display = n.overallOrStarLabel,
                            metric2Label = "Offered NIL",
                            metric2Numeric = n.offeredNilThousands.toDouble(),
                            metric2Display = "\$${n.offeredNilThousands}K",
                            metric3Label = "Expected",
                            metric3Numeric = n.expectedNilThousands.toDouble(),
                            metric3Display = "\$${n.expectedNilThousands}K",
                            higherMetric2IsBetter = false
                        )
                    }
                }

                FullScreenThreePlayerCompareSection(
                    candidates = candidates,
                    accentColor = accent
                )
            }
        }
    }

    // ==================== EFFORTLESS ADD PLAYER BOTTOM SHEET ====================
    if (showAddPlayerSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var name by remember { mutableStateOf("") }
        var pos by remember { mutableStateOf("QB") }
        var ovr by remember { mutableStateOf("85") }
        var age by remember { mutableStateOf("24") }
        var dev by remember { mutableStateOf(MaddenDevTrait.STAR) }
        var capM by remember { mutableStateOf("12.0") }
        var years by remember { mutableStateOf("3") }
        var expectedK by remember { mutableStateOf("250") }
        var offeredK by remember { mutableStateOf("250") }
        var isReturning by remember { mutableStateOf(true) }

        ModalBottomSheet(
            onDismissRequest = { showAddPlayerSheet = false },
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
                Text(
                    text = if (activeGame == GameTitle.MADDEN_27) "Add Player to Roster" else "Add Roster / NIL Player",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )

                SidelineTextField(value = name, onValueChange = { name = it }, label = "Player Name")

                Text("Position", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_POSITIONS.forEach { p ->
                        val selected = pos == p
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent else SidelineCard)
                                .border(1.dp, if (selected) accent else SidelineCardBorder, RoundedCornerShape(10.dp))
                                .clickable { pos = p }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = p,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White
                            )
                        }
                    }
                }

                if (activeGame == GameTitle.MADDEN_27) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SidelineTextField(value = ovr, onValueChange = { ovr = it }, label = "Overall (40–99)", isNumeric = true, modifier = Modifier.weight(1f))
                        SidelineTextField(value = age, onValueChange = { age = it }, label = "Age", isNumeric = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SidelineTextField(value = capM, onValueChange = { capM = it }, label = "Cap Hit (\$M)", isNumeric = true, modifier = Modifier.weight(1f))
                        SidelineTextField(value = years, onValueChange = { years = it }, label = "Years Left", isNumeric = true, modifier = Modifier.weight(1f))
                    }
                    Text("Development Trait", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MaddenDevTrait.entries.forEach { d ->
                            val selected = dev == d
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) MaddenElectricBlue else SidelineCard)
                                    .clickable { dev = d }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = d.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color(0xFF041827) else Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            val totalCap = capM.toDoubleOrNull() ?: 8.0
                            val base = ((totalCap * 0.7) * 10).toInt() / 10.0
                            val bonus = (((totalCap - base).coerceAtLeast(0.0)) * 10).toInt() / 10.0
                            onAddMaddenContract(
                                name.ifBlank { "Roster Player" },
                                pos,
                                1,
                                age.toIntOrNull() ?: 25,
                                ovr.toIntOrNull() ?: 82,
                                dev,
                                years.toIntOrNull() ?: 2,
                                base,
                                bonus,
                                bonus * 2.0
                            )
                            showAddPlayerSheet = false
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Player", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                } else {
                    SidelineTextField(value = ovr, onValueChange = { ovr = it }, label = "Overall or Star Rating (e.g. 90 OVR or 5★)")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SidelineTextField(value = expectedK, onValueChange = { expectedK = it }, label = "Expected NIL (\$K)", isNumeric = true, modifier = Modifier.weight(1f))
                        SidelineTextField(value = offeredK, onValueChange = { offeredK = it }, label = "Offered NIL (\$K)", isNumeric = true, modifier = Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Returning Roster Starter", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                        Switch(checked = isReturning, onCheckedChange = { isReturning = it })
                    }
                    Button(
                        onClick = {
                            onAddCfbNilPlayer(
                                name.ifBlank { "Dynasty Player" },
                                pos,
                                isReturning,
                                ovr.ifBlank { "85" },
                                expectedK.toIntOrNull() ?: 200,
                                offeredK.toIntOrNull() ?: 200
                            )
                            showAddPlayerSheet = false
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Save Player", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showBaseCapSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var capInput by remember { mutableStateOf(maddenState.baseCapSpaceMillions.toString()) }
        ModalBottomSheet(
            onDismissRequest = { showBaseCapSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Set Base Salary Cap Space", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                SidelineTextField(value = capInput, onValueChange = { capInput = it }, label = "Available Cap Space (\$ Millions)", isNumeric = true)
                Button(
                    onClick = {
                        onSaveMaddenBaseCap(capInput.toDoubleOrNull() ?: 0.0)
                        showBaseCapSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Save Cap Space", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DepthSlotRow(
    rankBadge: String,
    name: String,
    position: String,
    ratingBadge: String,
    detail: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OledTrueBlack)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = rankBadge,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = TacticalAmber
            )
            Column {
                Text(text = "$position • $name", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(text = detail, style = MaterialTheme.typography.labelMedium, color = HudMutedText)
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(SidelineCardElevated)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(text = ratingBadge, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = CfbEmerald)
        }
    }
}

@Composable
internal fun EmptyRosterPrompt(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SidelineCard,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = HudMutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun FullScreenThreePlayerCompareSection(
    candidates: List<DdComparablePlayer>,
    accentColor: Color
) {
    var selectedIdsCsv by rememberSaveable { mutableStateOf("") }
    val validIds = candidates.map { it.idKey }.toSet()
    val chosenIds = selectedIdsCsv
        .split(",")
        .filter { it.isNotBlank() && it in validIds }
        .ifEmpty { candidates.take(3).map { it.idKey } }

    if (candidates.size < 2) {
        EmptyRosterPrompt(
            title = "Compare Up to 3 Players",
            subtitle = "Add at least 2 players to your roster to compare their ratings, cap hits, and value side-by-side."
        )
        return
    }

    Text(
        text = "Tap up to 3 players to compare side-by-side:",
        style = MaterialTheme.typography.bodyMedium,
        color = HudMutedText
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        candidates.forEach { p ->
            val selected = p.idKey in chosenIds
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) accentColor else SidelineCard)
                    .border(1.dp, if (selected) accentColor else SidelineCardBorder, RoundedCornerShape(12.dp))
                    .clickable {
                        val next = if (selected) {
                            if (chosenIds.size > 2) chosenIds - p.idKey else chosenIds
                        } else {
                            (chosenIds + p.idKey).takeLast(3)
                        }
                        selectedIdsCsv = next.joinToString(",")
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "${p.positionTag} ${p.fullName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White
                )
            }
        }
    }

    val compared = candidates.filter { it.idKey in chosenIds }.take(3)
    if (compared.size >= 2) {
        val best1 = compared.maxOf { it.metric1Numeric }
        val best2 = if (compared.first().higherMetric2IsBetter) {
            compared.maxOf { it.metric2Numeric }
        } else {
            compared.minOf { it.metric2Numeric }
        }
        val best3 = compared.maxOf { it.metric3Numeric }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            compared.forEach { p ->
                val wins = (if (p.metric1Numeric == best1) 1 else 0) +
                    (if (p.metric2Numeric == best2) 1 else 0) +
                    (if (p.metric3Numeric == best3) 1 else 0)
                val isWinner = wins >= 2

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SidelineCard,
                    border = BorderStroke(if (isWinner) 1.5.dp else 1.dp, if (isWinner) CfbEmerald else SidelineCardBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SidelineTradingCardAvatar(
                            imagePath = p.avatarPath,
                            monogramText = p.badgeMonogram,
                            accentColor = if (isWinner) CfbEmerald else accentColor,
                            size = 52.dp
                        )
                        Text(
                            text = p.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isWinner) "${p.positionTag} • Best Edge" else p.positionTag,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isWinner) CfbEmerald else HudMutedText
                        )

                        CompareStatBox(p.metric1Label, p.metric1Display, p.metric1Numeric == best1)
                        CompareStatBox(p.metric2Label, p.metric2Display, p.metric2Numeric == best2)
                        CompareStatBox(p.metric3Label, p.metric3Display, p.metric3Numeric == best3)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareStatBox(
    label: String,
    value: String,
    highlight: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlight) CfbEmerald.copy(alpha = 0.16f) else OledTrueBlack)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = HudMutedText)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) CfbEmerald else Color.White
        )
    }
}
