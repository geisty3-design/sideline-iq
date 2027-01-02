package com.sidelineiq.app.feature.gameday

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.CoverageShellDiagramCanvas
import com.sidelineiq.app.core.designsystem.DynastyEmptyStateCard
import com.sidelineiq.app.core.designsystem.DynastySectionHeader
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineCardElevated
import com.sidelineiq.app.core.designsystem.SidelineFieldCanvas
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import com.sidelineiq.app.core.model.AudibleSlot
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.data.local.entity.GameSessionEntity
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.domain.ai.OnDeviceCoachingBrain
import com.sidelineiq.app.domain.gameday.FourthDownCall
import java.util.Locale

private val LIVE_YARD_CHIPS = listOf(-4, 0, 4, 8, 15, 25)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesAndCoachScreen(
    contentPadding: PaddingValues,
    state: GameDayUiState,
    onQuickLogCompletedGame: (opponentName: String, myScore: Int, oppScore: Int, recapNote: String) -> Unit,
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
    val accent = MaterialTheme.colorScheme.primary

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showQuickScoreSheet by rememberSaveable { mutableStateOf(false) }
    var showStartLiveSheet by rememberSaveable { mutableStateOf(false) }
    var showAddPlaySheet by rememberSaveable { mutableStateOf(false) }
    var showImportJsonSheet by rememberSaveable { mutableStateOf(false) }
    var playbookSearchQuery by rememberSaveable { mutableStateOf("") }

    val archivedGames = state.archivedScheduleGames
    val wins = archivedGames.count { it.myScore > it.oppScore }
    val losses = archivedGames.count { it.myScore < it.oppScore }
    val ties = archivedGames.count { it.myScore == it.oppScore }
    val recordLabel = buildString {
        append("$wins-$losses")
        if (ties > 0) append("-$ties")
    }
    val avgPf = if (archivedGames.isNotEmpty()) {
        String.format(Locale.US, "%.1f", archivedGames.map { it.myScore }.average())
    } else "--"
    val avgPa = if (archivedGames.isNotEmpty()) {
        String.format(Locale.US, "%.1f", archivedGames.map { it.oppScore }.average())
    } else "--"
    val pointDiff = archivedGames.sumOf { it.myScore - it.oppScore }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DynastySegmentedPills(
                options = listOf("Schedule & Recaps", "Live Coach", "Playbook (${state.customCounters.size})"),
                selectedIndex = selectedSubTab,
                onSelect = { selectedSubTab = it }
            )
        }

        state.loadedOpponentPresetBanner?.let { banner ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SidelineCardElevated,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        when (selectedSubTab) {
            // =========================================================================
            // SUB-TAB 0: SCHEDULE & RECAPS
            // =========================================================================
            0 -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${state.program?.teamName ?: state.activeGame.shortLabel} Season Schedule",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Year ${state.program?.seasonYear ?: 2027} • Week ${state.program?.weekNumber ?: 1}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HudMutedText
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = accent.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = recordLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ScheduleMetricTile("Games", "${archivedGames.size}", Color.White, Modifier.weight(1f))
                                ScheduleMetricTile("Pts / Gm", avgPf, CfbEmerald, Modifier.weight(1f))
                                ScheduleMetricTile("Allowed", avgPa, TacticalAmber, Modifier.weight(1f))
                                ScheduleMetricTile(
                                    "Diff",
                                    if (pointDiff > 0) "+$pointDiff" else "$pointDiff",
                                    if (pointDiff >= 0) CfbEmerald else AlertCrimson,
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
                                        .weight(1f)
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = Color.Black
                                    )
                                ) {
                                    Text(
                                        text = "Log Game Score",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (state.session != null && !state.session.isArchivedCompletedGame) {
                                            selectedSubTab = 1
                                        } else {
                                            showStartLiveSheet = true
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, SidelineCardBorder)
                                ) {
                                    Text(
                                        text = if (state.session != null && !state.session.isArchivedCompletedGame) {
                                            "Resume Live Game"
                                        } else {
                                            "Start Live Game"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                val liveSession = state.session?.takeIf { !it.isArchivedCompletedGame }
                if (liveSession != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SidelineCardElevated,
                            border = BorderStroke(1.dp, CfbEmerald.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedSubTab = 1 }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "IN PROGRESS • Q${liveSession.quarter}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CfbEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${state.program?.teamName ?: "My Team"} ${liveSession.myScore} — ${liveSession.opponentName} ${liveSession.oppScore}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Tap to open Live Game-Day Coach or finish & archive",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = HudMutedText
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onArchiveCompletedGameAndSyncVault("") },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CfbEmerald)
                                ) {
                                    Text("Finish", color = CfbEmerald, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (archivedGames.isEmpty()) {
                    item {
                        DynastyEmptyStateCard(
                            title = "No Completed Games Logged Yet",
                            subtitle = "Finish a game in EA Sports ${state.activeGame.shortLabel} and tap 'Log Game Score' to track your season record, point differential, and weekly recaps.",
                            ctaLabel = "Log First Game Score",
                            onCtaClick = { showQuickScoreSheet = true }
                        )
                    }
                } else {
                    item {
                        DynastySectionHeader(title = "Completed Games (${archivedGames.size})")
                    }
                    items(archivedGames, key = { it.id }) { game ->
                        CompletedGameRecapCard(
                            teamName = state.program?.teamName ?: "My Team",
                            game = game
                        )
                    }
                }
            }

            // =========================================================================
            // SUB-TAB 1: LIVE GAME-DAY COACH
            // =========================================================================
            1 -> {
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

            // =========================================================================
            // SUB-TAB 2: PLAYBOOK & AUDIBLES
            // =========================================================================
            2 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SidelineTextField(
                            value = playbookSearchQuery,
                            onValueChange = { playbookSearchQuery = it },
                            label = "Search formation, play, or coverage...",
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { showAddPlaySheet = true },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color.Black
                            )
                        ) {
                            Text("+ Add Play", fontWeight = FontWeight.Bold)
                        }
                    }
                }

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
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SidelineCardBorder)
                        ) {
                            Text("Copy Playbook JSON", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { showImportJsonSheet = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SidelineCardBorder)
                        ) {
                            Text("Import Playbook JSON", style = MaterialTheme.typography.labelMedium, color = Color.White)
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
                            title = "Your Custom Playbook Is Clean",
                            subtitle = "Save your favorite money plays, hot routes, and coverage beaters so Sideline IQ recommends them automatically during games.",
                            ctaLabel = "+ Add First Play",
                            onCtaClick = { showAddPlaySheet = true }
                        )
                    }
                } else {
                    items(filteredPlays, key = { it.id }) { note ->
                        PlaybookNoteCleanCard(
                            note = note,
                            onToggleStar = { onToggleStarPlaybookCounter(note) },
                            onDelete = { onDeletePlaybookCounter(note) }
                        )
                    }
                }
            }
        }
    }

    if (showQuickScoreSheet) {
        QuickLogCompletedGameSheet(
            defaultOpponent = state.session?.takeIf { !it.isArchivedCompletedGame }?.opponentName.orEmpty(),
            weekNumber = state.program?.weekNumber ?: 1,
            onDismiss = { showQuickScoreSheet = false },
            onSave = { opp, myPts, oppPts, recap ->
                onQuickLogCompletedGame(opp, myPts, oppPts, recap)
                showQuickScoreSheet = false
            }
        )
    }

    if (showStartLiveSheet) {
        StartLiveMatchupSheet(
            currentTeamName = state.program?.teamName.orEmpty(),
            currentSeasonYear = state.program?.seasonYear ?: 2027,
            currentWeek = state.program?.weekNumber ?: 1,
            currentConf = state.program?.conferenceOrDivision.orEmpty(),
            currentOffPb = state.program?.offensivePlaybook.orEmpty(),
            currentDefPb = state.program?.defensivePlaybook.orEmpty(),
            currentLogo = state.program?.teamLogoPath,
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
                selectedSubTab = 1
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
 * Pull-up Live Game-Day Coach Bottom Sheet so the user can summon the situational 4th-down,
 * clock, and play-call assistant directly over the Home Dashboard or any tab!
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var showInlineStartForm by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OledTrueBlack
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
                    text = "Live Game-Day Coach (${state.activeGame.shortLabel})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                TextButton(onClick = onDismiss) {
                    Text("Done", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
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
    val session = state.session?.takeIf { !it.isArchivedCompletedGame }
    val accent = MaterialTheme.colorScheme.primary

    if (session == null) {
        DynastyEmptyStateCard(
            title = "Ready for Kickoff",
            subtitle = "Start a live game session to get instant 4th-down calls, 2-point math, clock-burn plans, 100-yard field visualization, and coverage counter suggestions.",
            ctaLabel = "Start Live Matchup",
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
        // 1. Clean Broadcast Scoreboard & Clock Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, SidelineCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
                            color = accent.copy(alpha = 0.16f),
                            modifier = Modifier.clickable { onCycleQuarter() }
                        ) {
                            Text(
                                text = "$qLabel • $clockFormatted",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (state.weHavePossession) CfbEmerald.copy(alpha = 0.18f) else TacticalAmber.copy(alpha = 0.18f),
                            modifier = Modifier.clickable { onTogglePossession() }
                        ) {
                            Text(
                                text = if (state.weHavePossession) "Offense (Tap to Flip)" else "Defense (Tap to Flip)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (state.weHavePossession) CfbEmerald else TacticalAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    TextButton(onClick = onOpenStartMatchupModal) {
                        Text("New Game", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
                    }
                }

                // Score Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScoreControlBox(
                        teamName = state.program?.teamName ?: "My Team",
                        score = session.myScore,
                        timeouts = session.myTimeouts,
                        accent = CfbEmerald,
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
                        accent = TacticalAmber,
                        onAddTd = { onStepScore(false, 7) },
                        onAddFg = { onStepScore(false, 3) },
                        onMinusOne = { onStepScore(false, -1) },
                        onStepTimeout = { onStepOppTimeouts(if (session.oppTimeouts > 0) -1 else 3) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quick Clock Chips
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

        // 2. 100-Yard Field Visualizer + Ball Spot & Down Controls
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, SidelineCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$downLabel & ${session.yardsToGain} at $spotText",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.undoBannerLabel?.let {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = TacticalAmber.copy(alpha = 0.2f),
                                modifier = Modifier.clickable { onUndoLastStep() }
                            ) {
                                Text(
                                    text = "Undo",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TacticalAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SidelineCardElevated,
                            modifier = Modifier.clickable { onCycleHash() }
                        ) {
                            Text(
                                text = "${session.currentHash.label} Hash",
                                style = MaterialTheme.typography.labelSmall,
                                color = HudMutedText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                    QuickActionPill("New Drive (25)", onClick = { onStartNextDrive(25) }, modifier = Modifier.weight(1.3f))
                }
            }
        }

        // 3. Plain-English Coaching Recommendation Card (4th Down, 2-Pt & Clock)
        val fourth = state.fourthDownRec
        val clock = state.clockBurnPlan
        val twoPt = state.twoPointRec
        val callColor = when {
            clock?.canKneelOutImmediately == true -> CfbEmerald
            !state.weHavePossession -> TacticalAmber
            fourth?.recommendedCall == FourthDownCall.GO_FOR_IT -> CfbEmerald
            fourth?.recommendedCall == FourthDownCall.FIELD_GOAL -> TacticalAmber
            else -> MaddenElectricBlue
        }
        val headlineCall = when {
            clock?.canKneelOutImmediately == true -> "VICTORY FORMATION — KNEEL OUT"
            !state.weHavePossession -> "DEFENSE: ${state.defensiveCallSheet.recommendedShellAndContain}"
            fourth != null -> "${fourth.recommendedCall.label} (+${fourth.winProbDeltaPct}% Win Edge)"
            else -> "PLAY CALL READY"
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

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SidelineCardElevated,
            border = BorderStroke(1.5.dp, callColor.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "COACH'S CALL",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = callColor
                    )
                    TextButton(
                        onClick = { showEnvControls = !showEnvControls },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "Kicker ${state.kickerKpw} KPW • Wind ${state.stadiumWindMph} mph",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudMutedText
                        )
                    }
                }
                Text(
                    text = headlineCall,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = plainWhy,
                    style = MaterialTheme.typography.bodyMedium,
                    color = HudMutedText
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    twoPt?.let { tp ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SidelineCard,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("After TD (PAT / 2-Pt)", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
                                Text(
                                    text = if (tp.shouldGoForTwo) "Go For 2" else "Kick PAT (1 Pt)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (tp.shouldGoForTwo) TacticalAmber else Color.White
                                )
                            }
                        }
                    }
                    clock?.let { cp ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SidelineCard,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Clock Management", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
                                Text(
                                    text = cp.directive,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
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

        // 4. Coverage Shell Tracker & 1-Tap Play Logger
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SidelineCard,
            border = BorderStroke(1.dp, SidelineCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (state.weHavePossession) {
                        "Opponent Coverage Seen & Counter Suggestion"
                    } else {
                        "Your Defensive Shell Call"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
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
                                    .heightIn(min = 50.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) accent.copy(alpha = 0.16f) else SidelineCardElevated,
                                    contentColor = if (selected) Color.White else HudMutedText
                                ),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) accent else SidelineCardBorder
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
                        color = SidelineCardElevated,
                        border = BorderStroke(1.dp, CfbEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Suggested Beater vs ${state.selectedShell.shortLabel} (${topCounter.posteriorWinRatePct}% Win)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CfbEmerald
                            )
                            Text(
                                text = "${topCounter.note.formationName} — ${topCounter.note.playName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = topCounter.note.primaryReadAndHotRoute,
                                style = MaterialTheme.typography.bodySmall,
                                color = HudMutedText
                            )
                        }
                    }
                }

                SidelineTextField(
                    value = customPlayInput,
                    onValueChange = { customPlayInput = it },
                    label = "Optional play name (e.g. Mesh Spot, Inside Zone)"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Yards (auto-moves ball spot):",
                        style = MaterialTheme.typography.labelSmall,
                        color = HudMutedText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Auto-Spot", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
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
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = accent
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
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CfbEmerald,
                            contentColor = Color.Black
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
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AlertCrimson,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Got Burned", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 5. Recent Play Logs + Finish Game CTA
        if (state.recentLogs.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SidelineCard,
                border = BorderStroke(1.dp, SidelineCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Recent Snaps (${state.recentLogs.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    state.recentLogs.take(5).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${log.playConcept} (${if (log.yardsGained >= 0) "+${log.yardsGained}" else "${log.yardsGained}"} yds)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (log.outcomeTag == PlayOutcomeTag.WORKED) CfbEmerald else Color.White
                                )
                                Text(
                                    text = "${log.down} & ${log.distance} • ${log.opponentShell.shortLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HudMutedText
                                )
                            }
                            TextButton(onClick = { onDeletePlayLog(log) }) {
                                Text("Remove", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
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
                containerColor = accent,
                contentColor = Color.Black
            )
        ) {
            Text(
                text = "Finish Game & Save to Season Schedule (${session.myScore}-${session.oppScore})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun ScoreControlBox(
    teamName: String,
    score: Int,
    timeouts: Int,
    accent: Color,
    onAddTd: () -> Unit,
    onAddFg: () -> Unit,
    onMinusOne: () -> Unit,
    onStepTimeout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SidelineCardElevated,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = teamName,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$timeouts TO",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.clickable { onStepTimeout() }
                )
            }
            Text(
                text = "$score",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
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
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SidelineCardElevated,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = modifier
            .heightIn(min = 38.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ScheduleMetricTile(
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = HudMutedText)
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
private fun CompletedGameRecapCard(
    teamName: String,
    game: GameSessionEntity
) {
    val won = game.myScore > game.oppScore
    val lost = game.myScore < game.oppScore
    val badgeColor = when {
        won -> CfbEmerald
        lost -> AlertCrimson
        else -> TacticalAmber
    }
    val letter = when {
        won -> "W"
        lost -> "L"
        else -> "T"
    }
    val recapParts = game.completedRecapHeadline
        .split("|")
        .map { it.trim() }
        .filter { it.isNotBlank() }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SidelineCard,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = badgeColor.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, badgeColor),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = letter,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Week ${game.sessionWeekNumber} • vs ${game.opponentName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "$teamName ${game.myScore} - ${game.oppScore}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor
                    )
                }
                recapParts.forEach { bullet ->
                    Text(
                        text = "• $bullet",
                        style = MaterialTheme.typography.bodySmall,
                        color = HudMutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaybookNoteCleanCard(
    note: PlaybookCounterNoteEntity,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SidelineCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (note.isStarredBreadAndButter) TacticalAmber.copy(alpha = 0.6f) else SidelineCardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                        color = Color.White
                    )
                    val slotLabel = AudibleSlot.entries.firstOrNull { it.name == note.audibleSlotTag }?.shortPill
                        ?: note.audibleSlotTag
                    Text(
                        text = "Beats ${note.targetShell.shortLabel} • ${note.preferredFieldZone.label} • Audible: $slotLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onToggleStar) {
                        Text(
                            text = if (note.isStarredBreadAndButter) "★ Favorite" else "☆ Star",
                            color = if (note.isStarredBreadAndButter) TacticalAmber else HudMutedText
                        )
                    }
                    TextButton(onClick = onDelete) {
                        Text("Delete", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
                    }
                }
            }
            if (note.primaryReadAndHotRoute.isNotBlank()) {
                Text(
                    text = "Read: ${note.primaryReadAndHotRoute}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White
                )
            }
            if (note.hotRouteShorthand.isNotBlank()) {
                Text(
                    text = "Hot Routes: ${note.hotRouteShorthand}",
                    style = MaterialTheme.typography.bodySmall,
                    color = HudMutedText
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
    var team by rememberSaveable { mutableStateOf(defaultTeamName) }
    var opponent by rememberSaveable { mutableStateOf("") }
    var quarterText by rememberSaveable { mutableStateOf("1") }
    var minsText by rememberSaveable { mutableStateOf("6") }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SidelineCard,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Start Live Game Session",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            SidelineTextField(
                value = team,
                onValueChange = { team = it },
                label = "Your Team Name"
            )
            SidelineTextField(
                value = opponent,
                onValueChange = { opponent = it },
                label = "Opponent Team Name"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SidelineTextField(
                    value = quarterText,
                    onValueChange = { quarterText = it },
                    label = "Quarter (1-4)",
                    modifier = Modifier.weight(1f),
                    isNumeric = true
                )
                SidelineTextField(
                    value = minsText,
                    onValueChange = { minsText = it },
                    label = "Quarter Length (Min)",
                    modifier = Modifier.weight(1f),
                    isNumeric = true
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
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.Black
                )
            ) {
                Text("Kick Off Live Coach", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickLogCompletedGameSheet(
    defaultOpponent: String,
    weekNumber: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, String) -> Unit
) {
    var opponent by rememberSaveable { mutableStateOf(defaultOpponent) }
    var myScore by rememberSaveable { mutableStateOf("") }
    var oppScore by rememberSaveable { mutableStateOf("") }
    var recapNote by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SidelineCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Log Week $weekNumber Final Score",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            SidelineTextField(
                value = opponent,
                onValueChange = { opponent = it },
                label = "Opponent Team"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SidelineTextField(
                    value = myScore,
                    onValueChange = { myScore = it },
                    label = "My Score",
                    modifier = Modifier.weight(1f),
                    isNumeric = true
                )
                SidelineTextField(
                    value = oppScore,
                    onValueChange = { oppScore = it },
                    label = "Opponent Score",
                    modifier = Modifier.weight(1f),
                    isNumeric = true
                )
            }
            SidelineTextField(
                value = recapNote,
                onValueChange = { recapNote = it },
                label = "Optional highlight or storyline note"
            )
            Button(
                onClick = {
                    onSave(
                        opponent.trim().ifBlank { "Opponent" },
                        myScore.toIntOrNull() ?: 0,
                        oppScore.toIntOrNull() ?: 0,
                        recapNote.trim()
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.Black
                )
            ) {
                Text("Save Final Score & Advance Week", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StartLiveMatchupSheet(
    currentTeamName: String,
    currentSeasonYear: Int,
    currentWeek: Int,
    currentConf: String,
    currentOffPb: String,
    currentDefPb: String,
    currentLogo: String?,
    onDismiss: () -> Unit,
    onStart: (String, String, Int, Int) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OledTrueBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            InlineStartLiveGameCard(
                defaultTeamName = currentTeamName,
                onStart = onStart
            )
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPlaybookCounterSheet(
    defaultShell: CoverageShell,
    onDismiss: () -> Unit,
    onSave: (CoverageShell, FieldZone, String, String, String, AudibleSlot, String, Boolean) -> Unit
) {
    var formation by rememberSaveable { mutableStateOf("") }
    var playName by rememberSaveable { mutableStateOf("") }
    var readNote by rememberSaveable { mutableStateOf("") }
    var hotRoutes by rememberSaveable { mutableStateOf("") }
    var selectedShell by rememberSaveable { mutableStateOf(defaultShell) }
    var selectedZone by rememberSaveable { mutableStateOf(FieldZone.OPEN_FIELD) }
    var selectedSlot by rememberSaveable { mutableStateOf(AudibleSlot.SQUARE_X) }
    var starred by rememberSaveable { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SidelineCard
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
                color = Color.White
            )
            SidelineTextField(value = formation, onValueChange = { formation = it }, label = "Formation (e.g. Gun Trips TE)")
            SidelineTextField(value = playName, onValueChange = { playName = it }, label = "Play Name (e.g. PA Crossers)")
            SidelineTextField(value = readNote, onValueChange = { readNote = it }, label = "Primary Read (e.g. Crosser -> Flat)")
            SidelineTextField(value = hotRoutes, onValueChange = { hotRoutes = it }, label = "Optional Hot Routes (e.g. TE Streak)")

            Text("Target Coverage Shell", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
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

            Text("Audible Button Slot", style = MaterialTheme.typography.labelMedium, color = HudMutedText)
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
                            selectedZone,
                            formation.trim().ifBlank { "Custom Formation" },
                            playName.trim(),
                            readNote.trim(),
                            selectedSlot,
                            hotRoutes.trim(),
                            starred
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.Black
                )
            ) {
                Text("Save to Playbook", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ImportPlaybookJsonSheet(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    var rawJson by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SidelineCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Import Playbook JSON Pack",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            SidelineTextField(
                value = rawJson,
                onValueChange = { rawJson = it },
                label = "Paste Playbook JSON Pack"
            )
            Button(
                onClick = { if (rawJson.isNotBlank()) onImport(rawJson.trim()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.Black
                )
            ) {
                Text("Import Plays", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
