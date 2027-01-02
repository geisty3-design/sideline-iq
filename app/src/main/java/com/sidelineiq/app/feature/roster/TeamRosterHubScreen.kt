package com.sidelineiq.app.feature.roster

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.DynastyEmptyStateCard
import com.sidelineiq.app.core.designsystem.DynastySectionHeader
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.LocalSportsPalette
import com.sidelineiq.app.core.designsystem.SportsCard
import com.sidelineiq.app.core.designsystem.SportsTextField
import com.sidelineiq.app.core.media.EditorialAthletePortrait
import com.sidelineiq.app.core.media.MediaPhotoKind
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import com.sidelineiq.app.data.local.entity.NilValuationEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.feature.career.CareerVaultUiState
import com.sidelineiq.app.feature.cfb27.CfbDynastyUiState
import com.sidelineiq.app.feature.madden27.MaddenFranchiseUiState
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private val POSITION_FILTERS = listOf(
    "All" to emptySet(),
    "QB" to setOf("QB"),
    "RB" to setOf("RB", "HB", "FB"),
    "WR / TE" to setOf("WR", "TE"),
    "OL" to setOf("LT", "LG", "C", "RG", "RT", "OT", "OG", "OL", "IOL"),
    "DL / EDGE" to setOf("EDGE", "DE", "LE", "RE", "DT", "DL"),
    "LB" to setOf("LB", "MLB", "LOLB", "ROLB", "OLB"),
    "DB" to setOf("CB", "FS", "SS", "S", "DB"),
    "K / P" to setOf("K", "P")
)

private val QUICK_POS_CHIPS = listOf("QB", "RB", "WR", "TE", "OT", "IOL", "EDGE", "DT", "LB", "CB", "S", "K")
private val CFB_CLASS_CHIPS = listOf("FR", "RS FR", "SO", "JR", "SR", "RS SR")
private val CFB_DEV_CHIPS = listOf("Normal", "Impact", "Star", "Elite")

@Immutable
private data class UnifiedRosterPlayer(
    val key: String,
    val name: String,
    val position: String,
    val classOrAge: String,
    val overall: Int,
    val devLabel: String,
    val statSummary: String,
    val photoPath: String,
    val maddenContract: MaddenPlayerContractEntity? = null,
    val cfbNil: NilValuationEntity? = null,
    val statEntity: PlayerStatLineEntity? = null
)

/**
 * Tab 3 — Unified Apple Sports / Sleeper Team Roster + Player Cards + Season Stats + Depth Chart.
 * Eliminates the old split between Roster, NIL/Cap, and Vault Player Stats:
 * every player lives in one clean card with Name, Pos, Yr/Age, OVR, Dev Trait, and Season Stats!
 */
@Composable
fun TeamRosterHubScreen(
    contentPadding: PaddingValues,
    activeGame: GameTitle,
    seasonYear: Int,
    cfbState: CfbDynastyUiState,
    maddenState: MaddenFranchiseUiState,
    careerState: CareerVaultUiState,
    onSaveMaddenBaseCap: (Double) -> Unit,
    onAddMaddenContract: (String, String, Int, Int, Int, MaddenDevTrait, Int, Double, Double, Double) -> Unit,
    onSelectMaddenCapMove: (MaddenPlayerContractEntity, CapActionType) -> Unit,
    onDeleteMaddenContract: (MaddenPlayerContractEntity) -> Unit,
    onAddCfbNilPlayer: (String, String, Boolean, String, Int, Int) -> Unit,
    onStepCfbNilOffer: (NilValuationEntity, Int) -> Unit,
    onDeleteCfbNilPlayer: (NilValuationEntity) -> Unit,
    onSavePlayerStatLine: (PlayerStatLineEntity) -> Unit,
    onDeletePlayerStatLine: (PlayerStatLineEntity) -> Unit
) {
    val palette = LocalSportsPalette.current
    var subTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var posFilterIdx by rememberSaveable { mutableIntStateOf(0) }

    var showAddOrEditSheet by rememberSaveable { mutableStateOf(false) }
    var editingPlayerKey by rememberSaveable { mutableStateOf<String?>(null) }
    var showCapConfigSheet by rememberSaveable { mutableStateOf(false) }

    val compareKeys = remember { mutableStateListOf<String>() }

    // Build Unified Roster merging Roster tables + Season Player Stat lines seamlessly!
    val unifiedPlayers = remember(activeGame, cfbState.nilValuations, maddenState.contracts, careerState.playerStats) {
        mergeUnifiedRoster(
            activeGame = activeGame,
            nilList = cfbState.nilValuations,
            maddenList = maddenState.contracts,
            statsList = careerState.playerStats.filter { !it.position.equals("TEAM", ignoreCase = true) }
        )
    }

    val editingPlayer = remember(editingPlayerKey, unifiedPlayers) {
        unifiedPlayers.firstOrNull { it.key == editingPlayerKey }
    }

    val filteredPlayers = remember(unifiedPlayers, searchQuery, posFilterIdx) {
        val allowedPos = POSITION_FILTERS.getOrNull(posFilterIdx)?.second.orEmpty()
        unifiedPlayers.filter { p ->
            val posOk = allowedPos.isEmpty() || p.position.uppercase(Locale.US) in allowedPos
            val searchOk = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.position.contains(searchQuery, ignoreCase = true) ||
                p.devLabel.contains(searchQuery, ignoreCase = true)
            posOk && searchOk
        }
    }

    val avgOvr = if (unifiedPlayers.isNotEmpty()) {
        unifiedPlayers.map { it.overall }.average().roundToInt()
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Summary Card + "+ Add Player" CTA
        item {
            SportsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Team Roster & Stats",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        val subtitle = buildString {
                            append("${unifiedPlayers.size} Players")
                            if (avgOvr != null) append(" • $avgOvr Avg OVR")
                            if (activeGame == GameTitle.MADDEN_27 && (maddenState.baseCapSpaceMillions > 0 || maddenState.contracts.isNotEmpty())) {
                                append(" • \$${String.format(Locale.US, "%.1f", maddenState.effectiveCapSpaceMillions)}M Cap")
                            }
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeGame == GameTitle.MADDEN_27) {
                            OutlinedButton(
                                onClick = { showCapConfigSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.hairline),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text("Cap", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                            }
                        }
                        Button(
                            onClick = {
                                editingPlayerKey = null
                                showAddOrEditSheet = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.teamAccent,
                                contentColor = palette.onTeamAccent
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Player", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            DynastySegmentedPills(
                options = listOf("Roster (${unifiedPlayers.size})", "Depth Chart", "Compare"),
                selectedIndex = subTabIndex,
                onSelect = { subTabIndex = it }
            )
        }

        when (subTabIndex) {
            // =========================================================================
            // SUB-TAB 0: UNIFIED ROSTER + PLAYER STAT CARDS
            // =========================================================================
            0 -> {
                if (unifiedPlayers.isEmpty()) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Add Your Players",
                            subtitle = "Track each player's Position, Class/Age, OVR, Dev Trait, and Season Stats on one clean card — tap any card anytime to update stats.",
                            ctaLabel = "+ Add First Player",
                            onCtaClick = {
                                editingPlayerKey = null
                                showAddOrEditSheet = true
                            }
                        )
                    }
                } else {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SportsTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                label = "Search player name, position, or dev trait..."
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                POSITION_FILTERS.forEachIndexed { idx, (label, _) ->
                                    FilterChip(
                                        selected = posFilterIdx == idx,
                                        onClick = { posFilterIdx = idx },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.teamAccent.copy(alpha = 0.15f),
                                            selectedLabelColor = palette.teamAccent
                                        )
                                    )
                                }
                            }
                        }
                    }

                    items(filteredPlayers, key = { it.key }) { player ->
                        UnifiedPlayerCard(
                            player = player,
                            onClick = {
                                editingPlayerKey = player.key
                                showAddOrEditSheet = true
                            }
                        )
                    }
                }
            }

            // =========================================================================
            // SUB-TAB 1: VISUAL POSITION DEPTH CHART
            // =========================================================================
            1 -> {
                if (unifiedPlayers.isEmpty()) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Depth Chart Auto-Builds From Your Roster",
                            subtitle = "Add players to your roster and Sideline IQ automatically organizes your #1, #2, and #3 depth slots across Offense, Defense, and Special Teams.",
                            ctaLabel = "+ Add Player",
                            onCtaClick = {
                                editingPlayerKey = null
                                showAddOrEditSheet = true
                            }
                        )
                    }
                } else {
                    val groups = POSITION_FILTERS.drop(1) // Skip "All"
                    items(groups, key = { it.first }) { (groupTitle, posSet) ->
                        val groupPlayers = unifiedPlayers
                            .filter { it.position.uppercase(Locale.US) in posSet }
                            .sortedByDescending { it.overall }
                        if (groupPlayers.isNotEmpty()) {
                            SportsCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = groupTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.teamAccent
                                    )
                                    groupPlayers.forEachIndexed { idx, p ->
                                        if (idx > 0) HorizontalDivider(color = palette.hairline)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    editingPlayerKey = p.key
                                                    showAddOrEditSheet = true
                                                },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (idx == 0) palette.teamAccent.copy(alpha = 0.14f) else palette.surfaceMuted
                                                ) {
                                                    Text(
                                                        text = "#${idx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (idx == 0) palette.teamAccent else palette.textSecondary,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                    )
                                                }
                                                EditorialAthletePortrait(
                                                    photoPath = p.photoPath,
                                                    fallbackBadgeText = p.position,
                                                    size = 38.dp,
                                                    cornerRadius = 11.dp
                                                )
                                                Column {
                                                    Text(
                                                        text = p.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                                        color = palette.textPrimary
                                                    )
                                                    Text(
                                                        text = listOf(p.position, p.classOrAge, p.devLabel)
                                                            .filter { it.isNotBlank() }
                                                            .joinToString(" • "),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.textSecondary
                                                    )
                                                }
                                            }
                                            OverallRatingPill(overall = p.overall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // SUB-TAB 2: CLEAN SIDE-BY-SIDE PLAYER COMPARE
            // =========================================================================
            2 -> {
                if (unifiedPlayers.size < 2) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Add At Least 2 Players to Compare",
                            subtitle = "Compare position battles, OVR ratings, development traits, and season production side by side.",
                            ctaLabel = "+ Add Player",
                            onCtaClick = {
                                editingPlayerKey = null
                                showAddOrEditSheet = true
                            }
                        )
                    }
                } else {
                    val activeCompare = unifiedPlayers.filter { it.key in compareKeys }
                        .ifEmpty { unifiedPlayers.take(minOf(3, unifiedPlayers.size)) }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DynastySectionHeader(
                                title = "Select Up to 3 Players",
                                trailingText = if (compareKeys.isNotEmpty()) "Reset" else null,
                                onTrailingClick = if (compareKeys.isNotEmpty()) ({ compareKeys.clear() }) else null
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                unifiedPlayers.forEach { p ->
                                    val selected = p.key in compareKeys
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            if (selected) compareKeys.remove(p.key)
                                            else if (compareKeys.size < 3) compareKeys.add(p.key)
                                        },
                                        label = { Text("${p.name} (${p.overall})") }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SportsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    activeCompare.forEach { p ->
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            PlayerAvatarCircle(photoPath = p.photoPath, position = p.position, size = 44)
                                            Text(
                                                text = p.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                            OverallRatingPill(overall = p.overall)
                                        }
                                    }
                                }
                                HorizontalDivider(color = palette.hairline)
                                CompareMetricRow("Position", activeCompare.map { it.position })
                                CompareMetricRow("Yr / Age", activeCompare.map { it.classOrAge.ifBlank { "-" } })
                                CompareMetricRow("Dev Trait", activeCompare.map { it.devLabel })
                                CompareMetricRow("Stats", activeCompare.map { it.statSummary.ifBlank { "No stats" } })
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddOrEditSheet) {
        UnifiedPlayerEditorSheet(
            activeGame = activeGame,
            seasonYear = seasonYear,
            existing = editingPlayer,
            activeCampaign = careerState.campaigns.firstOrNull { it.linkedSidelineGameName == activeGame.name },
            onDismiss = { showAddOrEditSheet = false },
            onSave = { name, pos, classOrAge, ovr, devLabel, photoPath, passYds, passTd, ints, rushYds, rushTd, rec, recYds, recTd, tkl, sacksDouble, defInt, capSalaryM, capYears, capAction, nilOfferK ->
                if (activeGame == GameTitle.MADDEN_27) {
                    val devEnum = when {
                        devLabel.contains("X-Factor", ignoreCase = true) || devLabel.contains("Elite", ignoreCase = true) -> MaddenDevTrait.X_FACTOR
                        devLabel.contains("Superstar", ignoreCase = true) -> MaddenDevTrait.SUPERSTAR
                        devLabel.contains("Star", ignoreCase = true) || devLabel.contains("Impact", ignoreCase = true) -> MaddenDevTrait.STAR
                        else -> MaddenDevTrait.NORMAL
                    }
                    editingPlayer?.maddenContract?.let { old -> onDeleteMaddenContract(old) }
                    onAddMaddenContract(
                        name,
                        pos,
                        1,
                        classOrAge.filter { it.isDigit() }.toIntOrNull() ?: 23,
                        ovr,
                        devEnum,
                        capYears,
                        capSalaryM,
                        0.0,
                        0.0
                    )
                } else {
                    editingPlayer?.cfbNil?.let { old -> onDeleteCfbNilPlayer(old) }
                    val metaLabel = "$ovr OVR • $classOrAge • $devLabel"
                    onAddCfbNilPlayer(
                        name,
                        pos,
                        !classOrAge.equals("FR", ignoreCase = true),
                        metaLabel,
                        nilOfferK,
                        nilOfferK
                    )
                }

                // Always save/sync unified Season PlayerStatLineEntity so Leaders, Roster, and Spreadsheets stay 100% unified!
                val camp = careerState.campaigns.firstOrNull { it.linkedSidelineGameName == activeGame.name }
                val existingStat = editingPlayer?.statEntity
                val hasAnyStat = passYds > 0 || passTd > 0 || ints > 0 || rushYds > 0 || rushTd > 0 ||
                    rec > 0 || recYds > 0 || recTd > 0 || tkl > 0 || sacksDouble > 0.0 || defInt > 0 ||
                    photoPath.isNotBlank() || existingStat != null

                if (hasAnyStat || activeGame == GameTitle.CFB_27) {
                    onSavePlayerStatLine(
                        PlayerStatLineEntity(
                            id = existingStat?.id ?: 0L,
                            campaignId = existingStat?.campaignId ?: camp?.id,
                            campaignTag = existingStat?.campaignTag?.ifBlank { camp?.campaignTitle.orEmpty() }
                                ?: camp?.campaignTitle.orEmpty(),
                            seasonYear = seasonYear,
                            scopeLabel = "Season",
                            playerName = name,
                            position = pos,
                            classOrAgeLabel = classOrAge,
                            gamesPlayed = existingStat?.gamesPlayed ?: 1,
                            passCompletions = existingStat?.passCompletions ?: 0,
                            passAttempts = existingStat?.passAttempts ?: 0,
                            passYards = passYds,
                            passTouchdowns = passTd,
                            interceptionsThrown = ints,
                            rushAttempts = existingStat?.rushAttempts ?: 0,
                            rushYards = rushYds,
                            rushTouchdowns = rushTd,
                            receptions = rec,
                            receivingYards = recYds,
                            receivingTouchdowns = recTd,
                            totalTackles = tkl,
                            tacklesForLoss = existingStat?.tacklesForLoss ?: 0,
                            sacksTenths = (sacksDouble * 10.0).roundToInt(),
                            defensiveInterceptions = defInt,
                            honorsOrNotes = "$ovr OVR • $devLabel",
                            photoPath = photoPath
                        )
                    )
                }

                if (activeGame == GameTitle.MADDEN_27 && editingPlayer?.maddenContract != null && capAction != CapActionType.KEEP) {
                    onSelectMaddenCapMove(editingPlayer.maddenContract, capAction)
                }
                showAddOrEditSheet = false
            },
            onDelete = {
                editingPlayer?.maddenContract?.let(onDeleteMaddenContract)
                editingPlayer?.cfbNil?.let(onDeleteCfbNilPlayer)
                editingPlayer?.statEntity?.let(onDeletePlayerStatLine)
                showAddOrEditSheet = false
            }
        )
    }

    if (showCapConfigSheet) {
        MaddenCapQuickSheet(
            currentCapM = maddenState.baseCapSpaceMillions,
            onDismiss = { showCapConfigSheet = false },
            onSave = {
                onSaveMaddenBaseCap(it)
                showCapConfigSheet = false
            }
        )
    }
}

@Composable
private fun UnifiedPlayerCard(
    player: UnifiedRosterPlayer,
    onClick: () -> Unit
) {
    val palette = LocalSportsPalette.current
    SportsCard(onClick = onClick, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerAvatarCircle(photoPath = player.photoPath, position = player.position, size = 48)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = listOf(player.position, player.classOrAge, player.devLabel)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textSecondary
                )
                Text(
                    text = player.statSummary.ifBlank { "Tap to log season stats or edit rating" },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (player.statSummary.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (player.statSummary.isNotBlank()) palette.teamAccent else palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            OverallRatingPill(overall = player.overall)
        }
    }
}

@Composable
private fun OverallRatingPill(overall: Int) {
    val palette = LocalSportsPalette.current
    val pillBg = when {
        overall >= 90 -> palette.teamAccent
        overall >= 82 -> palette.winGreen.copy(alpha = 0.14f)
        else -> palette.surfaceMuted
    }
    val pillText = when {
        overall >= 90 -> palette.onTeamAccent
        overall >= 82 -> palette.winGreen
        else -> palette.textPrimary
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = pillBg,
        border = if (overall < 82) BorderStroke(1.dp, palette.hairline) else null
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "$overall",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = pillText
            )
            Text(
                text = "OVR",
                style = MaterialTheme.typography.labelSmall,
                color = pillText.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun PlayerAvatarCircle(
    photoPath: String,
    position: String,
    size: Int
) {
    EditorialAthletePortrait(
        photoPath = photoPath,
        fallbackBadgeText = position.take(4).uppercase(Locale.US),
        size = size.dp,
        cornerRadius = (size * 0.28f).dp
    )
}

@Composable
private fun CompareMetricRow(
    label: String,
    values: List<String>
) {
    val palette = LocalSportsPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = palette.textSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            values.forEach { v ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surfaceMuted,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = v,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedPlayerEditorSheet(
    activeGame: GameTitle,
    seasonYear: Int,
    existing: UnifiedRosterPlayer?,
    activeCampaign: com.sidelineiq.app.data.local.entity.GamingCampaignEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        pos: String,
        classOrAge: String,
        ovr: Int,
        devLabel: String,
        photoPath: String,
        passYds: Int,
        passTd: Int,
        ints: Int,
        rushYds: Int,
        rushTd: Int,
        rec: Int,
        recYds: Int,
        recTd: Int,
        tkl: Int,
        sacksDouble: Double,
        defInt: Int,
        capSalaryM: Double,
        capYears: Int,
        capAction: CapActionType,
        nilOfferK: Int
    ) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalSportsPalette.current

    var name by rememberSaveable { mutableStateOf(existing?.name.orEmpty()) }
    var pos by rememberSaveable { mutableStateOf(existing?.position ?: "QB") }
    var classOrAge by rememberSaveable {
        mutableStateOf(
            existing?.classOrAge?.ifBlank { if (activeGame == GameTitle.MADDEN_27) "24 yrs" else "JR" }
                ?: if (activeGame == GameTitle.MADDEN_27) "24 yrs" else "JR"
        )
    }
    var ovrText by rememberSaveable { mutableStateOf((existing?.overall ?: 82).toString()) }
    var devLabel by rememberSaveable {
        mutableStateOf(
            existing?.devLabel ?: if (activeGame == GameTitle.MADDEN_27) "Star" else "Star"
        )
    }
    var photoPath by rememberSaveable { mutableStateOf(existing?.photoPath.orEmpty()) }

    val st = existing?.statEntity
    var passYds by rememberSaveable { mutableStateOf(st?.passYards?.takeIf { it > 0 }?.toString().orEmpty()) }
    var passTd by rememberSaveable { mutableStateOf(st?.passTouchdowns?.takeIf { it > 0 }?.toString().orEmpty()) }
    var ints by rememberSaveable { mutableStateOf(st?.interceptionsThrown?.takeIf { it > 0 }?.toString().orEmpty()) }
    var rushYds by rememberSaveable { mutableStateOf(st?.rushYards?.takeIf { it > 0 }?.toString().orEmpty()) }
    var rushTd by rememberSaveable { mutableStateOf(st?.rushTouchdowns?.takeIf { it > 0 }?.toString().orEmpty()) }
    var rec by rememberSaveable { mutableStateOf(st?.receptions?.takeIf { it > 0 }?.toString().orEmpty()) }
    var recYds by rememberSaveable { mutableStateOf(st?.receivingYards?.takeIf { it > 0 }?.toString().orEmpty()) }
    var recTd by rememberSaveable { mutableStateOf(st?.receivingTouchdowns?.takeIf { it > 0 }?.toString().orEmpty()) }
    var tkl by rememberSaveable { mutableStateOf(st?.totalTackles?.takeIf { it > 0 }?.toString().orEmpty()) }
    var sacks by rememberSaveable {
        mutableStateOf(
            st?.sacksTenths?.takeIf { it > 0 }?.let { String.format(Locale.US, "%.1f", it / 10.0) }.orEmpty()
        )
    }
    var defInt by rememberSaveable { mutableStateOf(st?.defensiveInterceptions?.takeIf { it > 0 }?.toString().orEmpty()) }

    var showOptionalContractOrNil by rememberSaveable { mutableStateOf(false) }
    var salaryM by rememberSaveable {
        mutableStateOf(existing?.maddenContract?.baseSalaryMillions?.toString() ?: "4.5")
    }
    var yearsLeft by rememberSaveable {
        mutableStateOf((existing?.maddenContract?.contractYearsLeft ?: 3).toString())
    }
    var capAction by rememberSaveable {
        mutableStateOf(existing?.maddenContract?.plannedCapAction ?: CapActionType.KEEP)
    }
    var nilOfferK by rememberSaveable {
        mutableStateOf((existing?.cfbNil?.offeredNilThousands ?: 0).takeIf { it > 0 }?.toString().orEmpty())
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(
                    context = context,
                    sourceUri = uri,
                    prefix = "player_headshot",
                    kind = MediaPhotoKind.PORTRAIT_OR_CREST
                )?.let {
                    photoPath = it
                }
            }
        }
    }

    val devChoices = if (activeGame == GameTitle.MADDEN_27) {
        listOf("Normal", "Star", "Superstar", "X-Factor")
    } else {
        CFB_DEV_CHIPS
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EditorialAthletePortrait(
                        photoPath = photoPath,
                        fallbackBadgeText = pos,
                        size = 54.dp,
                        cornerRadius = 15.dp,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    Column {
                        Text(
                            text = if (existing == null) "Add Player" else existing.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (photoPath.isBlank()) "Tap portrait to add photo" else "Tap portrait to change",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            if (photoPath.isNotBlank()) {
                                Text(
                                    text = "Remove",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.lossRed,
                                    modifier = Modifier.clickable { photoPath = "" }
                                )
                            }
                        }
                    }
                }
                if (existing != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Player", tint = palette.lossRed)
                    }
                }
            }

            // Position Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QUICK_POS_CHIPS.forEach { p ->
                    FilterChip(
                        selected = pos.equals(p, ignoreCase = true),
                        onClick = { pos = p },
                        label = { Text(p) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Player Name",
                    modifier = Modifier.weight(1.5f)
                )
                SportsTextField(
                    value = ovrText,
                    onValueChange = { ovrText = it },
                    label = "OVR",
                    isNumeric = true,
                    modifier = Modifier.weight(0.7f)
                )
            }

            if (activeGame == GameTitle.CFB_27) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CFB_CLASS_CHIPS.forEach { cls ->
                        FilterChip(
                            selected = classOrAge.equals(cls, ignoreCase = true),
                            onClick = { classOrAge = cls },
                            label = { Text(cls) }
                        )
                    }
                }
            } else {
                SportsTextField(
                    value = classOrAge,
                    onValueChange = { classOrAge = it },
                    label = "Age (e.g. 24 yrs)"
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                devChoices.forEach { dev ->
                    FilterChip(
                        selected = devLabel.equals(dev, ignoreCase = true),
                        onClick = { devLabel = dev },
                        label = { Text(dev) }
                    )
                }
            }

            HorizontalDivider(color = palette.hairline)

            // Position-aware Season Stats Section right inside the same Player Card!
            Text(
                text = "$seasonYear Season Stats",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            val upperPos = pos.uppercase(Locale.US)
            val isDefensive = upperPos in setOf("EDGE", "DE", "LE", "RE", "DT", "DL", "LB", "MLB", "LOLB", "ROLB", "OLB", "CB", "FS", "SS", "S", "DB")

            if (upperPos == "QB") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SportsTextField(value = passYds, onValueChange = { passYds = it }, label = "Pass Yds", isNumeric = true, modifier = Modifier.weight(1f))
                    SportsTextField(value = passTd, onValueChange = { passTd = it }, label = "Pass TD", isNumeric = true, modifier = Modifier.weight(1f))
                    SportsTextField(value = ints, onValueChange = { ints = it }, label = "INT", isNumeric = true, modifier = Modifier.weight(0.8f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SportsTextField(value = rushYds, onValueChange = { rushYds = it }, label = "Rush Yds", isNumeric = true, modifier = Modifier.weight(1f))
                    SportsTextField(value = rushTd, onValueChange = { rushTd = it }, label = "Rush TD", isNumeric = true, modifier = Modifier.weight(1f))
                }
            } else if (isDefensive) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SportsTextField(value = tkl, onValueChange = { tkl = it }, label = "Tackles", isNumeric = true, modifier = Modifier.weight(1f))
                    SportsTextField(value = sacks, onValueChange = { sacks = it }, label = "Sacks", isNumeric = true, modifier = Modifier.weight(1f))
                    SportsTextField(value = defInt, onValueChange = { defInt = it }, label = "INT", isNumeric = true, modifier = Modifier.weight(0.8f))
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SportsTextField(value = rushYds, onValueChange = { rushYds = it }, label = "Rush Yds", isNumeric = true, modifier = Modifier.weight(1f))
                    SportsTextField(value = rushTd, onValueChange = { rushTd = it }, label = "Rush TD", isNumeric = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SportsTextField(value = rec, onValueChange = { rec = it }, label = "Rec", isNumeric = true, modifier = Modifier.weight(0.8f))
                    SportsTextField(value = recYds, onValueChange = { recYds = it }, label = "Rec Yds", isNumeric = true, modifier = Modifier.weight(1f))
                    SportsTextField(value = recTd, onValueChange = { recTd = it }, label = "Rec TD", isNumeric = true, modifier = Modifier.weight(0.8f))
                }
            }

            // Optional collapsible Contract / NIL Details
            TextButton(
                onClick = { showOptionalContractOrNil = !showOptionalContractOrNil },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = if (showOptionalContractOrNil) {
                        "Hide Optional ${if (activeGame == GameTitle.MADDEN_27) "Contract" else "NIL"} Details"
                    } else {
                        "+ Optional ${if (activeGame == GameTitle.MADDEN_27) "Contract & Cap" else "NIL"} Details"
                    },
                    color = palette.textSecondary
                )
            }

            if (showOptionalContractOrNil) {
                if (activeGame == GameTitle.MADDEN_27) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SportsTextField(value = salaryM, onValueChange = { salaryM = it }, label = "Salary (\$M)", isNumeric = true, modifier = Modifier.weight(1f))
                        SportsTextField(value = yearsLeft, onValueChange = { yearsLeft = it }, label = "Years Left", isNumeric = true, modifier = Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CapActionType.entries.forEach { act ->
                            FilterChip(
                                selected = capAction == act,
                                onClick = { capAction = act },
                                label = { Text(act.label) }
                            )
                        }
                    }
                } else {
                    SportsTextField(
                        value = nilOfferK,
                        onValueChange = { nilOfferK = it },
                        label = "Optional NIL Package (\$K)",
                        isNumeric = true
                    )
                }
            }

            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name.trim(),
                            pos.trim().uppercase(Locale.US),
                            classOrAge.trim(),
                            (ovrText.toIntOrNull() ?: 80).coerceIn(40, 99),
                            devLabel,
                            photoPath,
                            passYds.toIntOrNull() ?: 0,
                            passTd.toIntOrNull() ?: 0,
                            ints.toIntOrNull() ?: 0,
                            rushYds.toIntOrNull() ?: 0,
                            rushTd.toIntOrNull() ?: 0,
                            rec.toIntOrNull() ?: 0,
                            recYds.toIntOrNull() ?: 0,
                            recTd.toIntOrNull() ?: 0,
                            tkl.toIntOrNull() ?: 0,
                            sacks.toDoubleOrNull() ?: 0.0,
                            defInt.toIntOrNull() ?: 0,
                            salaryM.toDoubleOrNull() ?: 1.5,
                            yearsLeft.toIntOrNull() ?: 2,
                            capAction,
                            nilOfferK.toIntOrNull() ?: 0
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Save Player", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun MaddenCapQuickSheet(
    currentCapM: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val palette = LocalSportsPalette.current
    var capInput by rememberSaveable {
        mutableStateOf(if (currentCapM > 0.0) currentCapM.toString() else "")
    }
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
            Text(
                text = "Available Cap Space",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            SportsTextField(
                value = capInput,
                onValueChange = { capInput = it },
                label = "Cap Room (\$ Millions, e.g. 34.5)",
                isNumeric = true
            )
            Button(
                onClick = { onSave(capInput.toDoubleOrNull() ?: 0.0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Save Cap Space", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

private fun mergeUnifiedRoster(
    activeGame: GameTitle,
    nilList: List<NilValuationEntity>,
    maddenList: List<MaddenPlayerContractEntity>,
    statsList: List<PlayerStatLineEntity>
): List<UnifiedRosterPlayer> {
    val statByName = statsList.associateBy { it.playerName.trim().lowercase(Locale.US) }
    val consumedStatIds = mutableSetOf<Long>()
    val result = mutableListOf<UnifiedRosterPlayer>()

    if (activeGame == GameTitle.MADDEN_27) {
        maddenList.forEach { c ->
            val st = statByName[c.fullName.trim().lowercase(Locale.US)]
            if (st != null) consumedStatIds += st.id
            val devText = when (c.devTrait) {
                MaddenDevTrait.X_FACTOR -> "X-Factor"
                MaddenDevTrait.SUPERSTAR -> "Superstar"
                MaddenDevTrait.STAR -> "Star"
                MaddenDevTrait.NORMAL -> "Normal"
            }
            result += UnifiedRosterPlayer(
                key = "madden_${c.id}",
                name = c.fullName,
                position = c.position.uppercase(Locale.US),
                classOrAge = "${c.age} yrs",
                overall = c.overallRating,
                devLabel = devText,
                statSummary = st?.let(::formatStatSummary).orEmpty(),
                photoPath = st?.photoPath.orEmpty(),
                maddenContract = c,
                statEntity = st
            )
        }
    } else {
        nilList.forEach { n ->
            val st = statByName[n.athleteName.trim().lowercase(Locale.US)]
            if (st != null) consumedStatIds += st.id
            val parsedOvr = Regex("(\\d{2})").find(n.overallOrStarLabel)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: Regex("(\\d{2})").find(st?.honorsOrNotes.orEmpty())?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: 80
            val parts = n.overallOrStarLabel.split("•").map { it.trim() }
            val parsedClass = st?.classOrAgeLabel?.takeIf { it.isNotBlank() }
                ?: parts.getOrNull(1)
                ?: if (n.isReturningPlayer) "JR" else "FR"
            val parsedDev = parts.getOrNull(2) ?: "Star"
            result += UnifiedRosterPlayer(
                key = "cfb_${n.id}",
                name = n.athleteName,
                position = n.position.uppercase(Locale.US),
                classOrAge = parsedClass,
                overall = parsedOvr,
                devLabel = parsedDev,
                statSummary = st?.let(::formatStatSummary).orEmpty(),
                photoPath = st?.photoPath.orEmpty(),
                cfbNil = n,
                statEntity = st
            )
        }
    }

    // Include any standalone PlayerStatLineEntity rows not yet in NilValuation / MaddenContract
    statsList.filter { it.id !in consumedStatIds }.forEach { st ->
        val parsedOvr = Regex("(\\d{2})").find(st.honorsOrNotes)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 82
        val parsedDev = st.honorsOrNotes.substringAfter("•", "Star").trim().ifBlank { "Star" }
        result += UnifiedRosterPlayer(
            key = "stat_${st.id}",
            name = st.playerName,
            position = st.position.uppercase(Locale.US),
            classOrAge = st.classOrAgeLabel,
            overall = parsedOvr,
            devLabel = parsedDev,
            statSummary = formatStatSummary(st),
            photoPath = st.photoPath,
            statEntity = st
        )
    }

    return result.sortedByDescending { it.overall }
}

private fun formatStatSummary(s: PlayerStatLineEntity): String {
    val chunks = mutableListOf<String>()
    if (s.passYards > 0 || s.passTouchdowns > 0) {
        chunks += "${s.passYards} PASS YDS • ${s.passTouchdowns} TD • ${s.interceptionsThrown} INT"
    }
    if (s.rushYards > 0 || s.rushTouchdowns > 0) {
        chunks += "${s.rushYards} RUSH YDS • ${s.rushTouchdowns} TD"
    }
    if (s.receptions > 0 || s.receivingYards > 0) {
        chunks += "${s.receptions} REC • ${s.receivingYards} YDS • ${s.receivingTouchdowns} TD"
    }
    if (s.totalTackles > 0 || s.sacksTenths > 0 || s.defensiveInterceptions > 0) {
        val sk = String.format(Locale.US, "%.1f", s.sacksTenths / 10.0)
        chunks += "${s.totalTackles} TKL • $sk SK • ${s.defensiveInterceptions} INT"
    }
    return chunks.joinToString("  |  ")
}

@Composable
internal fun EmptyRosterPrompt(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onAddClick: () -> Unit
) {
    DynastyEmptyStateCard(
        title = title,
        subtitle = subtitle,
        ctaLabel = ctaLabel,
        onCtaClick = onAddClick
    )
}
