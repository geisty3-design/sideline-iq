package com.sidelineiq.app.feature.gameday

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.sidelineiq.app.core.designsystem.CoverageShellDiagramCanvas
import com.sidelineiq.app.core.designsystem.DynastyEmptyStateCard
import com.sidelineiq.app.core.designsystem.DynastySectionHeader
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.LocalSportsPalette
import com.sidelineiq.app.core.designsystem.SidelineFieldCanvas
import com.sidelineiq.app.core.designsystem.SportsCard
import com.sidelineiq.app.core.designsystem.SportsTextField
import com.sidelineiq.app.core.designsystem.TeamCrestBadge
import com.sidelineiq.app.core.media.EditorialHighlightPhotoStrip
import com.sidelineiq.app.core.media.EditorialPhotoLightboxDialog
import com.sidelineiq.app.core.media.MediaPhotoKind
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.model.AudibleSlot
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.core.model.TeamCatalog
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.domain.ai.OnDeviceCoachingBrain
import com.sidelineiq.app.domain.gameday.FourthDownCall
import kotlinx.coroutines.launch
import java.util.Locale

private val LIVE_YARD_CHIPS = listOf(-4, 0, 4, 8, 15, 25)

/**
 * Tab 2 — Clean Apple Sports / ESPN Season Schedule & Results with 1–3 Highlight Photos per game,
 * plus Playbook and optional Live Sideline Coach tucked into clean secondary segments.
 */
@Composable
fun GamesAndCoachScreen(
    contentPadding: PaddingValues,
    state: GameDayUiState,
    onQuickLogCompletedGame: (opponentName: String, myScore: Int, oppScore: Int, recapNote: String, highlightPaths: List<String>) -> Unit,
    onAttachHighlightPhotos: (GameSessionEntity, List<String>) -> Unit,
    onRemoveHighlightPhoto: (GameSessionEntity, String) -> Unit,
    onSaveProgramAndMatchup: (
        teamName: String,
        seasonYear: Int,
        weekNumber: Int,
        conferenceOrDiv: String,
        offPlaybook: String,
        defPlaybook: String,
        opponentName: String,
        myScore: Int,
        oppScore: Int,
        quarter: Int,
        clockMinutes: Int,
        clockSeconds: Int,
        myTimeouts: Int,
        oppTimeouts: Int,
        wearAndTearNote: String,
        startFreshSession: Boolean,
        teamLogoPath: String?
    ) -> Unit,
    onArchiveCompletedGameAndSyncVault: (nextOpponentName: String) -> Unit,
    onStepDistance: (Int) -> Unit,
    onStepYardLine: (Int) -> Unit,
    onCycleDown: () -> Unit,
    onCycleQuarter: () -> Unit,
    onCycleHash: () -> Unit,
    onStepScore: (Boolean, Int) -> Unit,
    onStepClock: (Int) -> Unit,
    onStepMyTimeouts: (Int) -> Unit,
    onStepOppTimeouts: (Int) -> Unit,
    onStepKickerKpw: (Int) -> Unit,
    onStepWindMph: (Int) -> Unit,
    onTogglePossession: () -> Unit,
    onToggleAutoAdvanceSpot: () -> Unit,
    onStartNextDrive: (Int) -> Unit,
    onUndoLastStep: () -> Unit,
    onSelectShell: (CoverageShell) -> Unit,
    onQuickLogPlay: (PlayOutcomeTag, String, Int?) -> Unit,
    onDeletePlayLog: (PlayCallLogEntity) -> Unit,
    onAddPlaybookCounter: (
        CoverageShell,
        FieldZone,
        String,
        String,
        String,
        Int,
        AudibleSlot,
        String,
        Boolean
    ) -> Unit,
    onToggleStarPlaybookCounter: (PlaybookCounterNoteEntity) -> Unit,
    onDeletePlaybookCounter: (PlaybookCounterNoteEntity) -> Unit,
    onBuildExportedPlaybookJson: () -> String,
    onImportPlaybookPackJson: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalSportsPalette.current

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var resultFilterIdx by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Wins, 2=Losses
    var showQuickScoreSheet by rememberSaveable { mutableStateOf(false) }
    var showStartLiveSheet by rememberSaveable { mutableStateOf(false) }
    var showAddPlaySheet by rememberSaveable { mutableStateOf(false) }
    var showImportJsonSheet by rememberSaveable { mutableStateOf(false) }
    var playbookSearchQuery by rememberSaveable { mutableStateOf("") }

    var attachTargetGameId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lightboxGameId by rememberSaveable { mutableStateOf<Long?>(null) }
    var lightboxPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }

    val archivedGames = state.archivedScheduleGames

    val cardHighlightPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        val targetId = attachTargetGameId
        val targetGame = archivedGames.firstOrNull { it.id == targetId }
        if (uris.isNotEmpty() && targetGame != null) {
            scope.launch {
                val imported = uris.mapNotNull { u ->
                    SidelineMediaStore.importPickerPhotoToInternalMedia(
                        context = context,
                        sourceUri = u,
                        prefix = "game_highlight",
                        kind = MediaPhotoKind.WIDE_BANNER_OR_HIGHLIGHT
                    )
                }
                onAttachHighlightPhotos(targetGame, imported)
            }
        }
    }

    val wins = archivedGames.count { it.myScore > it.oppScore }
    val losses = archivedGames.count { it.myScore < it.oppScore }
    val ties = archivedGames.count { it.myScore == it.oppScore }
    val recordLabel = if (ties > 0) "$wins-$losses-$ties" else "$wins-$losses"

    val avgPf = if (archivedGames.isNotEmpty()) {
        String.format(Locale.US, "%.1f", archivedGames.map { it.myScore }.average())
    } else "0.0"
    val avgPa = if (archivedGames.isNotEmpty()) {
        String.format(Locale.US, "%.1f", archivedGames.map { it.oppScore }.average())
    } else "0.0"
    val pointDiff = archivedGames.sumOf { it.myScore - it.oppScore }

    val myTeamPreset = remember(
        state.program?.teamName,
        state.activeGame,
        state.program?.customPrimaryHex,
        state.program?.customSecondaryHex
    ) {
        TeamCatalog.resolveTeam(
            rawName = state.program?.teamName,
            preferredGame = state.activeGame,
            customColorOverrideHex = state.program?.customPrimaryHex ?: 0L,
            customSecondaryOverrideHex = state.program?.customSecondaryHex ?: 0L
        )
    }

    val displayedGames = remember(archivedGames, resultFilterIdx) {
        when (resultFilterIdx) {
            1 -> archivedGames.filter { it.myScore > it.oppScore }
            2 -> archivedGames.filter { it.myScore < it.oppScore }
            else -> archivedGames
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DynastySegmentedPills(
                options = listOf("Schedule", "Playbook (${state.customCounters.size})", "Live Coach"),
                selectedIndex = selectedSubTab,
                onSelect = { selectedSubTab = it }
            )
        }

        when (selectedSubTab) {
            // =========================================================================
            // SUB-TAB 0: CLEAN APPLE SPORTS SEASON SCHEDULE
            // =========================================================================
            0 -> {
                item {
                    SportsCard {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${state.program?.seasonYear ?: 2027} Season Schedule",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${myTeamPreset.fullDisplayName} • Week ${state.program?.weekNumber ?: 1}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.teamAccent.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = recordLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = palette.teamAccent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ScheduleMetricBox("Played", "${archivedGames.size}", palette.textPrimary, Modifier.weight(1f))
                                ScheduleMetricBox("Pts / Gm", avgPf, palette.winGreen, Modifier.weight(1f))
                                ScheduleMetricBox("Opp / Gm", avgPa, palette.textPrimary, Modifier.weight(1f))
                                ScheduleMetricBox(
                                    "Diff",
                                    if (pointDiff >= 0) "+$pointDiff" else "$pointDiff",
                                    if (pointDiff >= 0) palette.winGreen else palette.lossRed,
                                    Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showQuickScoreSheet = true },
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.teamAccent,
                                        contentColor = palette.onTeamAccent
                                    )
                                ) {
                                    Text("Log Game Score", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (state.session != null && !state.session.isArchivedCompletedGame) {
                                            selectedSubTab = 2
                                        } else {
                                            showStartLiveSheet = true
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.hairline)
                                ) {
                                    Text(
                                        text = if (state.session != null && !state.session.isArchivedCompletedGame) {
                                            "Resume Live"
                                        } else {
                                            "Sideline Coach"
                                        },
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (archivedGames.isEmpty()) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Log Your Season Games",
                            subtitle = "Record each week's final score in seconds — opponents automatically appear with their real college or NFL team colors.",
                            ctaLabel = "Log Week ${state.program?.weekNumber ?: 1} Score",
                            onCtaClick = { showQuickScoreSheet = true }
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DynastySectionHeader(
                                title = "Results (${displayedGames.size})",
                                modifier = Modifier.weight(1f)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("All", "Wins", "Losses").forEachIndexed { idx, lbl ->
                                    FilterChip(
                                        selected = resultFilterIdx == idx,
                                        onClick = { resultFilterIdx = idx },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }

                    items(displayedGames, key = { it.id }) { game ->
                        AppleSportsGameResultCard(
                            activeGame = state.activeGame,
                            game = game,
                            onPhotoClick = { path ->
                                lightboxGameId = game.id
                                lightboxPhotoPath = path
                            },
                            onAddPhotosClick = {
                                attachTargetGameId = game.id
                                cardHighlightPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }
                }
            }

            // =========================================================================
            // SUB-TAB 1: CUSTOM PLAYBOOK
            // =========================================================================
            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SportsTextField(
                            value = playbookSearchQuery,
                            onValueChange = { playbookSearchQuery = it },
                            label = "Search formation, play, or shell...",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { showAddPlaySheet = true },
                            modifier = Modifier.heightIn(min = 50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.teamAccent,
                                contentColor = palette.onTeamAccent
                            )
                        ) {
                            Text("+ Play", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                val filteredPlays = state.customCounters.filter { note ->
                    playbookSearchQuery.isBlank() ||
                        note.playName.contains(playbookSearchQuery, ignoreCase = true) ||
                        note.formationName.contains(playbookSearchQuery, ignoreCase = true) ||
                        note.targetShell.shortLabel.contains(playbookSearchQuery, ignoreCase = true)
                }

                if (filteredPlays.isEmpty()) {
                    item {
                        DynastyEmptyStateCard(
                            title = "Save Your Money Plays",
                            subtitle = "Keep a clean list of your favorite formations, coverage beaters, and hot routes.",
                            ctaLabel = "+ Add First Play",
                            onCtaClick = { showAddPlaySheet = true }
                        )
                    }
                } else {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val json = onBuildExportedPlaybookJson()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    clipboard?.setPrimaryClip(ClipData.newPlainText("Sideline IQ Playbook Pack", json))
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.hairline)
                            ) {
                                Text("Copy JSON", color = palette.textPrimary)
                            }
                            OutlinedButton(
                                onClick = { showImportJsonSheet = true },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, palette.hairline)
                            ) {
                                Text("Import JSON", color = palette.textPrimary)
                            }
                        }
                    }

                    items(filteredPlays, key = { it.id }) { note ->
                        PlaybookCleanCard(
                            note = note,
                            onToggleStar = { onToggleStarPlaybookCounter(note) },
                            onDelete = { onDeletePlaybookCounter(note) }
                        )
                    }
                }
            }

            // =========================================================================
            // SUB-TAB 2: OPTIONAL LIVE SIDELINE COACH
            // =========================================================================
            2 -> {
                item {
                    LiveCoachInteractiveSection(
                        state = state,
                        onOpenStartMatchupModal = { showStartLiveSheet = true },
                        onArchiveCompletedGameAndSyncVault = {
                            onArchiveCompletedGameAndSyncVault("")
                            selectedSubTab = 0
                        },
                        onStepDistance = onStepDistance,
                        onStepYardLine = onStepYardLine,
                        onCycleDown = onCycleDown,
                        onCycleQuarter = onCycleQuarter,
                        onCycleHash = onCycleHash,
                        onStepScore = onStepScore,
                        onStepClock = onStepClock,
                        onStepMyTimeouts = onStepMyTimeouts,
                        onStepOppTimeouts = onStepOppTimeouts,
                        onStepKickerKpw = onStepKickerKpw,
                        onStepWindMph = onStepWindMph,
                        onTogglePossession = onTogglePossession,
                        onToggleAutoAdvanceSpot = onToggleAutoAdvanceSpot,
                        onStartNextDrive = onStartNextDrive,
                        onUndoLastStep = onUndoLastStep,
                        onSelectShell = onSelectShell,
                        onQuickLogPlay = onQuickLogPlay,
                        onDeletePlayLog = onDeletePlayLog
                    )
                }
            }
        }
    }

    if (showQuickScoreSheet) {
        QuickLogCompletedGameSheet(
            activeGame = state.activeGame,
            myTeamName = myTeamPreset.name,
            currentConference = state.program?.conferenceOrDivision?.ifBlank { myTeamPreset.conferenceOrDivision }.orEmpty(),
            defaultOpponent = state.session?.takeIf { !it.isArchivedCompletedGame }?.opponentName.orEmpty(),
            weekNumber = state.program?.weekNumber ?: 1,
            onDismiss = { showQuickScoreSheet = false },
            onSave = { opp, myPts, oppPts, recap, photos ->
                onQuickLogCompletedGame(opp, myPts, oppPts, recap, photos)
                showQuickScoreSheet = false
            }
        )
    }

    val activeLightboxPhoto = lightboxPhotoPath
    val activeLightboxGame = archivedGames.firstOrNull { it.id == lightboxGameId }
    if (activeLightboxPhoto != null) {
        EditorialPhotoLightboxDialog(
            photoPath = activeLightboxPhoto,
            title = activeLightboxGame?.let { "Week ${it.sessionWeekNumber} vs ${it.opponentName}" } ?: "Game Highlight",
            subtitle = activeLightboxGame?.let { "${it.myScore}–${it.oppScore}" }.orEmpty(),
            onRemovePhoto = if (activeLightboxGame != null) {
                { onRemoveHighlightPhoto(activeLightboxGame, activeLightboxPhoto) }
            } else null,
            onDismiss = {
                lightboxPhotoPath = null
                lightboxGameId = null
            }
        )
    }

    if (showStartLiveSheet) {
        StartLiveMatchupSheet(
            currentTeamName = state.program?.teamName.orEmpty(),
            onDismiss = { showStartLiveSheet = false },
            onStart = { team, opp, qtr, mins ->
                onSaveProgramAndMatchup(
                    team.ifBlank { "My Team" },
                    state.program?.seasonYear ?: 2027,
                    state.program?.weekNumber ?: 1,
                    state.program?.conferenceOrDivision.orEmpty(),
                    state.program?.offensivePlaybook.orEmpty(),
                    state.program?.defensivePlaybook.orEmpty(),
                    opp.ifBlank { "Opponent" },
                    0,
                    0,
                    qtr,
                    mins,
                    0,
                    3,
                    3,
                    "",
                    true,
                    state.program?.teamLogoPath
                )
                showStartLiveSheet = false
                selectedSubTab = 2
            }
        )
    }

    if (showAddPlaySheet) {
        AddPlaybookCounterSheet(
            defaultShell = state.selectedShell,
            onDismiss = { showAddPlaySheet = false },
            onSave = { shell, zone, form, play, read, slot, hotRoutes, starred ->
                onAddPlaybookCounter(shell, zone, form, play, read, 75, slot, hotRoutes, starred)
                showAddPlaySheet = false
            }
        )
    }

    if (showImportJsonSheet) {
        ImportPlaybookJsonSheet(
            onDismiss = { showImportJsonSheet = false },
            onImport = { raw ->
                onImportPlaybookPackJson(raw)
                showImportJsonSheet = false
            }
        )
    }
}

/**
 * Optional Pull-Up Live Sideline Coach Sheet accessible from the subtle football icon in the Top Bar.
 */
@Composable
fun LiveCoachPullUpBottomSheet(
    state: GameDayUiState,
    onDismiss: () -> Unit,
    onStartFreshMatchup: (teamName: String, opponentName: String, quarter: Int, clockMinutes: Int) -> Unit,
    onArchiveCompletedGameAndSyncVault: () -> Unit,
    onStepDistance: (Int) -> Unit,
    onStepYardLine: (Int) -> Unit,
    onCycleDown: () -> Unit,
    onCycleQuarter: () -> Unit,
    onCycleHash: () -> Unit,
    onStepScore: (Boolean, Int) -> Unit,
    onStepClock: (Int) -> Unit,
    onStepMyTimeouts: (Int) -> Unit,
    onStepOppTimeouts: (Int) -> Unit,
    onStepKickerKpw: (Int) -> Unit,
    onStepWindMph: (Int) -> Unit,
    onTogglePossession: () -> Unit,
    onToggleAutoAdvanceSpot: () -> Unit,
    onStartNextDrive: (Int) -> Unit,
    onUndoLastStep: () -> Unit,
    onSelectShell: (CoverageShell) -> Unit,
    onQuickLogPlay: (PlayOutcomeTag, String, Int?) -> Unit,
    onDeletePlayLog: (PlayCallLogEntity) -> Unit
) {
    val palette = LocalSportsPalette.current
    var showInlineStartForm by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sideline Coach (${state.activeGame.shortLabel})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                TextButton(onClick = onDismiss) {
                    Text("Done", color = palette.teamAccent, fontWeight = FontWeight.Bold)
                }
            }

            if (showInlineStartForm || state.session == null || state.session.isArchivedCompletedGame) {
                InlineStartLiveGameCard(
                    defaultTeamName = state.program?.teamName.orEmpty(),
                    onStart = { team, opp, qtr, mins ->
                        onStartFreshMatchup(team, opp, qtr, mins)
                        showInlineStartForm = false
                    }
                )
            } else {
                LiveCoachInteractiveSection(
                    state = state,
                    onOpenStartMatchupModal = { showInlineStartForm = true },
                    onArchiveCompletedGameAndSyncVault = {
                        onArchiveCompletedGameAndSyncVault()
                        onDismiss()
                    },
                    onStepDistance = onStepDistance,
                    onStepYardLine = onStepYardLine,
                    onCycleDown = onCycleDown,
                    onCycleQuarter = onCycleQuarter,
                    onCycleHash = onCycleHash,
                    onStepScore = onStepScore,
                    onStepClock = onStepClock,
                    onStepMyTimeouts = onStepMyTimeouts,
                    onStepOppTimeouts = onStepOppTimeouts,
                    onStepKickerKpw = onStepKickerKpw,
                    onStepWindMph = onStepWindMph,
                    onTogglePossession = onTogglePossession,
                    onToggleAutoAdvanceSpot = onToggleAutoAdvanceSpot,
                    onStartNextDrive = onStartNextDrive,
                    onUndoLastStep = onUndoLastStep,
                    onSelectShell = onSelectShell,
                    onQuickLogPlay = onQuickLogPlay,
                    onDeletePlayLog = onDeletePlayLog
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun LiveCoachInteractiveSection(
    state: GameDayUiState,
    onOpenStartMatchupModal: () -> Unit,
    onArchiveCompletedGameAndSyncVault: () -> Unit,
    onStepDistance: (Int) -> Unit,
    onStepYardLine: (Int) -> Unit,
    onCycleDown: () -> Unit,
    onCycleQuarter: () -> Unit,
    onCycleHash: () -> Unit,
    onStepScore: (Boolean, Int) -> Unit,
    onStepClock: (Int) -> Unit,
    onStepMyTimeouts: (Int) -> Unit,
    onStepOppTimeouts: (Int) -> Unit,
    onStepKickerKpw: (Int) -> Unit,
    onStepWindMph: (Int) -> Unit,
    onTogglePossession: () -> Unit,
    onToggleAutoAdvanceSpot: () -> Unit,
    onStartNextDrive: (Int) -> Unit,
    onUndoLastStep: () -> Unit,
    onSelectShell: (CoverageShell) -> Unit,
    onQuickLogPlay: (PlayOutcomeTag, String, Int?) -> Unit,
    onDeletePlayLog: (PlayCallLogEntity) -> Unit
) {
    val palette = LocalSportsPalette.current
    val session = state.session?.takeIf { !it.isArchivedCompletedGame }

    if (session == null) {
        DynastyEmptyStateCard(
            title = "Optional In-Game Sideline Coach",
            subtitle = "Get real-time 4th-down win-probability calls, 2-point conversion guidance, end-of-half clock math, and coverage counter plays while you play.",
            ctaLabel = "Start Live Game Session",
            onCtaClick = onOpenStartMatchupModal
        )
        return
    }

    var customPlayInput by rememberSaveable { mutableStateOf("") }
    var stagedYards by rememberSaveable { mutableStateOf<Int?>(null) }
    var showEnvControls by rememberSaveable { mutableStateOf(false) }

    val clockFormatted = String.format(
        Locale.US,
        "%02d:%02d",
        session.clockSecondsRemaining / 60,
        session.clockSecondsRemaining % 60
    )
    val qLabel = if (session.quarter == 5) "OT" else "Q${session.quarter}"
    val spotText = if (session.yardLineFromOwnGoal > 50) {
        "Opp ${100 - session.yardLineFromOwnGoal}"
    } else {
        "Own ${session.yardLineFromOwnGoal}"
    }
    val downLabel = when (session.currentDown) {
        1 -> "1st"
        2 -> "2nd"
        3 -> "3rd"
        else -> "4th"
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SportsCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.teamAccent.copy(alpha = 0.14f),
                            modifier = Modifier.clickable { onCycleQuarter() }
                        ) {
                            Text(
                                text = "$qLabel • $clockFormatted",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = palette.teamAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.surfaceMuted,
                            border = BorderStroke(1.dp, palette.hairline),
                            modifier = Modifier.clickable { onTogglePossession() }
                        ) {
                            Text(
                                text = if (state.weHavePossession) "Offense" else "Defense",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    TextButton(onClick = onOpenStartMatchupModal) {
                        Text("New Game", color = palette.textSecondary)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ScoreControlBox(
                        teamName = state.program?.teamName ?: "My Team",
                        score = session.myScore,
                        timeouts = session.myTimeouts,
                        onAddTd = { onStepScore(true, 7) },
                        onAddFg = { onStepScore(true, 3) },
                        onMinusOne = { onStepScore(true, -1) },
                        onStepTimeout = { onStepMyTimeouts(if (session.myTimeouts > 0) -1 else 3) },
                        modifier = Modifier.weight(1f)
                    )
                    ScoreControlBox(
                        teamName = session.opponentName,
                        score = session.oppScore,
                        timeouts = session.oppTimeouts,
                        onAddTd = { onStepScore(false, 7) },
                        onAddFg = { onStepScore(false, 3) },
                        onMinusOne = { onStepScore(false, -1) },
                        onStepTimeout = { onStepOppTimeouts(if (session.oppTimeouts > 0) -1 else 3) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickActionPill("Next Qtr", onClick = onCycleQuarter, modifier = Modifier.weight(1f))
                    QuickActionPill("-40s Play", onClick = { onStepClock(-40) }, modifier = Modifier.weight(1f))
                    QuickActionPill("-15s", onClick = { onStepClock(-15) }, modifier = Modifier.weight(1f))
                    QuickActionPill("+30s", onClick = { onStepClock(30) }, modifier = Modifier.weight(1f))
                }
            }
        }

        // Field & Down/Distance
        SportsCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$downLabel & ${session.yardsToGain} at $spotText",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.undoBannerLabel?.let {
                            TextButton(onClick = onUndoLastStep) {
                                Text("Undo", color = palette.teamAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.surfaceMuted,
                            modifier = Modifier.clickable { onCycleHash() }
                        ) {
                            Text(
                                text = "${session.currentHash.label} Hash",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                SidelineFieldCanvas(
                    gameTitle = state.activeGame,
                    yardLineFromOwnGoal = session.yardLineFromOwnGoal,
                    yardsToGain = session.yardsToGain,
                    hashMark = session.currentHash,
                    maxFgRangeYards = state.fourthDownRec?.maxEffectiveFgRangeYards ?: 55,
                    windMph = state.stadiumWindMph,
                    windAxis = state.windAxis,
                    driveStartYardLine = if (state.weHavePossession) state.driveMomentum.activeDriveStartYardLine else null,
                    driveBadgeText = "Drive #${session.activeDriveNumber}"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickActionPill("Down (${session.currentDown})", onClick = onCycleDown, modifier = Modifier.weight(1.1f))
                    QuickActionPill("Dist -1", onClick = { onStepDistance(-1) }, modifier = Modifier.weight(1f))
                    QuickActionPill("Dist +2", onClick = { onStepDistance(2) }, modifier = Modifier.weight(1f))
                    QuickActionPill("1st & 10", onClick = { onStartNextDrive(session.yardLineFromOwnGoal) }, modifier = Modifier.weight(1.1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickActionPill("Spot -5", onClick = { onStepYardLine(-5) }, modifier = Modifier.weight(1f))
                    QuickActionPill("Spot +5", onClick = { onStepYardLine(5) }, modifier = Modifier.weight(1f))
                    QuickActionPill("Spot +15", onClick = { onStepYardLine(15) }, modifier = Modifier.weight(1f))
                    QuickActionPill("New Drive", onClick = { onStartNextDrive(25) }, modifier = Modifier.weight(1.1f))
                }
            }
        }

        // Coach's Recommendation Card
        val fourth = state.fourthDownRec
        val clock = state.clockBurnPlan
        val twoPt = state.twoPointRec
        val headlineCall = when {
            clock?.canKneelOutImmediately == true -> "Victory Formation — Kneel Out"
            !state.weHavePossession -> "Defense: ${state.defensiveCallSheet.recommendedShellAndContain}"
            fourth != null -> "${fourth.recommendedCall.label} (+${fourth.winProbDeltaPct}% Win Edge)"
            else -> "Play Call Ready"
        }
        val plainWhy = if (!state.weHavePossession) {
            "${state.defensiveCallSheet.cfbShellDisguiseCue} • ${state.defensiveCallSheet.maddenCoachingAdjustments}"
        } else {
            OnDeviceCoachingBrain.synthesizeTacticalExplanation(
                gameTitle = state.activeGame,
                down = session.currentDown,
                yardsToGain = session.yardsToGain,
                yardLineFromOwnGoal = session.yardLineFromOwnGoal,
                hashMark = session.currentHash,
                windMph = state.stadiumWindMph,
                rec = fourth
            )
        }

        SportsCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COACH RECOMMENDATION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.teamAccent
                    )
                    TextButton(
                        onClick = { showEnvControls = !showEnvControls },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "Kicker ${state.kickerKpw} KPW • Wind ${state.stadiumWindMph} mph",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary
                        )
                    }
                }
                Text(
                    text = headlineCall,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (fourth?.recommendedCall == FourthDownCall.GO_FOR_IT) palette.winGreen else palette.textPrimary
                )
                Text(
                    text = plainWhy,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    twoPt?.let { tp ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceMuted,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("After TD", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Text(
                                    text = if (tp.shouldGoForTwo) "Go For 2" else "Kick PAT (1 Pt)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                    clock?.let { cp ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceMuted,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Clock", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                Text(
                                    text = cp.directive,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (showEnvControls) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        QuickActionPill("KPW -2", onClick = { onStepKickerKpw(-2) }, modifier = Modifier.weight(1f))
                        QuickActionPill("KPW +2", onClick = { onStepKickerKpw(2) }, modifier = Modifier.weight(1f))
                        QuickActionPill("Wind -5", onClick = { onStepWindMph(-5) }, modifier = Modifier.weight(1f))
                        QuickActionPill("Wind +5", onClick = { onStepWindMph(5) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Coverage Shell & Play Logger
        SportsCard {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (state.weHavePossession) "Coverage Seen & Play Log" else "Defensive Shell Call",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )

                CoverageShell.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { shell ->
                            val selected = state.selectedShell == shell
                            OutlinedButton(
                                onClick = { onSelectShell(shell) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) palette.teamAccent.copy(alpha = 0.12f) else palette.surfaceMuted,
                                    contentColor = if (selected) palette.teamAccent else palette.textPrimary
                                ),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) palette.teamAccent else palette.hairline
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CoverageShellDiagramCanvas(shell = shell, isSelected = selected)
                                    Text(
                                        text = shell.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                val topCounter = state.bayesianRankedCounters.firstOrNull()
                if (state.weHavePossession && topCounter != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surfaceMuted,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Suggested Beater vs ${state.selectedShell.shortLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.winGreen
                            )
                            Text(
                                text = "${topCounter.note.formationName} — ${topCounter.note.playName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = topCounter.note.primaryReadAndHotRoute,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                SportsTextField(
                    value = customPlayInput,
                    onValueChange = { customPlayInput = it },
                    label = "Optional play name"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick Yards:", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Auto-move spot", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Switch(checked = state.autoAdvanceSpotOnPlayLog, onCheckedChange = { onToggleAutoAdvanceSpot() })
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LIVE_YARD_CHIPS.forEach { yds ->
                        val picked = stagedYards == yds
                        FilterChip(
                            selected = picked,
                            onClick = { stagedYards = if (picked) null else yds },
                            label = { Text(if (yds >= 0) "+${yds}y" else "${yds}y") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.teamAccent.copy(alpha = 0.15f),
                                selectedLabelColor = palette.teamAccent
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onQuickLogPlay(PlayOutcomeTag.WORKED, customPlayInput, stagedYards)
                            customPlayInput = ""
                            stagedYards = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.winGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Play Worked", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onQuickLogPlay(PlayOutcomeTag.BURNED_COVERAGE, customPlayInput, stagedYards)
                            customPlayInput = ""
                            stagedYards = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.lossRed,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Got Burned", fontWeight = FontWeight.Bold)
                    }
                }

                if (state.recentLogs.isNotEmpty()) {
                    HorizontalDivider(color = palette.hairline)
                    state.recentLogs.take(4).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${log.playConcept} (${if (log.yardsGained >= 0) "+${log.yardsGained}" else "${log.yardsGained}"}y • ${log.down}&${log.distance})",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onDeletePlayLog(log) }) {
                                Text("Remove", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = onArchiveCompletedGameAndSyncVault,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.teamAccent,
                contentColor = palette.onTeamAccent
            )
        ) {
            Text(
                text = "Finish Game & Save Score (${session.myScore}–${session.oppScore})",
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ScoreControlBox(
    teamName: String,
    score: Int,
    timeouts: Int,
    onAddTd: () -> Unit,
    onAddFg: () -> Unit,
    onMinusOne: () -> Unit,
    onStepTimeout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceMuted,
        border = BorderStroke(1.dp, palette.hairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = teamName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$timeouts TO",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.teamAccent,
                    modifier = Modifier.clickable { onStepTimeout() }
                )
            }
            Text(
                text = "$score",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = palette.textPrimary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                QuickActionPill("+7", onClick = onAddTd, modifier = Modifier.weight(1f))
                QuickActionPill("+3", onClick = onAddFg, modifier = Modifier.weight(1f))
                QuickActionPill("-1", onClick = onMinusOne, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.hairline),
        modifier = modifier.heightIn(min = 36.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScheduleMetricBox(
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
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
        }
    }
}

@Composable
private fun AppleSportsGameResultCard(
    activeGame: com.sidelineiq.app.core.model.GameTitle,
    game: GameSessionEntity,
    onPhotoClick: (String) -> Unit,
    onAddPhotosClick: () -> Unit
) {
    val palette = LocalSportsPalette.current
    val oppPreset = TeamCatalog.resolveTeam(game.opponentName, activeGame)
    val highlightPhotos = remember(game.highlightPhotoPaths) {
        SidelineMediaStore.decodePhotoPathList(game.highlightPhotoPaths)
    }
    val won = game.myScore > game.oppScore
    val lost = game.myScore < game.oppScore
    val badgeColor = when {
        won -> palette.winGreen
        lost -> palette.lossRed
        else -> palette.goldStar
    }
    val letter = when {
        won -> "W"
        lost -> "L"
        else -> "T"
    }
    val cleanNote = game.completedRecapHeadline
        .substringAfter("|", "")
        .trim()

    SportsCard(contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "WK ${game.sessionWeekNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary
                    )
                    TeamCrestBadge(teamPreset = oppPreset, size = 38.dp)
                    Column {
                        Text(
                            text = oppPreset.fullDisplayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (oppPreset.conferenceOrDivision.isNotBlank()) {
                            Text(
                                text = oppPreset.conferenceOrDivision,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeColor.copy(alpha = 0.13f)
                ) {
                    Text(
                        text = "$letter ${game.myScore}–${game.oppScore}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (cleanNote.isNotBlank()) {
                Text(
                    text = cleanNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }

            EditorialHighlightPhotoStrip(
                photoPaths = highlightPhotos,
                onPhotoClick = onPhotoClick,
                onAddPhotoClick = onAddPhotosClick
            )
        }
    }
}

@Composable
private fun PlaybookCleanCard(
    note: PlaybookCounterNoteEntity,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalSportsPalette.current
    val slotLabel = AudibleSlot.entries.firstOrNull { it.name == note.audibleSlotTag }?.shortPill
        ?: note.audibleSlotTag

    SportsCard(contentPadding = 14.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${note.formationName} — ${note.playName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Beats ${note.targetShell.shortLabel} • ${note.preferredFieldZone.label} • $slotLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.teamAccent
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onToggleStar) {
                        Text(
                            text = if (note.isStarredBreadAndButter) "★" else "☆",
                            color = if (note.isStarredBreadAndButter) palette.goldStar else palette.textSecondary
                        )
                    }
                    TextButton(onClick = onDelete) {
                        Text("Delete", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                }
            }
            if (note.primaryReadAndHotRoute.isNotBlank()) {
                Text(
                    text = note.primaryReadAndHotRoute,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
private fun InlineStartLiveGameCard(
    defaultTeamName: String,
    onStart: (teamName: String, opponentName: String, quarter: Int, clockMinutes: Int) -> Unit
) {
    val palette = LocalSportsPalette.current
    var team by rememberSaveable { mutableStateOf(defaultTeamName) }
    var opponent by rememberSaveable { mutableStateOf("") }
    var quarterText by rememberSaveable { mutableStateOf("1") }
    var minsText by rememberSaveable { mutableStateOf("6") }

    SportsCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Start Live Game Session",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            SportsTextField(value = team, onValueChange = { team = it }, label = "Your Team")
            SportsTextField(value = opponent, onValueChange = { opponent = it }, label = "Opponent Team")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(
                    value = quarterText,
                    onValueChange = { quarterText = it },
                    label = "Quarter",
                    isNumeric = true,
                    modifier = Modifier.weight(1f)
                )
                SportsTextField(
                    value = minsText,
                    onValueChange = { minsText = it },
                    label = "Minutes",
                    isNumeric = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = {
                    onStart(
                        team.trim().ifBlank { "My Team" },
                        opponent.trim().ifBlank { "Opponent" },
                        quarterText.toIntOrNull()?.coerceIn(1, 5) ?: 1,
                        minsText.toIntOrNull()?.coerceIn(1, 15) ?: 6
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
                Text("Start Live Coach", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun QuickLogCompletedGameSheet(
    activeGame: com.sidelineiq.app.core.model.GameTitle,
    myTeamName: String,
    currentConference: String,
    defaultOpponent: String,
    weekNumber: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, String, List<String>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = LocalSportsPalette.current
    var opponent by rememberSaveable { mutableStateOf(defaultOpponent) }
    var myScore by rememberSaveable { mutableStateOf("") }
    var oppScore by rememberSaveable { mutableStateOf("") }
    var recapNote by rememberSaveable { mutableStateOf("") }
    var highlightPhotosEncoded by rememberSaveable { mutableStateOf("") }
    val highlightPhotos = remember(highlightPhotosEncoded) {
        SidelineMediaStore.decodePhotoPathList(highlightPhotosEncoded)
    }

    val multiHighlightPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val imported = uris.mapNotNull { u ->
                    SidelineMediaStore.importPickerPhotoToInternalMedia(
                        context = context,
                        sourceUri = u,
                        prefix = "game_highlight",
                        kind = MediaPhotoKind.WIDE_BANNER_OR_HIGHLIGHT
                    )
                }
                highlightPhotosEncoded = SidelineMediaStore.encodePhotoPathList(highlightPhotos + imported)
            }
        }
    }

    val quickOpps = remember(activeGame, currentConference, myTeamName) {
        val all = TeamCatalog.teamsForGame(activeGame).filter { !it.name.equals(myTeamName, ignoreCase = true) }
        val sameConf = all.filter { it.conferenceOrDivision.equals(currentConference, ignoreCase = true) }
        (sameConf + all).distinctBy { it.name }.take(12)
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
                text = "Log Week $weekNumber Result",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            SportsTextField(value = opponent, onValueChange = { opponent = it }, label = "Opponent Team")

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickOpps.forEach { opp ->
                    FilterChip(
                        selected = opponent.equals(opp.name, ignoreCase = true),
                        onClick = { opponent = opp.name },
                        label = { Text(opp.name) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SportsTextField(
                    value = myScore,
                    onValueChange = { myScore = it },
                    label = "$myTeamName Score",
                    isNumeric = true,
                    modifier = Modifier.weight(1f)
                )
                SportsTextField(
                    value = oppScore,
                    onValueChange = { oppScore = it },
                    label = "Opponent Score",
                    isNumeric = true,
                    modifier = Modifier.weight(1f)
                )
            }
            SportsTextField(
                value = recapNote,
                onValueChange = { recapNote = it },
                label = "Optional highlight or recap note"
            )
            EditorialHighlightPhotoStrip(
                photoPaths = highlightPhotos,
                onPhotoClick = { target ->
                    highlightPhotosEncoded = SidelineMediaStore.encodePhotoPathList(
                        highlightPhotos.filterNot { it == target }
                    )
                },
                onAddPhotoClick = {
                    multiHighlightPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
            Button(
                onClick = {
                    onSave(
                        opponent.trim().ifBlank { "Opponent" },
                        myScore.toIntOrNull() ?: 0,
                        oppScore.toIntOrNull() ?: 0,
                        recapNote.trim(),
                        highlightPhotos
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
                Text("Save Final Score & Advance Week", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun StartLiveMatchupSheet(
    currentTeamName: String,
    onDismiss: () -> Unit,
    onStart: (String, String, Int, Int) -> Unit
) {
    val palette = LocalSportsPalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            InlineStartLiveGameCard(defaultTeamName = currentTeamName, onStart = onStart)
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AddPlaybookCounterSheet(
    defaultShell: CoverageShell,
    onDismiss: () -> Unit,
    onSave: (CoverageShell, FieldZone, String, String, String, AudibleSlot, String, Boolean) -> Unit
) {
    val palette = LocalSportsPalette.current
    var formation by rememberSaveable { mutableStateOf("") }
    var playName by rememberSaveable { mutableStateOf("") }
    var readNote by rememberSaveable { mutableStateOf("") }
    var hotRoutes by rememberSaveable { mutableStateOf("") }
    var selectedShell by rememberSaveable { mutableStateOf(defaultShell) }
    var selectedSlot by rememberSaveable { mutableStateOf(AudibleSlot.SQUARE_X) }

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
                text = "Add Playbook Concept",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            SportsTextField(value = formation, onValueChange = { formation = it }, label = "Formation (e.g. Gun Trips TE)")
            SportsTextField(value = playName, onValueChange = { playName = it }, label = "Play Name (e.g. PA Crossers)")
            SportsTextField(value = readNote, onValueChange = { readNote = it }, label = "Primary Read")
            SportsTextField(value = hotRoutes, onValueChange = { hotRoutes = it }, label = "Optional Hot Routes")

            Text("Beats Coverage", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoverageShell.entries.forEach { shell ->
                    FilterChip(
                        selected = selectedShell == shell,
                        onClick = { selectedShell = shell },
                        label = { Text(shell.shortLabel) }
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AudibleSlot.entries.forEach { slot ->
                    FilterChip(
                        selected = selectedSlot == slot,
                        onClick = { selectedSlot = slot },
                        label = { Text(slot.shortPill) }
                    )
                }
            }

            Button(
                onClick = {
                    if (playName.isNotBlank()) {
                        onSave(
                            selectedShell,
                            FieldZone.OPEN_FIELD,
                            formation.trim().ifBlank { "Custom" },
                            playName.trim(),
                            readNote.trim(),
                            selectedSlot,
                            hotRoutes.trim(),
                            true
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
                Text("Save Play", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ImportPlaybookJsonSheet(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    val palette = LocalSportsPalette.current
    var rawJson by rememberSaveable { mutableStateOf("") }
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
                text = "Import Playbook JSON",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            SportsTextField(value = rawJson, onValueChange = { rawJson = it }, label = "Paste Playbook JSON")
            Button(
                onClick = { if (rawJson.isNotBlank()) onImport(rawJson.trim()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.teamAccent,
                    contentColor = palette.onTeamAccent
                )
            ) {
                Text("Import Plays", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
