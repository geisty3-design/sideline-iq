package com.sidelineiq.app.feature.career

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.DynastyEmptyStateCard
import com.sidelineiq.app.core.designsystem.DynastySectionHeader
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.LocalSportsPalette
import com.sidelineiq.app.core.designsystem.SportsCard
import com.sidelineiq.app.core.designsystem.SportsTextField
import com.sidelineiq.app.core.designsystem.TeamCrestBadge
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.TeamCatalog
import com.sidelineiq.app.data.local.entity.CustomSpreadsheetRowEntity
import com.sidelineiq.app.data.local.entity.DynastySeasonRecordEntity
import com.sidelineiq.app.data.local.entity.GamingCampaignEntity
import com.sidelineiq.app.data.local.entity.PlayerStatLineEntity
import com.sidelineiq.app.domain.career.SpreadsheetWorkbookTab
import kotlinx.coroutines.launch

/**
 * Tab 5 — Clean Apple Sports / Sleeper Career Trophy Room, Overall Gaming Library & Spreadsheets.
 * Zero legacy neon/amber BigThumbButton bricks — crisp cards, cover art, real team crests, and clean sheets.
 */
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalSportsPalette.current
    val sum = state.summary

    var activeSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showAddSeasonSheet by rememberSaveable { mutableStateOf(false) }
    var showAddGameSheet by rememberSaveable { mutableStateOf(false) }
    var editingGame by remember { mutableStateOf<GamingCampaignEntity?>(null) }
    var coverTargetGame by remember { mutableStateOf<GamingCampaignEntity?>(null) }
    var showAddSheetRowModal by rememberSaveable { mutableStateOf(false) }
    var showGoogleUrlModal by rememberSaveable { mutableStateOf(false) }

    val coverPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val target = coverTargetGame
        if (uri != null && target != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(context, uri, "campaign_cover")?.let { saved ->
                    onUpdateCampaignCoverPhoto(target, saved)
                }
            }
        }
    }

    val recordCompact = buildString {
        append("${sum.allTimeWins}-${sum.allTimeLosses}")
        if (sum.allTimeTies > 0) append("-${sum.allTimeTies}")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Career Summary Header
        item {
            SportsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CareerMetricTile("Career W-L", recordCompact, palette.textPrimary, Modifier.weight(1.2f))
                    CareerMetricTile("Win %", "${sum.careerWinPct}%", palette.winGreen, Modifier.weight(1f))
                    CareerMetricTile("Titles", "${sum.totalChampionships}", palette.goldStar, Modifier.weight(0.9f))
                    CareerMetricTile("Games", "${sum.totalCampaigns}", palette.teamAccent, Modifier.weight(0.9f))
                }
            }
        }

        item {
            DynastySegmentedPills(
                options = listOf("Trophies & History", "My Games (${state.campaigns.size})", "Spreadsheets"),
                selectedIndex = activeSubTab,
                onSelect = { activeSubTab = it }
            )
        }

        state.actionBanner?.let { msg ->
            item {
                SportsCard(contentPadding = 12.dp) {
                    Text(msg, style = MaterialTheme.typography.bodySmall, color = palette.teamAccent)
                }
            }
        }

        when (activeSubTab) {
            // =========================================================================
            // SUB-TAB 0: TROPHY ROOM & YEAR-BY-YEAR DYNASTY HISTORY
            // =========================================================================
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DynastySectionHeader(
                            title = "Year-by-Year History",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { showAddSeasonSheet = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.teamAccent,
                                contentColor = palette.onTeamAccent
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Log Season", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                val titleSeasons = state.seasonRecords.filter { it.wonChampionship }
                if (titleSeasons.isNotEmpty()) {
                    item {
                        SportsCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = palette.goldStar,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Trophy Cabinet (${titleSeasons.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    titleSeasons.forEach { t ->
                                        val tp = TeamCatalog.resolveTeam(t.teamName)
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.goldStar.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, palette.goldStar.copy(alpha = 0.45f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                TeamCrestBadge(teamPreset = tp, size = 28.dp)
                                                Column {
                                                    Text(
                                                        text = "${t.seasonYear} ${tp.name}",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.textPrimary
                                                    )
                                                    Text(
                                                        text = "${t.wins}-${t.losses} • ${t.postseasonResult.ifBlank { "Champions" }}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.goldStar
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.seasonRecords.isEmpty()) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Your Dynasty & Franchise History",
                            subtitle = "Completed games automatically build your current season record, or tap '+ Log Season' to record past years, bowl games, Super Bowls, and Heisman winners.",
                            ctaLabel = "+ Log Completed Season",
                            onCtaClick = { showAddSeasonSheet = true }
                        )
                    }
                } else {
                    items(state.seasonRecords, key = { it.id }) { season ->
                        val teamPreset = TeamCatalog.resolveTeam(season.teamName)
                        SportsCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TeamCrestBadge(teamPreset = teamPreset, size = 44.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${season.seasonYear} ${teamPreset.fullDisplayName}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        if (season.wonChampionship) {
                                            Text("🏆", style = MaterialTheme.typography.titleSmall)
                                        }
                                    }
                                    val recStr = if (season.ties > 0) {
                                        "${season.wins}-${season.losses}-${season.ties}"
                                    } else {
                                        "${season.wins}-${season.losses}"
                                    }
                                    Text(
                                        text = buildString {
                                            append("Record $recStr")
                                            if (season.pointsFor > 0 || season.pointsAgainst > 0) {
                                                append(" • ${season.pointsFor} PF / ${season.pointsAgainst} PA")
                                            }
                                            if (season.postseasonResult.isNotBlank()) {
                                                append(" • ${season.postseasonResult}")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                    if (season.awardOrStorylineNotes.isNotBlank()) {
                                        Text(
                                            text = season.awardOrStorylineNotes,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.teamAccent
                                        )
                                    }
                                }
                                IconButton(onClick = { onDeleteSeasonRecord(season) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // SUB-TAB 1: MY GAMES & DYNASTY SAVES LIBRARY
            // =========================================================================
            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DynastySectionHeader(
                            title = "My Gaming & Dynasty List",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                editingGame = null
                                showAddGameSheet = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.teamAccent,
                                contentColor = palette.onTeamAccent
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Game", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                item {
                    val statuses = listOf(
                        null to "All",
                        "ACTIVE" to "Playing",
                        "ONLINE LEAGUE" to "Online",
                        "BACKLOG" to "Backlog",
                        "HALL OF FAME" to "Completed"
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        statuses.forEach { (key, lbl) ->
                            FilterChip(
                                selected = state.statusFilter == key,
                                onClick = { onSelectStatusFilter(key) },
                                label = { Text(lbl) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.teamAccent.copy(alpha = 0.15f),
                                    selectedLabelColor = palette.teamAccent
                                )
                            )
                        }
                    }
                }

                if (state.filteredCampaigns.isEmpty()) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Keep Your Overall Gaming & Dynasty List",
                            subtitle = "Track all your CFB 27 Dynasties, Madden 27 Franchises, Online Leagues, and any other games in your rotation with custom cover art.",
                            ctaLabel = "+ Add Game or Save",
                            onCtaClick = {
                                editingGame = null
                                showAddGameSheet = true
                            }
                        )
                    }
                } else {
                    items(state.filteredCampaigns, key = { it.id }) { camp ->
                        GameLibraryCleanCard(
                            campaign = camp,
                            onPickCoverArt = {
                                coverTargetGame = camp
                                coverPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onActivate = { onActivateCampaignOnSideline(camp) },
                            onEdit = {
                                editingGame = camp
                                showAddGameSheet = true
                            },
                            onDelete = { onDeleteCampaign(camp) }
                        )
                    }
                }
            }

            // =========================================================================
            // SUB-TAB 2: CLEAN SPREADSHEETS, GOOGLE SHEETS & CSV
            // =========================================================================
            2 -> {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SpreadsheetWorkbookTab.entries.forEach { wb ->
                            FilterChip(
                                selected = state.selectedWorkbookTab == wb,
                                onClick = { onSelectWorkbookTab(wb) },
                                label = { Text(wb.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.teamAccent.copy(alpha = 0.15f),
                                    selectedLabelColor = palette.teamAccent
                                )
                            )
                        }
                    }
                }

                item {
                    SportsCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = state.activeGrid.sheetTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${state.activeGrid.rows.size} rows • ${state.activeGrid.headers.size} columns",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                if (state.selectedWorkbookTab == SpreadsheetWorkbookTab.CUSTOM_FREEFORM) {
                                    Button(
                                        onClick = { showAddSheetRowModal = true },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.teamAccent,
                                            contentColor = palette.onTeamAccent
                                        )
                                    ) {
                                        Text("+ Row", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onCopyTsvToClipboard(true) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.teamAccent,
                                        contentColor = palette.onTeamAccent
                                    )
                                ) {
                                    Text("Copy for Sheets", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onOpenGoogleSheet(state.googleSheetUrl) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.hairline)
                                ) {
                                    Text("Open Google Sheet", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onExportActiveCsv,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.hairline)
                                ) {
                                    Text("Export .CSV", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                }
                                OutlinedButton(
                                    onClick = { onImportCustomCsv(state.activeCustomSheetName) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, palette.hairline)
                                ) {
                                    Text("Import .CSV", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                                }
                                TextButton(onClick = { showGoogleUrlModal = true }) {
                                    Text("Sheet Link", style = MaterialTheme.typography.labelMedium, color = palette.teamAccent)
                                }
                            }
                        }
                    }
                }

                // Clean Spreadsheet Table View
                item {
                    SportsCard(contentPadding = 0.dp) {
                        val hScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(hScroll)
                        ) {
                            // Header row
                            Row(
                                modifier = Modifier
                                    .background(palette.surfaceMuted)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                state.activeGrid.headers.forEach { h ->
                                    Text(
                                        text = h,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textSecondary,
                                        modifier = Modifier
                                            .width(132.dp)
                                            .padding(end = 8.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            HorizontalDivider(color = palette.hairline)

                            if (state.activeGrid.rows.isEmpty()) {
                                Box(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        text = "No rows yet in this sheet — data from your saves, seasons, and roster syncs here automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            } else {
                                state.activeGrid.rows.forEachIndexed { rIdx, row ->
                                    if (rIdx > 0) HorizontalDivider(color = palette.hairline)
                                    Row(
                                        modifier = Modifier
                                            .background(if (rIdx % 2 == 1) palette.surfaceMuted.copy(alpha = 0.45f) else Color.Transparent)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        row.forEach { cell ->
                                            Text(
                                                text = cell.ifBlank { "—" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary,
                                                modifier = Modifier
                                                    .width(132.dp)
                                                    .padding(end = 8.dp),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSeasonSheet) {
        SimpleLogSeasonSheet(
            campaigns = state.campaigns,
            onDismiss = { showAddSeasonSheet = false },
            onSave = { campId, yr, team, w, l, pf, pa, bowl, wonTitle, notes ->
                onSaveSeasonRecord(campId, yr, team, w, l, 0, 0, 0, pf, pa, bowl, wonTitle, "", notes)
                showAddSeasonSheet = false
            }
        )
    }

    if (showAddGameSheet) {
        SimpleAddGameOrDynastySheet(
            existing = editingGame,
            onDismiss = { showAddGameSheet = false },
            onSave = { id, title, gameName, linkedSideline, teamOrChar, coach, yr, status, notes ->
                onSaveCampaign(
                    id,
                    title,
                    gameName,
                    linkedSideline,
                    teamOrChar,
                    coach,
                    yr,
                    status,
                    "",
                    notes,
                    editingGame?.coverImagePath.orEmpty()
                )
                showAddGameSheet = false
            }
        )
    }

    if (showAddSheetRowModal) {
        SimpleAddCustomRowSheet(
            sheetName = state.activeCustomSheetName,
            onDismiss = { showAddSheetRowModal = false },
            onSave = { sName, a, b, c, d, e, f ->
                onSelectCustomSheetName(sName)
                onSaveCustomSheetRow(0L, sName, a, b, c, d, e, f, false)
                showAddSheetRowModal = false
            }
        )
    }

    if (showGoogleUrlModal) {
        SimpleGoogleUrlSheet(
            currentUrl = state.googleSheetUrl,
            onDismiss = { showGoogleUrlModal = false },
            onSave = {
                onSaveGoogleSheetUrl(it)
                showGoogleUrlModal = false
            }
        )
    }
}

@Composable
private fun CareerMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.surfaceMuted,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GameLibraryCleanCard(
    campaign: GamingCampaignEntity,
    onPickCoverArt: () -> Unit,
    onActivate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalSportsPalette.current
    val bmpState = produceState<ImageBitmap?>(initialValue = null, key1 = campaign.coverImagePath) {
        value = if (campaign.coverImagePath.isNotBlank()) {
            SidelineMediaStore.loadSavedImageBitmap(campaign.coverImagePath)
        } else null
    }
    val isFootballSave = campaign.linkedSidelineGameName.isNotBlank() ||
        campaign.gameName.contains("CFB", ignoreCase = true) ||
        campaign.gameName.contains("Madden", ignoreCase = true)
    val teamPreset = TeamCatalog.resolveTeam(
        campaign.teamOrCharacterName,
        if (campaign.linkedSidelineGameName == GameTitle.MADDEN_27.name) GameTitle.MADDEN_27 else GameTitle.CFB_27
    )

    SportsCard(contentPadding = 0.dp) {
        Column {
            val bmp = bmpState.value
            if (bmp != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                        .clickable { onPickCoverArt() }
                ) {
                    Image(
                        bitmap = bmp,
                        contentDescription = campaign.campaignTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TeamCrestBadge(teamPreset = teamPreset, size = 44.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = campaign.campaignTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = listOfNotNull(
                                campaign.gameName,
                                campaign.teamOrCharacterName.takeIf { it.isNotBlank() },
                                "${campaign.currentSeasonYear}".takeIf { isFootballSave },
                                campaign.statusLabel
                            ).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                        if (campaign.careerNotesAndGoals.isNotBlank()) {
                            Text(
                                text = campaign.careerNotesAndGoals,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = palette.textSecondary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isFootballSave) {
                        Button(
                            onClick = onActivate,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.teamAccent,
                                contentColor = palette.onTeamAccent
                            )
                        ) {
                            Text("Make Active Team", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedButton(
                        onClick = onPickCoverArt,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.hairline)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp), tint = palette.textSecondary)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Cover Photo", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                    }
                    TextButton(onClick = onEdit) {
                        Text("Edit", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun SimpleLogSeasonSheet(
    campaigns: List<GamingCampaignEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, Int, String, Int, Int, Int, Int, String, Boolean, String) -> Unit
) {
    val palette = LocalSportsPalette.current
    var selectedCampId by rememberSaveable { mutableStateOf(campaigns.firstOrNull()?.id ?: 0L) }
    var yearText by rememberSaveable { mutableStateOf("2027") }
    var teamName by rememberSaveable {
        mutableStateOf(campaigns.firstOrNull()?.teamOrCharacterName.orEmpty())
    }
    var winsText by rememberSaveable { mutableStateOf("") }
    var lossesText by rememberSaveable { mutableStateOf("") }
    var pfText by rememberSaveable { mutableStateOf("") }
    var paText by rememberSaveable { mutableStateOf("") }
    var postseason by rememberSaveable { mutableStateOf("") }
    var wonTitle by rememberSaveable { mutableStateOf(false) }
    var notes by rememberSaveable { mutableStateOf("") }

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
            Text("Log Completed Season", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)

            if (campaigns.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    campaigns.forEach { c ->
                        FilterChip(
                            selected = selectedCampId == c.id,
                            onClick = {
                                selectedCampId = c.id
                                teamName = c.teamOrCharacterName
                            },
                            label = { Text(c.campaignTitle) }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(value = teamName, onValueChange = { teamName = it }, label = "Team Name", modifier = Modifier.weight(1.4f))
                SportsTextField(value = yearText, onValueChange = { yearText = it }, label = "Year", isNumeric = true, modifier = Modifier.weight(0.8f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(value = winsText, onValueChange = { winsText = it }, label = "Wins", isNumeric = true, modifier = Modifier.weight(1f))
                SportsTextField(value = lossesText, onValueChange = { lossesText = it }, label = "Losses", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(value = pfText, onValueChange = { pfText = it }, label = "Points For (Opt)", isNumeric = true, modifier = Modifier.weight(1f))
                SportsTextField(value = paText, onValueChange = { paText = it }, label = "Points Against", isNumeric = true, modifier = Modifier.weight(1f))
            }
            SportsTextField(value = postseason, onValueChange = { postseason = it }, label = "Postseason / Bowl / Super Bowl Result")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Won National Title / Super Bowl 🏆", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                Switch(checked = wonTitle, onCheckedChange = { wonTitle = it })
            }
            SportsTextField(value = notes, onValueChange = { notes = it }, label = "Awards or Storyline Notes (Heisman, MVP, #1 Class)")

            Button(
                onClick = {
                    val targetId = if (selectedCampId != 0L) selectedCampId else (campaigns.firstOrNull()?.id ?: 0L)
                    if (targetId != 0L || teamName.isNotBlank()) {
                        onSave(
                            targetId,
                            yearText.toIntOrNull() ?: 2027,
                            teamName.trim().ifBlank { "My Team" },
                            winsText.toIntOrNull() ?: 0,
                            lossesText.toIntOrNull() ?: 0,
                            pfText.toIntOrNull() ?: 0,
                            paText.toIntOrNull() ?: 0,
                            postseason.trim(),
                            wonTitle,
                            notes.trim()
                        )
                    }
                },
                enabled = campaigns.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text(
                    text = if (campaigns.isEmpty()) "Choose or Add a Save First" else "Save Season to History",
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SimpleAddGameOrDynastySheet(
    existing: GamingCampaignEntity?,
    onDismiss: () -> Unit,
    onSave: (Long, String, String, String, String, String, Int, String, String) -> Unit
) {
    val palette = LocalSportsPalette.current
    var gameTypeIdx by rememberSaveable {
        mutableIntStateOf(
            when (existing?.linkedSidelineGameName) {
                GameTitle.MADDEN_27.name -> 1
                "", null -> if (existing == null) 0 else 2
                else -> 0
            }
        )
    }
    var title by rememberSaveable { mutableStateOf(existing?.campaignTitle.orEmpty()) }
    var customGameName by rememberSaveable { mutableStateOf(existing?.gameName ?: "CFB 27") }
    var teamOrChar by rememberSaveable { mutableStateOf(existing?.teamOrCharacterName.orEmpty()) }
    var coach by rememberSaveable { mutableStateOf(existing?.coachOrHandleName.orEmpty()) }
    var yearText by rememberSaveable { mutableStateOf((existing?.currentSeasonYear ?: 2027).toString()) }
    var status by rememberSaveable { mutableStateOf(existing?.statusLabel ?: "ACTIVE") }
    var notes by rememberSaveable { mutableStateOf(existing?.careerNotesAndGoals.orEmpty()) }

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
            Text(
                text = if (existing == null) "Add Game or Dynasty Save" else "Edit Save",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )

            DynastySegmentedPills(
                options = listOf("CFB 27", "Madden 27", "Other Game"),
                selectedIndex = gameTypeIdx,
                onSelect = { idx ->
                    gameTypeIdx = idx
                    customGameName = when (idx) {
                        0 -> "CFB 27"
                        1 -> "Madden 27"
                        else -> ""
                    }
                }
            )

            if (gameTypeIdx == 2) {
                SportsTextField(value = customGameName, onValueChange = { customGameName = it }, label = "Game Title (e.g. NBA 2K27, GTA VI, MLB The Show)")
            }
            SportsTextField(value = title, onValueChange = { title = it }, label = "Save / Playthrough Title (e.g. Ohio State Rebuild)")
            SportsTextField(
                value = teamOrChar,
                onValueChange = { teamOrChar = it },
                label = if (gameTypeIdx == 2) "Team / Character / Build" else "School or NFL Team"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(value = coach, onValueChange = { coach = it }, label = "Coach / Handle", modifier = Modifier.weight(1.3f))
                SportsTextField(value = yearText, onValueChange = { yearText = it }, label = "Year", isNumeric = true, modifier = Modifier.weight(0.7f))
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("ACTIVE" to "Playing", "ONLINE LEAGUE" to "Online League", "BACKLOG" to "Backlog", "HALL OF FAME" to "Completed").forEach { (k, lbl) ->
                    FilterChip(selected = status == k, onClick = { status = k }, label = { Text(lbl) })
                }
            }

            SportsTextField(value = notes, onValueChange = { notes = it }, label = "Goals or Notes")

            Button(
                onClick = {
                    val linked = when (gameTypeIdx) {
                        0 -> GameTitle.CFB_27.name
                        1 -> GameTitle.MADDEN_27.name
                        else -> ""
                    }
                    val gName = when (gameTypeIdx) {
                        0 -> "CFB 27"
                        1 -> "Madden 27"
                        else -> customGameName.ifBlank { "Game" }
                    }
                    onSave(
                        existing?.id ?: 0L,
                        title.ifBlank { "${teamOrChar.ifBlank { gName }} Save" },
                        gName,
                        linked,
                        teamOrChar.ifBlank { gName },
                        coach,
                        yearText.toIntOrNull() ?: 2027,
                        status,
                        notes
                    )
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
                Text("Save to My Games", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SimpleAddCustomRowSheet(
    sheetName: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String, String) -> Unit
) {
    val palette = LocalSportsPalette.current
    var targetSheet by rememberSaveable { mutableStateOf(sheetName) }
    var colA by rememberSaveable { mutableStateOf("") }
    var colB by rememberSaveable { mutableStateOf("") }
    var colC by rememberSaveable { mutableStateOf("") }
    var colD by rememberSaveable { mutableStateOf("") }
    var colE by rememberSaveable { mutableStateOf("") }
    var colF by rememberSaveable { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Add Spreadsheet Row", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            SportsTextField(value = targetSheet, onValueChange = { targetSheet = it }, label = "Sheet Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SportsTextField(value = colA, onValueChange = { colA = it }, label = "Column A", modifier = Modifier.weight(1f))
                SportsTextField(value = colB, onValueChange = { colB = it }, label = "Column B", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SportsTextField(value = colC, onValueChange = { colC = it }, label = "Column C", modifier = Modifier.weight(1f))
                SportsTextField(value = colD, onValueChange = { colD = it }, label = "Column D", modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SportsTextField(value = colE, onValueChange = { colE = it }, label = "Column E", modifier = Modifier.weight(1f))
                SportsTextField(value = colF, onValueChange = { colF = it }, label = "Column F", modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    onSave(targetSheet.ifBlank { "My Custom Sheet" }, colA, colB, colC, colD, colE, colF)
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
                Text("Add Row", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SimpleGoogleUrlSheet(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val palette = LocalSportsPalette.current
    var url by rememberSaveable { mutableStateOf(currentUrl) }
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
            Text("Linked Google Sheet URL", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.textPrimary)
            SportsTextField(value = url, onValueChange = { url = it }, label = "Google Sheets URL")
            Button(
                onClick = { onSave(url) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Save Link", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
