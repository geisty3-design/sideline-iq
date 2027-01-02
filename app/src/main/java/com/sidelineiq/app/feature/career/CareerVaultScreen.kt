package com.sidelineiq.app.feature.career

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.sidelineiq.app.core.designsystem.SidelineCardElevated
import com.sidelineiq.app.core.designsystem.SidelineHapticCue
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.designsystem.VisualGaugeRing
import com.sidelineiq.app.core.designsystem.VisualStatBar
import com.sidelineiq.app.core.media.SidelineHeroCoverBanner
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import com.sidelineiq.app.data.local.entity.CustomSpreadsheetRowEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.domain.career.CareerSpreadsheetEngine
import com.sidelineiq.app.domain.career.SpreadsheetWorkbookTab
import kotlinx.coroutines.launch

@Composable
fun CareerVaultFullScreen(
    contentPadding: PaddingValues,
    state: CareerVaultUiState,
    onSelectTab: (CareerVaultDeckTab) -> Unit,
    onSelectStatusFilter: (String?) -> Unit,
    onSelectStatFilter: (StatCategoryFilter) -> Unit,
    onSelectWorkbookTab: (SpreadsheetWorkbookTab) -> Unit,
    onSelectCustomSheetName: (String) -> Unit,
    onSaveCampaign: (Long, String, String, String, String, String, Int, String, String, String, String) -> Unit,
    onUpdateCampaignCoverPhoto: (GamingCampaignEntity, String) -> Unit,
    onUpdatePlayerStatPhoto: (PlayerStatLineEntity, String) -> Unit,
    onActivateCampaignOnSideline: (GamingCampaignEntity) -> Unit,
    onDeleteCampaign: (GamingCampaignEntity) -> Unit,
    onSaveSeasonRecord: (Long, Int, String, Int, Int, Int, Int, Int, Int, Int, String, Boolean, String, String) -> Unit,
    onDeleteSeasonRecord: (DynastySeasonRecordEntity) -> Unit,
    onSavePlayerStatLine: (PlayerStatLineEntity) -> Unit,
    onQuickBumpStat: (PlayerStatLineEntity, Int, Int, Int, Int, Int, Int, Int, Int, Int) -> Unit,
    onDeletePlayerStatLine: (PlayerStatLineEntity) -> Unit,
    onSaveCustomSheetRow: (Long, String, String, String, String, String, String, String, Boolean) -> Unit,
    onDeleteCustomSheetRow: (CustomSpreadsheetRowEntity) -> Unit,
    onExportActiveCsv: () -> Unit,
    onImportCustomCsv: (String) -> Unit,
    onCopyTsvToClipboard: (Boolean) -> Unit,
    onOpenGoogleSheet: (String) -> Unit,
    onSaveGoogleSheetUrl: (String) -> Unit
) {
    val sum = state.summary
    val recordCompact = buildString {
        append("${sum.allTimeWins}-${sum.allTimeLosses}")
        if (sum.allTimeTies > 0) append("-${sum.allTimeTies}")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, SidelineCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultStatPill("Games / Saves", "${sum.totalCampaigns}", CfbEmerald, Modifier.weight(1f))
                VaultStatPill("All-Time W-L", recordCompact, Color.White, Modifier.weight(1.2f))
                VaultStatPill("Titles", "${sum.totalChampionships}", TacticalAmber, Modifier.weight(0.9f))
                VaultStatPill("Stat Cards", "${sum.totalStatLinesLogged}", MaddenElectricBlue, Modifier.weight(1f))
            }
        }

        CareerVaultBottomThumbDeck(
            state = state,
            onSelectTab = onSelectTab,
            onSelectStatusFilter = onSelectStatusFilter,
            onSelectStatFilter = onSelectStatFilter,
            onSelectWorkbookTab = onSelectWorkbookTab,
            onSelectCustomSheetName = onSelectCustomSheetName,
            onSaveCampaign = onSaveCampaign,
            onUpdateCampaignCoverPhoto = onUpdateCampaignCoverPhoto,
            onUpdatePlayerStatPhoto = onUpdatePlayerStatPhoto,
            onActivateCampaignOnSideline = onActivateCampaignOnSideline,
            onDeleteCampaign = onDeleteCampaign,
            onSaveSeasonRecord = onSaveSeasonRecord,
            onDeleteSeasonRecord = onDeleteSeasonRecord,
            onSavePlayerStatLine = onSavePlayerStatLine,
            onQuickBumpStat = onQuickBumpStat,
            onDeletePlayerStatLine = onDeletePlayerStatLine,
            onSaveCustomSheetRow = onSaveCustomSheetRow,
            onDeleteCustomSheetRow = onDeleteCustomSheetRow,
            onExportActiveCsv = onExportActiveCsv,
            onImportCustomCsv = onImportCustomCsv,
            onCopyTsvToClipboard = onCopyTsvToClipboard,
            onOpenGoogleSheet = onOpenGoogleSheet,
            onSaveGoogleSheetUrl = onSaveGoogleSheetUrl
        )
    }
}

@Composable
private fun VaultStatPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SidelineCardElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = HudMutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ColumnScope.CareerVaultTopReadOnlyHud(state: CareerVaultUiState) {
    val sum = state.summary
    val recordCompact = buildString {
        append("${sum.allTimeWins}-${sum.allTimeLosses}")
        if (sum.allTimeTies > 0) append("-${sum.allTimeTies}")
    }
    val grid = state.activeGrid
    val netDiff = sum.totalPointsFor - sum.totalPointsAgainst

    DynastyDashboardTeamHeaderCard(
        crestImagePath = state.campaigns.firstOrNull { it.coverImagePath.isNotBlank() }?.coverImagePath.orEmpty(),
        crestMonogram = "${sum.totalChampionships}🏆",
        leagueBadge = "DYNASTY DASHBOARD VAULT • ${sum.totalCampaigns} SAVES • ${sum.totalSeasonsLogged} SEASONS",
        teamHeadline = "Record $recordCompact (${sum.careerWinPct}%) • ${sum.totalChampionships} Titles",
        ovrLabel = "${sum.careerWinPct}%",
        offLabel = "${sum.totalPointsFor}PF",
        defLabel = "${sum.totalPointsAgainst}PA",
        capOrNilPill = "${grid.rows.size} ROWS",
        gaugeValueText = "${sum.careerWinPct}%",
        gaugeCaption = "Win %",
        gaugeProgress = (sum.careerWinPct / 100.0).toFloat(),
        accentColor = CfbEmerald
    )

    DynastyDashboardBentoStatRow(
        metrics = listOf(
            DdBentoMetric("ACTIVE", "${sum.activeCampaignsCount}", CfbEmerald),
            DdBentoMetric("TITLES", "${sum.totalChampionships}", TacticalAmber),
            DdBentoMetric("NET PTS", if (netDiff >= 0) "+$netDiff" else "$netDiff", MaddenElectricBlue),
            DdBentoMetric("STATS", "${sum.totalStatLinesLogged}", CfbEmerald)
        )
    )

    HudReadoutCard(
        title = "SHEET: ${grid.sheetTitle.uppercase()} (${grid.rows.size}×${grid.headers.size})",
        badgeText = "CSV / SHEETS",
        primaryValue = "${sum.totalStatLinesLogged} STAT LINES",
        secondaryLine = sum.topStatLeaderHeadline,
        accentColor = MaddenElectricBlue
    )
}

@Composable
fun ColumnScope.CareerVaultBottomThumbDeck(
    state: CareerVaultUiState,
    onSelectTab: (CareerVaultDeckTab) -> Unit,
    onSelectStatusFilter: (String?) -> Unit,
    onSelectStatFilter: (StatCategoryFilter) -> Unit,
    onSelectWorkbookTab: (SpreadsheetWorkbookTab) -> Unit,
    onSelectCustomSheetName: (String) -> Unit,
    onSaveCampaign: (Long, String, String, String, String, String, Int, String, String, String, String) -> Unit,
    onUpdateCampaignCoverPhoto: (GamingCampaignEntity, String) -> Unit,
    onUpdatePlayerStatPhoto: (PlayerStatLineEntity, String) -> Unit,
    onActivateCampaignOnSideline: (GamingCampaignEntity) -> Unit,
    onDeleteCampaign: (GamingCampaignEntity) -> Unit,
    onSaveSeasonRecord: (Long, Int, String, Int, Int, Int, Int, Int, Int, Int, String, Boolean, String, String) -> Unit,
    onDeleteSeasonRecord: (DynastySeasonRecordEntity) -> Unit,
    onSavePlayerStatLine: (PlayerStatLineEntity) -> Unit,
    onQuickBumpStat: (PlayerStatLineEntity, Int, Int, Int, Int, Int, Int, Int, Int, Int) -> Unit,
    onDeletePlayerStatLine: (PlayerStatLineEntity) -> Unit,
    onSaveCustomSheetRow: (Long, String, String, String, String, String, String, String, Boolean) -> Unit,
    onDeleteCustomSheetRow: (CustomSpreadsheetRowEntity) -> Unit,
    onExportActiveCsv: () -> Unit,
    onImportCustomCsv: (String) -> Unit,
    onCopyTsvToClipboard: (Boolean) -> Unit,
    onOpenGoogleSheet: (String) -> Unit,
    onSaveGoogleSheetUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingCampaign by remember { mutableStateOf<GamingCampaignEntity?>(null) }
    var showCampaignSheet by rememberSaveable { mutableStateOf(false) }
    var coverTargetCampaign by remember { mutableStateOf<GamingCampaignEntity?>(null) }

    var preselectedCampaignIdForSeason by rememberSaveable { mutableStateOf<Long?>(null) }
    var showSeasonSheet by rememberSaveable { mutableStateOf(false) }

    var editingStatLine by remember { mutableStateOf<PlayerStatLineEntity?>(null) }
    var showStatSheet by rememberSaveable { mutableStateOf(false) }
    var headshotTargetStat by remember { mutableStateOf<PlayerStatLineEntity?>(null) }

    var editingCustomRow by remember { mutableStateOf<CustomSpreadsheetRowEntity?>(null) }
    var showCustomRowSheet by rememberSaveable { mutableStateOf(false) }
    var showGoogleSheetUrlEditor by rememberSaveable { mutableStateOf(false) }
    var importTargetSheetName by rememberSaveable { mutableStateOf(state.activeCustomSheetName) }

    // [W006.6] Zero-permission Android 18 Photo Picker for 1-tap Campaign Cover Art
    val cardCoverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = coverTargetCampaign
        if (uri != null && target != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(context, uri, "campaign_cover")?.let { savedPath ->
                    onUpdateCampaignCoverPhoto(target, savedPath)
                }
            }
        }
    }

    // [W006.6] Zero-permission Android 18 Photo Picker for 1-tap Player Trading-Card Headshots
    val playerHeadshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = headshotTargetStat
        if (uri != null && target != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(context, uri, "player_headshot")?.let { savedPath ->
                    onUpdatePlayerStatPhoto(target, savedPath)
                }
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .systemGestureExclusion(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CareerVaultDeckTab.entries.forEach { tab ->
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
                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else SidelineCardBorder),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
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

    state.actionBanner?.let { msg ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, CfbEmerald),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall,
                color = CfbEmerald,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )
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
            CareerVaultDeckTab.GAMING_AND_DYNASTY_LIST -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "+ Add Game / Dynasty",
                        subLabel = "Cover Art + Career",
                        onClick = {
                            editingCampaign = null
                            showCampaignSheet = true
                        },
                        modifier = Modifier.weight(1f),
                        containerColor = CfbEmerald,
                        contentColor = Color.Black,
                        hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                    )
                    BigThumbButton(
                        text = "+ Log Season W-L",
                        subLabel = "Record, Bowl, Title",
                        onClick = {
                            preselectedCampaignIdForSeason = state.campaigns.firstOrNull()?.id
                            showSeasonSheet = true
                        },
                        modifier = Modifier.weight(1f),
                        containerColor = TacticalAmber,
                        contentColor = Color.Black
                    )
                }

                val statuses = listOf(null to "All Saves", "ACTIVE" to "Active", "ONLINE LEAGUE" to "Online", "BACKLOG" to "Backlog", "HALL OF FAME" to "Hall of Fame")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .systemGestureExclusion(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statuses.forEach { (code, label) ->
                        val selected = state.statusFilter == code
                        OutlinedButton(
                            onClick = { onSelectStatusFilter(code) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) TacticalAmber else SidelineCard,
                                contentColor = if (selected) Color.Black else HudMutedText
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (state.filteredCampaigns.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SidelineHeroCoverBanner(
                                imagePath = "",
                                title = "Your Picture-Based Gaming & Dynasty Gallery",
                                subtitleBadge = "CLEAN SLATE • ADD COVER PHOTOS & SCREENSHOTS",
                                accentColor = CfbEmerald
                            )
                            Text(
                                "Track every CFB 27 Dynasty, Madden 27 Franchise, online league, and your entire gaming rotation with custom cover photos, stadium screenshots, year-by-year W-L history, and trophy counts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HudMutedText
                            )
                        }
                    }
                }

                state.filteredCampaigns.forEach { camp ->
                    val campSeasons = state.seasonRecords.filter { it.campaignId == camp.id }
                    val w = campSeasons.sumOf { it.wins }
                    val l = campSeasons.sumOf { it.losses }
                    val t = campSeasons.sumOf { it.ties }
                    val titles = campSeasons.count { it.wonChampionship }
                    val totalG = w + l + t
                    val winFrac = if (totalG > 0) w.toFloat() / totalG.toFloat() else 0.05f
                    val canActivateSideline = camp.linkedSidelineGameName.isNotBlank() ||
                        camp.gameName.contains("CFB", ignoreCase = true) ||
                        camp.gameName.contains("College", ignoreCase = true) ||
                        camp.gameName.contains("Madden", ignoreCase = true)
                    val cardAccent = if (camp.gameName.contains("Madden", ignoreCase = true)) MaddenElectricBlue else CfbEmerald

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.2.dp, if (camp.statusLabel == "ACTIVE") cardAccent else SidelineCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // [W006.6] Picture-Based Hero Cover Banner on every Gaming / Dynasty Save Card!
                            SidelineHeroCoverBanner(
                                imagePath = camp.coverImagePath,
                                title = "${camp.campaignTitle} — ${camp.teamOrCharacterName}",
                                subtitleBadge = "${camp.gameName.uppercase()} • ${camp.statusLabel} • YR ${camp.currentSeasonYear}",
                                accentColor = cardAccent
                            )

                            VisualStatBar(
                                label = "All-Time Save Record (${campSeasons.size} Seasons)",
                                valueLabel = "${w}-${l}${if (t > 0) "-$t" else ""}${if (titles > 0) " • ${titles}×🏆" else ""}",
                                fraction = winFrac,
                                barColor = cardAccent
                            )

                            if (camp.coachOrHandleName.isNotBlank() || camp.difficultyOrSliders.isNotBlank()) {
                                Text(
                                    text = listOfNotNull(
                                        camp.coachOrHandleName.takeIf { it.isNotBlank() }?.let { "Coach: $it" },
                                        camp.difficultyOrSliders.takeIf { it.isNotBlank() }?.let { "Sliders: $it" }
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudMutedText
                                )
                            }

                            if (camp.careerNotesAndGoals.isNotBlank()) {
                                Text(
                                    text = camp.careerNotesAndGoals,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White
                                )
                            }

                            campSeasons.forEach { sr ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(OledTrueBlack, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${sr.seasonYear} ${sr.teamName}: ${sr.wins}-${sr.losses}${if (sr.ties > 0) "-${sr.ties}" else ""} (Conf ${sr.confWins}-${sr.confLosses}) • ${sr.pointsFor}-${sr.pointsAgainst} pts${if (sr.postseasonResult.isNotBlank()) " • ${sr.postseasonResult}" else ""}${if (sr.wonChampionship) " 🏆" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedButton(
                                        onClick = { onDeleteSeasonRecord(sr) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("×", color = AlertCrimson, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        coverTargetCampaign = camp
                                        cardCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                                ) {
                                    Text("📷 Cover", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                                }
                                OutlinedButton(
                                    onClick = {
                                        preselectedCampaignIdForSeason = camp.id
                                        showSeasonSheet = true
                                    }
                                ) {
                                    Text("+ Season", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                                }
                                if (canActivateSideline) {
                                    OutlinedButton(
                                        onClick = { onActivateCampaignOnSideline(camp) }
                                    ) {
                                        Text("Use on Sideline", style = MaterialTheme.typography.labelSmall, color = CfbEmerald)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        editingCampaign = camp
                                        showCampaignSheet = true
                                    }
                                ) {
                                    Text("Edit", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = { onDeleteCampaign(camp) }) {
                                    Text("Del", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                                }
                            }
                        }
                    }
                }
            }

            CareerVaultDeckTab.PLAYER_AND_GAME_STATS -> {
                BigThumbButton(
                    text = "+ Add Player Trading-Card Stat Line",
                    subLabel = "Photo + Passing, Rushing, Receiving & Defense",
                    onClick = {
                        editingStatLine = null
                        showStatSheet = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaddenElectricBlue,
                    contentColor = Color.Black,
                    hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .systemGestureExclusion(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatCategoryFilter.entries.forEach { filt ->
                        val selected = state.statFilter == filt
                        OutlinedButton(
                            onClick = { onSelectStatFilter(filt) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) MaddenElectricBlue else SidelineCard,
                                contentColor = if (selected) Color.Black else HudMutedText
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                        ) {
                            Text(filt.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                // Dynasty Dashboard Signature Feature: Compare up to 3 Player Stat Trading Cards Side-by-Side
                DynastyDashboardThreePlayerCompareCard(
                    sectionTitle = "Compare Stat Cards (Yds / TDs / Impact)",
                    players = state.filteredStats.map { st ->
                        val totalYds = st.passYards + st.rushYards + st.receivingYards
                        val totalTds = st.passTouchdowns + st.rushTouchdowns + st.receivingTouchdowns
                        val defPlay = st.totalTackles + (st.sacksTenths / 10.0) + (st.defensiveInterceptions * 5.0)
                        DdComparablePlayer(
                            idKey = "stat_${st.id}",
                            fullName = st.playerName,
                            positionTag = st.position,
                            avatarPath = st.photoPath,
                            badgeMonogram = st.position.take(3),
                            metric1Label = if (totalYds > 0) "Tot Yds" else "Tackles",
                            metric1Numeric = if (totalYds > 0) totalYds.toDouble() else st.totalTackles.toDouble(),
                            metric1Display = if (totalYds > 0) "$totalYds yds" else "${st.totalTackles} tkl",
                            metric2Label = if (totalTds > 0 || totalYds > 0) "Tot TDs" else "Sacks",
                            metric2Numeric = if (totalTds > 0 || totalYds > 0) totalTds.toDouble() else st.sacksTenths / 10.0,
                            metric2Display = if (totalTds > 0 || totalYds > 0) "$totalTds TD" else "${st.sacksTenths / 10.0} sk",
                            metric3Label = "Games",
                            metric3Numeric = if (defPlay > 0 && totalYds == 0) defPlay else st.gamesPlayed.toDouble(),
                            metric3Display = "${st.gamesPlayed} GP"
                        )
                    },
                    accentColor = MaddenElectricBlue
                )

                if (state.filteredStats.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SidelineHeroCoverBanner(
                                imagePath = "",
                                title = "Player Trading Cards & Box-Score Vault",
                                subtitleBadge = "ADD PHOTOS OR SNAP TV STATS WITH 5× OCR",
                                accentColor = MaddenElectricBlue,
                                height = 82.dp
                            )
                            Text(
                                text = "Log QBs, RBs, WRs, defenders, or single-game box scores with custom player photos & visual stat bars—or snap your TV stat screen with 5× TV OCR!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HudMutedText
                            )
                        }
                    }
                }

                val campMap = state.campaigns.associateBy { it.id }
                state.filteredStats.forEach { st ->
                    val saveTag = st.campaignId?.let { campMap[it]?.campaignTitle } ?: st.campaignTag.ifBlank { "Independent" }
                    val nflRtg = CareerSpreadsheetEngine.computeNflPasserRating(
                        st.passCompletions, st.passAttempts, st.passYards, st.passTouchdowns, st.interceptionsThrown
                    )
                    val cfbEff = CareerSpreadsheetEngine.computeCfbPassEfficiency(
                        st.passCompletions, st.passAttempts, st.passYards, st.passTouchdowns, st.interceptionsThrown
                    )
                    val cmpPct = CareerSpreadsheetEngine.computeCompletionPct(st.passCompletions, st.passAttempts)
                    val ypc = CareerSpreadsheetEngine.computeYardsPerAttempt(st.rushYards, st.rushAttempts)
                    val ypr = CareerSpreadsheetEngine.computeYardsPerAttempt(st.receivingYards, st.receptions)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.2.dp, MaddenElectricBlue.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // [W006.6] Circular Player Trading-Card Avatar with custom photo or neon position emblem!
                                SidelineTradingCardAvatar(
                                    imagePath = st.photoPath,
                                    monogramText = st.position,
                                    accentColor = MaddenElectricBlue,
                                    size = 54.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$saveTag • ${st.seasonYear} (${st.scopeLabel}) • ${st.gamesPlayed} GP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TacticalAmber
                                    )
                                    Text(
                                        text = "${st.playerName} (${st.position}${if (st.classOrAgeLabel.isNotBlank()) " • ${st.classOrAgeLabel}" else ""})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            headshotTargetStat = st
                                            playerHeadshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                                    ) { Text("📷", style = MaterialTheme.typography.labelSmall) }
                                    OutlinedButton(
                                        onClick = {
                                            editingStatLine = st
                                            showStatSheet = true
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
                                    OutlinedButton(
                                        onClick = { onDeletePlayerStatLine(st) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) { Text("Del", style = MaterialTheme.typography.labelSmall, color = AlertCrimson) }
                                }
                            }

                            if (st.passAttempts > 0 || st.passYards != 0 || st.passTouchdowns > 0) {
                                VisualStatBar(
                                    label = "PASS ${st.passCompletions}/${st.passAttempts} ($cmpPct%) • NFL Rtg $nflRtg • CFB Eff $cfbEff",
                                    valueLabel = "${st.passYards} yds • ${st.passTouchdowns} TD / ${st.interceptionsThrown} INT",
                                    fraction = st.passYards / 4500f,
                                    barColor = MaddenElectricBlue
                                )
                            }
                            if (st.rushAttempts > 0 || st.rushYards != 0 || st.rushTouchdowns > 0) {
                                VisualStatBar(
                                    label = "RUSH ${st.rushAttempts} car ($ypc YPC)",
                                    valueLabel = "${st.rushYards} yds • ${st.rushTouchdowns} TD",
                                    fraction = st.rushYards / 1600f,
                                    barColor = CfbEmerald
                                )
                            }
                            if (st.receptions > 0 || st.receivingYards != 0 || st.receivingTouchdowns > 0) {
                                VisualStatBar(
                                    label = "REC ${st.receptions} catches ($ypr YPR)",
                                    valueLabel = "${st.receivingYards} yds • ${st.receivingTouchdowns} TD",
                                    fraction = st.receivingYards / 1600f,
                                    barColor = Color(0xFF38BDF8)
                                )
                            }
                            if (st.totalTackles > 0 || st.sacksTenths > 0 || st.defensiveInterceptions > 0 || st.fieldGoalsAttempted > 0) {
                                VisualStatBar(
                                    label = "DEF/ST ${st.tacklesForLoss} TFL • ${st.defensiveInterceptions} INT • ${st.forcedFumbles} FF${if (st.fieldGoalsAttempted > 0) " • ${st.fieldGoalsMade}/${st.fieldGoalsAttempted} FG" else ""}",
                                    valueLabel = "${st.totalTackles} TKL • ${CareerSpreadsheetEngine.formatSacksTenths(st.sacksTenths)} Sacks",
                                    fraction = (st.totalTackles + (st.sacksTenths / 2f)) / 120f,
                                    barColor = TacticalAmber
                                )
                            }
                            if (st.honorsOrNotes.isNotBlank()) {
                                Text(text = st.honorsOrNotes, style = MaterialTheme.typography.labelSmall, color = HudMutedText)
                            }

                            // 1-Thumb Live Stat Increment Strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(onClick = { onQuickBumpStat(st, 25, 0, 0, 0, 0, 0, 0, 0, 0) }) {
                                    Text("+25 PassY", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = { onQuickBumpStat(st, 0, 1, 0, 0, 0, 0, 0, 0, 0) }) {
                                    Text("+1 PassTD", style = MaterialTheme.typography.labelSmall, color = MaddenElectricBlue)
                                }
                                OutlinedButton(onClick = { onQuickBumpStat(st, 0, 0, 10, 0, 0, 0, 0, 0, 0) }) {
                                    Text("+10 RushY", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = { onQuickBumpStat(st, 0, 0, 0, 1, 0, 0, 0, 0, 0) }) {
                                    Text("+1 RushTD", style = MaterialTheme.typography.labelSmall, color = CfbEmerald)
                                }
                                OutlinedButton(onClick = { onQuickBumpStat(st, 0, 0, 0, 0, 15, 1, 0, 0, 0) }) {
                                    Text("+15y/+1 RecTD", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = { onQuickBumpStat(st, 0, 0, 0, 0, 0, 0, 1, 0, 0) }) {
                                    Text("+1 TKL", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = { onQuickBumpStat(st, 0, 0, 0, 0, 0, 0, 0, 10, 0) }) {
                                    Text("+1.0 Sack", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                                }
                                OutlinedButton(onClick = { onQuickBumpStat(st, 0, 0, 0, 0, 0, 0, 0, 0, 1) }) {
                                    Text("+1 DefINT", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                                }
                            }
                        }
                    }
                }
            }

            CareerVaultDeckTab.SPREADSHEET_STUDIO -> {
                // Workbook Selector Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .systemGestureExclusion(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpreadsheetWorkbookTab.entries.forEach { wb ->
                        val selected = state.selectedWorkbookTab == wb
                        OutlinedButton(
                            onClick = { onSelectWorkbookTab(wb) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selected) CfbEmerald else SidelineCard,
                                contentColor = if (selected) Color.Black else Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(wb.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 1-Thumb CSV / Google Sheets Export & Sync Toolbar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "Export .CSV",
                        subLabel = "Excel / Google Sheets",
                        onClick = onExportActiveCsv,
                        modifier = Modifier.weight(1f),
                        containerColor = CfbEmerald,
                        contentColor = Color.Black,
                        hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                    )
                    BigThumbButton(
                        text = "Copy TSV Rows",
                        subLabel = "Paste into Sheet A2",
                        onClick = { onCopyTsvToClipboard(false) },
                        modifier = Modifier.weight(1f),
                        containerColor = MaddenElectricBlue,
                        contentColor = Color.Black
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "Open My Google Sheet",
                        subLabel = "Master 4-Tab Workbook",
                        onClick = { onOpenGoogleSheet(state.googleSheetUrl) },
                        modifier = Modifier.weight(1.2f),
                        containerColor = TacticalAmber,
                        contentColor = Color.Black
                    )
                    BigThumbButton(
                        text = "Import .CSV",
                        subLabel = "Into Custom Sheet",
                        onClick = { onImportCustomCsv(importTargetSheetName.ifBlank { "Imported CSV" }) },
                        modifier = Modifier.weight(0.9f),
                        containerColor = SidelineCard,
                        contentColor = Color.White
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopyTsvToClipboard(true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy TSV (With Headers)", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { showGoogleSheetUrlEditor = !showGoogleSheetUrlEditor },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Set Google Sheet Link", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                    }
                }

                if (showGoogleSheetUrlEditor) {
                    var urlDraft by remember(state.googleSheetUrl) { mutableStateOf(state.googleSheetUrl) }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, TacticalAmber),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SidelineTextField(
                                value = urlDraft,
                                onValueChange = { urlDraft = it },
                                label = "Your Google Sheet URL"
                            )
                            BigThumbButton(
                                text = "Save Google Sheet Link",
                                onClick = {
                                    onSaveGoogleSheetUrl(urlDraft)
                                    showGoogleSheetUrlEditor = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = CfbEmerald,
                                contentColor = Color.Black
                            )
                        }
                    }
                }

                if (state.selectedWorkbookTab == SpreadsheetWorkbookTab.CUSTOM_FREEFORM) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SidelineTextField(
                            value = importTargetSheetName,
                            onValueChange = {
                                importTargetSheetName = it
                                onSelectCustomSheetName(it)
                            },
                            label = "Custom Sheet Name",
                            modifier = Modifier.weight(1.3f)
                        )
                        BigThumbButton(
                            text = "+ Add Row",
                            onClick = {
                                editingCustomRow = null
                                showCustomRowSheet = true
                            },
                            modifier = Modifier.weight(0.9f),
                            containerColor = TacticalAmber,
                            contentColor = Color.Black
                        )
                    }

                    if (state.availableCustomSheetNames.size > 1) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            state.availableCustomSheetNames.forEach { name ->
                                OutlinedButton(onClick = {
                                    importTargetSheetName = name
                                    onSelectCustomSheetName(name)
                                }) {
                                    Text(name, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Interactive Scrollable Spreadsheet Grid
                InteractiveSpreadsheetGridCard(grid = state.activeGrid)

                if (state.selectedWorkbookTab == SpreadsheetWorkbookTab.CUSTOM_FREEFORM && state.customRowsForActiveSheet.isNotEmpty()) {
                    state.customRowsForActiveSheet.forEach { cRow ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SidelineCard, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (cRow.isHeaderRow) "[HEADERS] " else ""}${listOf(cRow.colA, cRow.colB, cRow.colC, cRow.colD).filter { it.isNotBlank() }.joinToString(" | ")}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        editingCustomRow = cRow
                                        showCustomRowSheet = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("Edit", style = MaterialTheme.typography.labelSmall) }
                                OutlinedButton(
                                    onClick = { onDeleteCustomSheetRow(cRow) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("×", style = MaterialTheme.typography.labelSmall, color = AlertCrimson) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCampaignSheet) {
        AddOrEditCampaignSheet(
            existing = editingCampaign,
            onDismiss = { showCampaignSheet = false },
            onSave = { id, title, game, linked, team, coach, yr, status, diff, notes, coverPath ->
                onSaveCampaign(id, title, game, linked, team, coach, yr, status, diff, notes, coverPath)
                showCampaignSheet = false
            }
        )
    }

    if (showSeasonSheet) {
        AddSeasonRecordSheet(
            campaigns = state.campaigns,
            preselectedCampaignId = preselectedCampaignIdForSeason,
            onDismiss = { showSeasonSheet = false },
            onSave = { campId, yr, team, w, l, t, cw, cl, pf, pa, post, champ, rank, notes ->
                onSaveSeasonRecord(campId, yr, team, w, l, t, cw, cl, pf, pa, post, champ, rank, notes)
                showSeasonSheet = false
            }
        )
    }

    if (showStatSheet) {
        AddOrEditPlayerStatSheet(
            campaigns = state.campaigns,
            existing = editingStatLine,
            onDismiss = { showStatSheet = false },
            onSave = { entity ->
                onSavePlayerStatLine(entity)
                showStatSheet = false
            }
        )
    }

    if (showCustomRowSheet) {
        AddOrEditCustomSpreadsheetRowSheet(
            sheetName = importTargetSheetName.ifBlank { state.activeCustomSheetName },
            existing = editingCustomRow,
            onDismiss = { showCustomRowSheet = false },
            onSave = { id, sName, a, b, c, d, e, f, isHeader ->
                onSaveCustomSheetRow(id, sName, a, b, c, d, e, f, isHeader)
                showCustomRowSheet = false
            }
        )
    }
}

@Composable
private fun InteractiveSpreadsheetGridCard(
    grid: com.sidelineiq.app.domain.career.SpreadsheetTableGrid
) {
    val horizScroll = rememberScrollState()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = OledTrueBlack,
        border = BorderStroke(1.2.dp, SidelineCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .horizontalScroll(horizScroll)
                .padding(8.dp)
        ) {
            // Frozen-Style Emerald Spreadsheet Header Row
            Row(
                modifier = Modifier
                    .background( Color(0xFF0B3D2E), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
            ) {
                SpreadsheetCell(text = "#", widthDp = 42, isHeader = true)
                grid.headers.forEach { header ->
                    SpreadsheetCell(text = header, widthDp = 128, isHeader = true)
                }
            }

            if (grid.rows.isEmpty()) {
                Row(
                    modifier = Modifier
                        .background(SidelineCard)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Sheet '${grid.sheetTitle}' has 0 rows right now — add entries in the tabs or import a .CSV file.",
                        style = MaterialTheme.typography.labelSmall,
                        color = HudMutedText
                    )
                }
            } else {
                grid.rows.forEachIndexed { idx, row ->
                    val rowBg = if (idx % 2 == 0) SidelineCard else OledTrueBlack
                    Row(modifier = Modifier.background(rowBg)) {
                        SpreadsheetCell(text = "${idx + 1}", widthDp = 42, isHeader = false, muted = true)
                        grid.headers.indices.forEach { colIdx ->
                            val cellVal = row.getOrElse(colIdx) { "" }
                            SpreadsheetCell(text = cellVal, widthDp = 128, isHeader = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpreadsheetCell(
    text: String,
    widthDp: Int,
    isHeader: Boolean,
    muted: Boolean = false
) {
    Box(
        modifier = Modifier
            .width(widthDp.dp)
            .border(0.5.dp, SidelineCardBorder)
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Text(
            text = text,
            style = if (isHeader) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
            fontWeight = if (isHeader) FontWeight.ExtraBold else FontWeight.Normal,
            color = when {
                isHeader -> Color.White
                muted -> HudMutedText
                else -> MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AddOrEditCampaignSheet(
    existing: GamingCampaignEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, String, String, Int, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existing?.campaignTitle.orEmpty()) }
    var gameName by remember { mutableStateOf(existing?.gameName ?: "CFB 27") }
    var linkedGame by remember { mutableStateOf(existing?.linkedSidelineGameName ?: "CFB_27") }
    var teamName by remember { mutableStateOf(existing?.teamOrCharacterName.orEmpty()) }
    var coachName by remember { mutableStateOf(existing?.coachOrHandleName.orEmpty()) }
    var seasonYear by remember { mutableStateOf((existing?.currentSeasonYear ?: 2027).toString()) }
    var status by remember { mutableStateOf(existing?.statusLabel ?: "ACTIVE") }
    var difficulty by remember { mutableStateOf(existing?.difficultyOrSliders.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.careerNotesAndGoals.orEmpty()) }
    var coverPath by remember { mutableStateOf(existing?.coverImagePath.orEmpty()) }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(context, uri, "campaign_cover")?.let {
                    coverPath = it
                }
            }
        }
    }

    val quickGames = listOf(
        "CFB 27" to "CFB_27",
        "Madden 27" to "MADDEN_27",
        "NBA 2K" to "",
        "MLB The Show" to "",
        "EA FC" to "",
        "Other Game" to ""
    )
    val statuses = listOf("ACTIVE", "ONLINE LEAGUE", "BACKLOG", "COMPLETED", "HALL OF FAME")

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (existing == null) "ADD TO OVERALL GAMING & DYNASTY LIST" else "EDIT GAMING / DYNASTY SAVE",
                style = MaterialTheme.typography.titleMedium,
                color = CfbEmerald
            )
            SidelineHeroCoverBanner(
                imagePath = coverPath,
                title = title.ifBlank { "My Dynasty / Gaming Save" },
                subtitleBadge = "${gameName.uppercase()} • $status",
                accentColor = CfbEmerald,
                height = 84.dp
            )
            OutlinedButton(
                onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (coverPath.isBlank()) "📷 Choose Custom Cover Art / Stadium Screenshot" else "📷 Change Cover Art Photo",
                    style = MaterialTheme.typography.labelLarge,
                    color = TacticalAmber
                )
            }
            Text("Quick Game Preset (or type any game below):", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                quickGames.forEach { (gLabel, link) ->
                    OutlinedButton(onClick = {
                        if (gLabel != "Other Game") gameName = gLabel else gameName = ""
                        linkedGame = link
                    }) { Text(gLabel, style = MaterialTheme.typography.labelSmall) }
                }
            }
            SidelineTextField(value = title, onValueChange = { title = it }, label = "Save / Dynasty Name (e.g. Rebuild Dynasty / Online CFM)")
            SidelineTextField(value = gameName, onValueChange = { gameName = it }, label = "Game Title (CFB 27, Madden 27, or any game)")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = teamName, onValueChange = { teamName = it }, label = "Team / School / Character", modifier = Modifier.weight(1.2f))
                SidelineTextField(value = seasonYear, onValueChange = { seasonYear = it }, label = "Current Year", isNumeric = true, modifier = Modifier.weight(0.8f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = coachName, onValueChange = { coachName = it }, label = "Coach / Handle", modifier = Modifier.weight(1f))
                SidelineTextField(value = difficulty, onValueChange = { difficulty = it }, label = "Difficulty / Sliders", modifier = Modifier.weight(1f))
            }
            Text("Save Status:", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                statuses.forEach { st ->
                    OutlinedButton(
                        onClick = { status = st },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (status == st) CfbEmerald else SidelineCard,
                            contentColor = if (status == st) Color.Black else Color.White
                        )
                    ) { Text(st, style = MaterialTheme.typography.labelSmall) }
                }
            }
            SidelineTextField(value = notes, onValueChange = { notes = it }, label = "Goals, Rules, House Rules, or Storylines")
            BigThumbButton(
                text = "Save to My Gaming & Dynasty List",
                onClick = {
                    onSave(
                        existing?.id ?: 0L,
                        title,
                        gameName,
                        linkedGame,
                        teamName,
                        coachName,
                        seasonYear.toIntOrNull() ?: 2027,
                        status,
                        difficulty,
                        notes,
                        coverPath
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
private fun AddSeasonRecordSheet(
    campaigns: List<GamingCampaignEntity>,
    preselectedCampaignId: Long?,
    onDismiss: () -> Unit,
    onSave: (Long, Int, String, Int, Int, Int, Int, Int, Int, Int, String, Boolean, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCampId by remember { mutableStateOf(preselectedCampaignId ?: campaigns.firstOrNull()?.id ?: 0L) }
    val selectedCamp = campaigns.firstOrNull { it.id == selectedCampId }
    var year by remember(selectedCamp) { mutableStateOf((selectedCamp?.currentSeasonYear ?: 2027).toString()) }
    var team by remember(selectedCamp) { mutableStateOf(selectedCamp?.teamOrCharacterName.orEmpty()) }
    var wins by remember { mutableStateOf("0") }
    var losses by remember { mutableStateOf("0") }
    var ties by remember { mutableStateOf("0") }
    var confW by remember { mutableStateOf("0") }
    var confL by remember { mutableStateOf("0") }
    var pf by remember { mutableStateOf("0") }
    var pa by remember { mutableStateOf("0") }
    var postseason by remember { mutableStateOf("") }
    var wonChamp by remember { mutableStateOf(false) }
    var rankNote by remember { mutableStateOf("") }
    var awardsNote by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("LOG SEASON RECORD & POSTSEASON", style = MaterialTheme.typography.titleMedium, color = TacticalAmber)
            if (campaigns.isEmpty()) {
                Text(
                    "Add at least one save in '+ Add Game / Dynasty' first so seasons link to that career!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlertCrimson
                )
            } else {
                Text("Select Save / Dynasty:", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    campaigns.forEach { c ->
                        OutlinedButton(
                            onClick = { selectedCampId = c.id },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedCampId == c.id) TacticalAmber else SidelineCard,
                                contentColor = if (selectedCampId == c.id) Color.Black else Color.White
                            )
                        ) { Text(c.campaignTitle, style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SidelineTextField(value = year, onValueChange = { year = it }, label = "Season Year", isNumeric = true, modifier = Modifier.weight(0.8f))
                    SidelineTextField(value = team, onValueChange = { team = it }, label = "Team Name", modifier = Modifier.weight(1.2f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SidelineTextField(value = wins, onValueChange = { wins = it }, label = "Wins", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = losses, onValueChange = { losses = it }, label = "Losses", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = ties, onValueChange = { ties = it }, label = "Ties", isNumeric = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SidelineTextField(value = confW, onValueChange = { confW = it }, label = "Conf/Div W", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = confL, onValueChange = { confL = it }, label = "Conf/Div L", isNumeric = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SidelineTextField(value = pf, onValueChange = { pf = it }, label = "Points For", isNumeric = true, modifier = Modifier.weight(1f))
                    SidelineTextField(value = pa, onValueChange = { pa = it }, label = "Points Against", isNumeric = true, modifier = Modifier.weight(1f))
                }
                SidelineTextField(value = postseason, onValueChange = { postseason = it }, label = "Postseason / Bowl / Playoff / Super Bowl Result")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Won National Title / Super Bowl / Championship?", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = wonChamp, onCheckedChange = { wonChamp = it })
                }
                SidelineTextField(value = rankNote, onValueChange = { rankNote = it }, label = "Recruiting Class Rank / Draft Summary")
                SidelineTextField(value = awardsNote, onValueChange = { awardsNote = it }, label = "Heisman / MVP / All-Americans / Notes")
                BigThumbButton(
                    text = "Save Season to Career Ledger",
                    onClick = {
                        onSave(
                            selectedCampId,
                            year.toIntOrNull() ?: 2027,
                            team,
                            wins.toIntOrNull() ?: 0,
                            losses.toIntOrNull() ?: 0,
                            ties.toIntOrNull() ?: 0,
                            confW.toIntOrNull() ?: 0,
                            confL.toIntOrNull() ?: 0,
                            pf.toIntOrNull() ?: 0,
                            pa.toIntOrNull() ?: 0,
                            postseason,
                            wonChamp,
                            rankNote,
                            awardsNote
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
}

@Composable
private fun AddOrEditPlayerStatSheet(
    campaigns: List<GamingCampaignEntity>,
    existing: PlayerStatLineEntity?,
    onDismiss: () -> Unit,
    onSave: (PlayerStatLineEntity) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCampId by remember { mutableStateOf(existing?.campaignId ?: campaigns.firstOrNull()?.id) }
    var customTag by remember { mutableStateOf(existing?.campaignTag.orEmpty()) }
    var year by remember { mutableStateOf((existing?.seasonYear ?: 2027).toString()) }
    var scope by remember { mutableStateOf(existing?.scopeLabel ?: "Season") }
    var name by remember { mutableStateOf(existing?.playerName.orEmpty()) }
    var pos by remember { mutableStateOf(existing?.position ?: "QB") }
    var clsAge by remember { mutableStateOf(existing?.classOrAgeLabel.orEmpty()) }
    var gp by remember { mutableStateOf((existing?.gamesPlayed ?: 1).toString()) }
    var photoPath by remember { mutableStateOf(existing?.photoPath.orEmpty()) }

    val headshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(context, uri, "player_headshot")?.let {
                    photoPath = it
                }
            }
        }
    }

    var passCmp by remember { mutableStateOf((existing?.passCompletions ?: 0).toString()) }
    var passAtt by remember { mutableStateOf((existing?.passAttempts ?: 0).toString()) }
    var passYds by remember { mutableStateOf((existing?.passYards ?: 0).toString()) }
    var passTd by remember { mutableStateOf((existing?.passTouchdowns ?: 0).toString()) }
    var passInt by remember { mutableStateOf((existing?.interceptionsThrown ?: 0).toString()) }

    var rushAtt by remember { mutableStateOf((existing?.rushAttempts ?: 0).toString()) }
    var rushYds by remember { mutableStateOf((existing?.rushYards ?: 0).toString()) }
    var rushTd by remember { mutableStateOf((existing?.rushTouchdowns ?: 0).toString()) }

    var rec by remember { mutableStateOf((existing?.receptions ?: 0).toString()) }
    var recYds by remember { mutableStateOf((existing?.receivingYards ?: 0).toString()) }
    var recTd by remember { mutableStateOf((existing?.receivingTouchdowns ?: 0).toString()) }

    var tkl by remember { mutableStateOf((existing?.totalTackles ?: 0).toString()) }
    var tfl by remember { mutableStateOf((existing?.tacklesForLoss ?: 0).toString()) }
    var sacks by remember {
        mutableStateOf(existing?.let { CareerSpreadsheetEngine.formatSacksTenths(it.sacksTenths) } ?: "0.0")
    }
    var defInt by remember { mutableStateOf((existing?.defensiveInterceptions ?: 0).toString()) }
    var ff by remember { mutableStateOf((existing?.forcedFumbles ?: 0).toString()) }
    var fgm by remember { mutableStateOf((existing?.fieldGoalsMade ?: 0).toString()) }
    var fga by remember { mutableStateOf((existing?.fieldGoalsAttempted ?: 0).toString()) }
    var notes by remember { mutableStateOf(existing?.honorsOrNotes.orEmpty()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (existing == null) "ADD PLAYER TRADING-CARD STAT LINE" else "EDIT PLAYER TRADING-CARD STATS",
                style = MaterialTheme.typography.titleMedium,
                color = MaddenElectricBlue
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SidelineTradingCardAvatar(
                    imagePath = photoPath,
                    monogramText = pos.ifBlank { "PLY" },
                    accentColor = MaddenElectricBlue,
                    size = 56.dp
                )
                OutlinedButton(
                    onClick = { headshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (photoPath.isBlank()) "📷 Pick Player Headshot / Screenshot" else "📷 Change Player Photo",
                        style = MaterialTheme.typography.labelLarge,
                        color = TacticalAmber
                    )
                }
            }

            if (campaigns.isNotEmpty()) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    campaigns.forEach { c ->
                        OutlinedButton(
                            onClick = {
                                selectedCampId = c.id
                                customTag = c.campaignTitle
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (selectedCampId == c.id) MaddenElectricBlue else SidelineCard,
                                contentColor = if (selectedCampId == c.id) Color.Black else Color.White
                            )
                        ) { Text(c.campaignTitle, style = MaterialTheme.typography.labelSmall) }
                    }
                }
            } else {
                SidelineTextField(value = customTag, onValueChange = { customTag = it }, label = "Save / Dynasty Tag (optional)")
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = name, onValueChange = { name = it }, label = "Player Name", modifier = Modifier.weight(1.3f))
                SidelineTextField(value = pos, onValueChange = { pos = it }, label = "Pos", modifier = Modifier.weight(0.7f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = year, onValueChange = { year = it }, label = "Year", isNumeric = true, modifier = Modifier.weight(0.8f))
                SidelineTextField(value = scope, onValueChange = { scope = it }, label = "Scope (Season / Wk 3)", modifier = Modifier.weight(1.2f))
                SidelineTextField(value = gp, onValueChange = { gp = it }, label = "GP", isNumeric = true, modifier = Modifier.weight(0.6f))
            }
            SidelineTextField(value = clsAge, onValueChange = { clsAge = it }, label = "Class / Age (e.g. JR (RS) or Age 25)")

            Text("Passing Stats:", style = MaterialTheme.typography.labelSmall, color = MaddenElectricBlue)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SidelineTextField(value = passCmp, onValueChange = { passCmp = it }, label = "CMP", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = passAtt, onValueChange = { passAtt = it }, label = "ATT", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = passYds, onValueChange = { passYds = it }, label = "Yds", isNumeric = true, modifier = Modifier.weight(1.2f))
                SidelineTextField(value = passTd, onValueChange = { passTd = it }, label = "TD", isNumeric = true, modifier = Modifier.weight(0.9f))
                SidelineTextField(value = passInt, onValueChange = { passInt = it }, label = "INT", isNumeric = true, modifier = Modifier.weight(0.9f))
            }

            Text("Rushing & Receiving Stats:", style = MaterialTheme.typography.labelSmall, color = CfbEmerald)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SidelineTextField(value = rushAtt, onValueChange = { rushAtt = it }, label = "Car", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = rushYds, onValueChange = { rushYds = it }, label = "Rush Yds", isNumeric = true, modifier = Modifier.weight(1.2f))
                SidelineTextField(value = rushTd, onValueChange = { rushTd = it }, label = "Rush TD", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SidelineTextField(value = rec, onValueChange = { rec = it }, label = "Rec", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = recYds, onValueChange = { recYds = it }, label = "Rec Yds", isNumeric = true, modifier = Modifier.weight(1.2f))
                SidelineTextField(value = recTd, onValueChange = { recTd = it }, label = "Rec TD", isNumeric = true, modifier = Modifier.weight(1f))
            }

            Text("Defense & Kicking Stats:", style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SidelineTextField(value = tkl, onValueChange = { tkl = it }, label = "TKL", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = tfl, onValueChange = { tfl = it }, label = "TFL", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = sacks, onValueChange = { sacks = it }, label = "Sacks", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = defInt, onValueChange = { defInt = it }, label = "INT", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SidelineTextField(value = ff, onValueChange = { ff = it }, label = "FF", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = fgm, onValueChange = { fgm = it }, label = "FGM", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = fga, onValueChange = { fga = it }, label = "FGA", isNumeric = true, modifier = Modifier.weight(1f))
            }
            SidelineTextField(value = notes, onValueChange = { notes = it }, label = "Awards / Game Notes (e.g. Heisman Finalist)")

            BigThumbButton(
                text = "Save Stat Line",
                onClick = {
                    onSave(
                        PlayerStatLineEntity(
                            id = existing?.id ?: 0L,
                            campaignId = selectedCampId,
                            campaignTag = customTag.trim(),
                            seasonYear = year.toIntOrNull() ?: 2027,
                            scopeLabel = scope.trim().ifBlank { "Season" },
                            playerName = name.trim().ifBlank { "My Player" },
                            position = pos.trim().uppercase().ifBlank { "ATH" },
                            classOrAgeLabel = clsAge.trim(),
                            gamesPlayed = (gp.toIntOrNull() ?: 1).coerceAtLeast(1),
                            passCompletions = passCmp.toIntOrNull() ?: 0,
                            passAttempts = passAtt.toIntOrNull() ?: 0,
                            passYards = passYds.toIntOrNull() ?: 0,
                            passTouchdowns = passTd.toIntOrNull() ?: 0,
                            interceptionsThrown = passInt.toIntOrNull() ?: 0,
                            rushAttempts = rushAtt.toIntOrNull() ?: 0,
                            rushYards = rushYds.toIntOrNull() ?: 0,
                            rushTouchdowns = rushTd.toIntOrNull() ?: 0,
                            receptions = rec.toIntOrNull() ?: 0,
                            receivingYards = recYds.toIntOrNull() ?: 0,
                            receivingTouchdowns = recTd.toIntOrNull() ?: 0,
                            totalTackles = tkl.toIntOrNull() ?: 0,
                            tacklesForLoss = tfl.toIntOrNull() ?: 0,
                            sacksTenths = CareerSpreadsheetEngine.parseSacksInputToTenths(sacks),
                            defensiveInterceptions = defInt.toIntOrNull() ?: 0,
                            forcedFumbles = ff.toIntOrNull() ?: 0,
                            fieldGoalsMade = fgm.toIntOrNull() ?: 0,
                            fieldGoalsAttempted = fga.toIntOrNull() ?: 0,
                            honorsOrNotes = notes.trim(),
                            photoPath = photoPath
                        )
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
private fun AddOrEditCustomSpreadsheetRowSheet(
    sheetName: String,
    existing: CustomSpreadsheetRowEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, String, String, String, String, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sName by remember { mutableStateOf(existing?.sheetName ?: sheetName) }
    var colA by remember { mutableStateOf(existing?.colA.orEmpty()) }
    var colB by remember { mutableStateOf(existing?.colB.orEmpty()) }
    var colC by remember { mutableStateOf(existing?.colC.orEmpty()) }
    var colD by remember { mutableStateOf(existing?.colD.orEmpty()) }
    var colE by remember { mutableStateOf(existing?.colE.orEmpty()) }
    var colF by remember { mutableStateOf(existing?.colF.orEmpty()) }
    var isHeader by remember { mutableStateOf(existing?.isHeaderRow ?: false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("CUSTOM SPREADSHEET ROW", style = MaterialTheme.typography.titleMedium, color = TacticalAmber)
            SidelineTextField(value = sName, onValueChange = { sName = it }, label = "Sheet Tab Name")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Use this row as Column Headers?", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = isHeader, onCheckedChange = { isHeader = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = colA, onValueChange = { colA = it }, label = "Col A", modifier = Modifier.weight(1f))
                SidelineTextField(value = colB, onValueChange = { colB = it }, label = "Col B", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = colC, onValueChange = { colC = it }, label = "Col C", modifier = Modifier.weight(1f))
                SidelineTextField(value = colD, onValueChange = { colD = it }, label = "Col D", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = colE, onValueChange = { colE = it }, label = "Col E", modifier = Modifier.weight(1f))
                SidelineTextField(value = colF, onValueChange = { colF = it }, label = "Col F", modifier = Modifier.weight(1f))
            }
            BigThumbButton(
                text = "Save Row to Sheet",
                onClick = { onSave(existing?.id ?: 0L, sName, colA, colB, colC, colD, colE, colF, isHeader) },
                modifier = Modifier.fillMaxWidth(),
                containerColor = CfbEmerald,
                contentColor = Color.Black,
                hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
            )
        }
    }
}
