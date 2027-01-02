package com.sidelineiq.app.feature.gameday

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.AlertCrimson
import com.sidelineiq.app.core.designsystem.BigThumbButton
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.CoverageShellDiagramCanvas
import com.sidelineiq.app.core.designsystem.DdScheduleRecapItem
import com.sidelineiq.app.core.designsystem.DynastyDashboardMatchupBanner
import com.sidelineiq.app.core.designsystem.DynastyDashboardScheduleRecapCard
import com.sidelineiq.app.core.designsystem.DynastyDashboardTeamHeaderCard
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.HudReadoutCard
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineFieldCanvas
import com.sidelineiq.app.core.designsystem.SidelineHapticCue
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.designsystem.VisualStatBar
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import com.sidelineiq.app.core.model.AcceleratedClockRunoff
import com.sidelineiq.app.core.model.AudibleSlot
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.DefensivePressurePackage
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.OpponentPersonnelGroup
import com.sidelineiq.app.core.model.OpponentThreatTell
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.core.model.WindVectorAxis
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.domain.ai.OnDeviceCoachingBrain
import com.sidelineiq.app.domain.gameday.FourthDownCall
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private val QUICK_YARDAGE_WHEEL = listOf(-5, 0, 3, 5, 8, 12, 18, 25)

@Composable
fun ColumnScope.GameDayTopReadOnlyHud(state: GameDayUiState) {
    val session = state.session
    val program = state.program

    if (session == null) {
        DynastyDashboardTeamHeaderCard(
            crestImagePath = program?.teamLogoPath.orEmpty(),
            crestMonogram = program?.teamName?.take(3) ?: state.activeGame.shortLabel.take(3),
            leagueBadge = "${state.activeGame.shortLabel} • DYNASTY DASHBOARD SIDELINE",
            teamHeadline = program?.teamName ?: "Set Up Your Program & Matchup",
            ovrLabel = "--",
            offLabel = program?.offensivePlaybook?.take(4)?.ifBlank { "--" } ?: "--",
            defLabel = program?.defensivePlaybook?.take(4)?.ifBlank { "--" } ?: "--",
            capOrNilPill = "${state.customCounters.size} PLAYS",
            gaugeValueText = "WK ${program?.weekNumber ?: 1}",
            gaugeCaption = "Ready",
            gaugeProgress = 0.15f,
            accentColor = MaterialTheme.colorScheme.primary
        )
        SidelineFieldCanvas(
            gameTitle = state.activeGame,
            yardLineFromOwnGoal = 25,
            yardsToGain = 10,
            hashMark = HashMark.MIDDLE,
            maxFgRangeYards = 55,
            windMph = state.stadiumWindMph,
            windAxis = state.windAxis
        )
        HudReadoutCard(
            title = "TEAM, SCHEDULE (${state.archivedScheduleGames.size} WK) & PLAYBOOK (${state.customCounters.size})",
            primaryValue = "READY FOR KICKOFF",
            secondaryLine = "Tap '+ Set Up My Team & Start Game' below to pick a Team Crest, enter your matchup, or snap your TV with 5× OCR.",
            accentColor = TacticalAmber
        )
        return
    }

    val clockFormatted = String.format(
        Locale.US,
        "%02d:%02d",
        session.clockSecondsRemaining / 60,
        session.clockSecondsRemaining % 60
    )
    val qLabel = if (session.quarter == 5) "${state.overtimePeriod}OT" else "Q${session.quarter}"
    val spotText = if (session.yardLineFromOwnGoal > 50) {
        "OPP ${100 - session.yardLineFromOwnGoal}"
    } else {
        "OWN ${session.yardLineFromOwnGoal}"
    }
    val modeRuleBadge = if (state.isPostseasonRules) "POST" else "REG"
    val possBadge = if (state.weHavePossession) "OFF DRV#${session.activeDriveNumber}" else "DEF CALL"

    val fourth = state.fourthDownRec
    val fourthAccent = when (fourth?.recommendedCall) {
        FourthDownCall.GO_FOR_IT -> CfbEmerald
        FourthDownCall.FIELD_GOAL -> TacticalAmber
        else -> MaterialTheme.colorScheme.primary
    }

    val st = state.specialTeamsAdvisor
    val dm = state.driveMomentum
    val localAiTacticalWhy = st?.hailMaryPreventAlert
        ?: st?.puntReturnSafeManAlert
        ?: st?.wideHashCenteringRunCue
        ?: dm.firstDownRunPredictabilityAlert
        ?: OnDeviceCoachingBrain.synthesizeTacticalExplanation(
            gameTitle = state.activeGame,
            down = session.currentDown,
            yardsToGain = session.yardsToGain,
            yardLineFromOwnGoal = session.yardLineFromOwnGoal,
            hashMark = session.currentHash,
            windMph = state.stadiumWindMph,
            rec = fourth
        )

    // [W011.2] Surface Explosive Play Rate & Stuff Rate + PPD directly inside the Top 40% HUD!
    DynastyDashboardMatchupBanner(
        weekAndClockTag = "${state.activeGame.shortLabel} ($modeRuleBadge) • WK ${program?.weekNumber ?: 1} • $qLabel $clockFormatted • TO ${session.myTimeouts}-${session.oppTimeouts} • $possBadge",
        myTeamLabel = program?.teamName ?: "My Team",
        myScore = session.myScore,
        oppTeamLabel = session.opponentName,
        oppScore = session.oppScore,
        callBadge = if (!state.weHavePossession) {
            state.defensiveCallSheet.dominantPersonnelLabel
        } else {
            fourth?.let { "${it.recommendedCall.label} (+${it.winProbDeltaPct}%)" } ?: "LIVE"
        },
        tacticalSubtitle = localAiTacticalWhy,
        accentColor = if (!state.weHavePossession) TacticalAmber else fourthAccent
    )

    // [W006.4] & [W011.1] Live 100-Yard OLED Turf Visualizer with Drive-Chart Progress Trail + Explosive/Stuff Badge!
    SidelineFieldCanvas(
        gameTitle = state.activeGame,
        yardLineFromOwnGoal = session.yardLineFromOwnGoal,
        yardsToGain = session.yardsToGain,
        hashMark = session.currentHash,
        maxFgRangeYards = fourth?.maxEffectiveFgRangeYards ?: 55,
        windMph = state.stadiumWindMph,
        windAxis = state.windAxis,
        driveStartYardLine = if (state.weHavePossession) dm.activeDriveStartYardLine else null,
        driveBadgeText = "DRV#${session.activeDriveNumber} (${dm.pointsPerDrive}PPD • ${dm.explosivePlayRatePct}%EXPL • ${dm.stuffRatePct}%STF)"
    )

    val tendency = state.tendencySnapshot
    val clock = state.clockBurnPlan
    val victoryGuaranteed = clock?.canKneelOutImmediately == true
    val noteLine = if (session.wearAndTearSubAlert.isNotBlank()) {
        " • ${session.wearAndTearSubAlert}"
    } else ""

    HudReadoutCard(
        title = "${session.currentDown}TH & ${session.yardsToGain} @ $spotText (${session.currentHash.label}) • SHELL ${state.selectedShell.shortLabel.uppercase(Locale.US)} (${tendency?.successRateWorkedPct ?: 0}%)",
        badgeText = when {
            victoryGuaranteed -> "VICTORY KNEEL"
            !state.weHavePossession -> state.defensiveCallSheet.bestPressurePackageLabel
            fourth != null -> "Need >= ${fourth.breakEvenConversionPct}%"
            else -> null
        },
        primaryValue = when {
            victoryGuaranteed -> "KNEEL OUT NOW"
            !state.weHavePossession -> "DEF ADJUST"
            clock?.intentionalSafetyDirective != null -> "SAFETY DRAIN"
            else -> "${clock?.firstDownsNeededToIce ?: 1} 1ST DN TO ICE"
        },
        secondaryLine = when {
            victoryGuaranteed || clock?.intentionalSafetyDirective != null -> clock?.directive ?: ""
            !state.weHavePossession -> "${state.defensiveCallSheet.recommendedShellAndContain} • ${clock?.defensiveTimeoutDirective.orEmpty()}"
            else -> buildString {
                append(tendency?.topCounterConcept ?: "")
                state.twoPointRec?.let { append(" | 2-Pt: ${it.headline}") }
                append(noteLine)
            }
        },
        accentColor = if (victoryGuaranteed) AlertCrimson else MaterialTheme.colorScheme.primary,
        flashingRedBorder = victoryGuaranteed
    )
}

@Composable
fun ColumnScope.GameDayBottomThumbDeck(
    state: GameDayUiState,
    onSelectTab: (GameDayThumbDeckTab) -> Unit,
    onSaveProgramAndMatchup: (String, Int, Int, String, String, String, String, Int, Int, Int, Int, Int, Int, Int, String, Boolean, String?) -> Unit,
    onAddPlaybookCounter: (CoverageShell, FieldZone, String, String, String, Int, AudibleSlot, String, Boolean) -> Unit,
    onToggleStarPlaybookCounter: (PlaybookCounterNoteEntity) -> Unit = {},
    onBuildExportedPlaybookJson: () -> String = { "" },
    onImportPlaybookPackJson: (String) -> Unit = {},
    onDeletePlaybookCounter: (PlaybookCounterNoteEntity) -> Unit,
    onDeletePlayLog: (PlayCallLogEntity) -> Unit,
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
    onToggleWindAxis: () -> Unit,
    onCycleOtPeriod: () -> Unit,
    onTogglePostseason: () -> Unit,
    onTogglePossession: () -> Unit,
    onSelectAccelRunoff: (AcceleratedClockRunoff) -> Unit,
    onToggleSituationalFilter: () -> Unit,
    onUndoLastStep: () -> Unit,
    onSelectShell: (CoverageShell) -> Unit,
    onSelectPlayCategory: (PlayCategory) -> Unit = {},
    onSelectOppPersonnel: (OpponentPersonnelGroup) -> Unit = {},
    onSelectDefPressure: (DefensivePressurePackage) -> Unit = {},
    onSelectOppThreat: (OpponentThreatTell) -> Unit = {},
    onToggleAutoAdvanceSpot: () -> Unit = {},
    onToggleOnlyStarredPlays: () -> Unit = {},
    onStartNextDrive: (Int) -> Unit = {},
    onStepOppAvgStartYardLine: (Int) -> Unit = {},
    onSaveOpponentDefensivePreset: () -> Unit = {},
    onArchiveCompletedGameAndSyncVault: (String) -> Unit = {},
    onQuickLogPlay: (PlayOutcomeTag, String, Int?) -> Unit,
    onToggleChecklist: (Int) -> Unit
) {
    val context = LocalContext.current
    var showSetupSheet by rememberSaveable { mutableStateOf(false) }
    var startFreshGameMode by rememberSaveable { mutableStateOf(false) }
    var showAddCounterSheet by rememberSaveable { mutableStateOf(false) }
    var showArchiveGameSheet by rememberSaveable { mutableStateOf(false) }
    var showPlaybookPackJsonSheet by rememberSaveable { mutableStateOf(false) }
    var customPlayInput by rememberSaveable { mutableStateOf("") }
    var customYardsInput by rememberSaveable { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .systemGestureExclusion(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GameDayThumbDeckTab.entries.forEach { tab ->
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

    // [W002.7] 4-second non-blocking 1-tap Undo snackbar banner
    state.undoBannerLabel?.let { undoLabel ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = TacticalAmber.copy(alpha = 0.18f),
            border = BorderStroke(1.5.dp, TacticalAmber),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Updated: $undoLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = TacticalAmber,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedButton(
                    onClick = onUndoLastStep,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = TacticalAmber,
                        contentColor = Color.Black
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("UNDO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }

    state.loadedOpponentPresetBanner?.let { banner ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CfbEmerald.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, CfbEmerald),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = banner,
                style = MaterialTheme.typography.labelSmall,
                color = CfbEmerald,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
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
        if (state.session == null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SidelineCard,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter Your ${state.activeGame.shortLabel} Team & Matchup",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Sideline IQ starts 100% clean with zero premade teams or scores. Tap below to set up your program and opponent.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HudMutedText
                    )
                    BigThumbButton(
                        text = "+ Set Up My Team & Start Game",
                        onClick = {
                            startFreshGameMode = true
                            showSetupSheet = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.Black,
                        hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BigThumbButton(
                            text = "+ Counter Play",
                            onClick = { showAddCounterSheet = true },
                            modifier = Modifier.weight(1f),
                            containerColor = SidelineSurfaceColor(),
                            contentColor = Color.White
                        )
                        BigThumbButton(
                            text = "Playbook JSON",
                            onClick = { showPlaybookPackJsonSheet = true },
                            modifier = Modifier.weight(1f),
                            containerColor = SidelineSurfaceColor(),
                            contentColor = TacticalAmber
                        )
                    }
                }
            }

            // Show Dynasty Dashboard Schedule & Weekly Recaps even between games!
            if (state.archivedScheduleGames.isNotEmpty()) {
                DynastyDashboardScheduleRecapCard(
                    games = state.archivedScheduleGames.map { g ->
                        DdScheduleRecapItem(
                            idKey = "arch_${g.id}",
                            weekNumber = g.sessionWeekNumber,
                            opponentName = g.opponentName,
                            myScore = g.myScore,
                            oppScore = g.oppScore,
                            recapBullets = g.completedRecapHeadline.split(" | ").filter { it.isNotBlank() }
                        )
                    },
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            when (state.selectedTab) {
                GameDayThumbDeckTab.SITUATIONAL_4TH -> {
                    val s = state.session
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BigThumbButton(
                            text = "Down: ${s.currentDown}",
                            subLabel = "Tap 1–4",
                            onClick = onCycleDown,
                            modifier = Modifier.weight(1f),
                            containerColor = SidelineCard,
                            contentColor = Color.White
                        )
                        BigThumbButton(
                            text = if (s.quarter == 5) "${state.overtimePeriod}OT" else "Qtr ${s.quarter}",
                            subLabel = "Tap Q1–OT",
                            onClick = onCycleQuarter,
                            modifier = Modifier.weight(1f),
                            containerColor = SidelineCard,
                            contentColor = Color.White
                        )
                        BigThumbButton(
                            text = s.currentHash.label,
                            subLabel = "Shift Hash",
                            onClick = onCycleHash,
                            modifier = Modifier.weight(1f),
                            containerColor = SidelineCard,
                            contentColor = TacticalAmber
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BigThumbButton(
                            text = if (state.isPostseasonRules) "Rules: Postseason" else "Rules: Reg Season",
                            subLabel = if (state.activeGame == GameTitle.MADDEN_27) "Both-Team Playoff OT" else "CFP / Bowl Rules",
                            onClick = onTogglePostseason,
                            modifier = Modifier.weight(1f),
                            containerColor = if (state.isPostseasonRules) MaterialTheme.colorScheme.primaryContainer else SidelineCard,
                            contentColor = Color.White
                        )
                        if (s.quarter == 5) {
                            BigThumbButton(
                                text = "OT Period: ${state.overtimePeriod}OT",
                                subLabel = if (state.activeGame == GameTitle.CFB_27 && state.overtimePeriod >= 3) "2-Pt Shootout!" else "Tap 1OT–5OT",
                                onClick = onCycleOtPeriod,
                                modifier = Modifier.weight(1f),
                                containerColor = TacticalAmber,
                                contentColor = Color.Black
                            )
                        }
                    }

                    // [W013.1]–[W013.7] Wave 013 Special Teams, Field Position & Hidden-Yards Advisor Card
                    state.specialTeamsAdvisor?.let { st ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SidelineCard,
                            border = BorderStroke(
                                1.2.dp,
                                if (st.hailMaryPreventAlert != null || st.puntReturnSafeManAlert != null) AlertCrimson else TacticalAmber
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "SPECIAL TEAMS & FIELD-POSITION ADVISOR [W013]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                                st.hailMaryPreventAlert?.let {
                                    Text(text = it, style = MaterialTheme.typography.labelLarge, color = AlertCrimson)
                                }
                                st.puntReturnSafeManAlert?.let {
                                    Text(text = it, style = MaterialTheme.typography.labelLarge, color = AlertCrimson)
                                }
                                st.wideHashCenteringRunCue?.let {
                                    Text(text = it, style = MaterialTheme.typography.labelLarge, color = CfbEmerald)
                                }
                                Text(
                                    text = "Kickoff: ${st.kickoffDirective}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "<2:30 Q4: ${st.onsideVsDeep3ToComparison}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudMutedText
                                )
                                Text(
                                    text = "Opp FG TO Guide: ${st.iceKickerDecisionPrompt}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaddenElectricBlue
                                )
                            }
                        }
                    }

                    ThumbStepperRow(
                        label = "Yards To Go (${s.yardsToGain} yds) • Break-Even Need >= ${state.fourthDownRec?.breakEvenConversionPct ?: 47}%",
                        minusText = "−1 Yd",
                        plusText = "+1 Yd",
                        onMinus = { onStepDistance(-1) },
                        onPlus = { onStepDistance(1) }
                    )

                    val spot = s.yardLineFromOwnGoal
                    val spotPretty = if (spot > 50) "OPP ${100 - spot}" else "OWN $spot"
                    val coffinNote = state.fourthDownRec?.let {
                        "Coffin Punt: ~${it.expectedNetPuntYards}y net -> Opp OWN ${it.projectedOppStartYardLine}"
                    } ?: ""
                    ThumbStepperRow(
                        label = "Ball Spot ($spotPretty) • $coffinNote",
                        minusText = "−5 Yds",
                        plusText = "+5 Yds",
                        onMinus = { onStepYardLine(-5) },
                        onPlus = { onStepYardLine(5) }
                    )

                    ThumbStepperRow(
                        label = "Kicker Power KPW ${state.kickerKpw} (Max FG ~${state.fourthDownRec?.maxEffectiveFgRangeYards ?: 55} yds)",
                        minusText = "−2 KPW",
                        plusText = "+2 KPW",
                        onMinus = { onStepKickerKpw(-2) },
                        onPlus = { onStepKickerKpw(2) }
                    )

                    val windDesc = when {
                        state.stadiumWindMph == 0 -> "Calm / Dome (0 mph)"
                        state.windAxis == WindVectorAxis.CROSSWIND -> "${abs(state.stadiumWindMph)} mph Crosswind"
                        state.stadiumWindMph > 0 -> "+${state.stadiumWindMph} mph Tailwind"
                        else -> "${state.stadiumWindMph} mph Headwind"
                    }
                    ThumbStepperRow(
                        label = "Stadium Wind: $windDesc",
                        minusText = "−3 mph (Head)",
                        plusText = "+3 mph (Tail)",
                        onMinus = { onStepWindMph(-3) },
                        onPlus = { onStepWindMph(3) },
                        extraButtonText = state.windAxis.label,
                        onExtra = onToggleWindAxis
                    )

                    ThumbStepperRow(
                        label = "My Score (${s.myScore})",
                        minusText = "My −1",
                        plusText = "My +3 FG",
                        onMinus = { onStepScore(true, -1) },
                        onPlus = { onStepScore(true, 3) },
                        extraButtonText = "+7 TD",
                        onExtra = { onStepScore(true, 7) }
                    )

                    ThumbStepperRow(
                        label = "${s.opponentName} Score (${s.oppScore})",
                        minusText = "Opp −1",
                        plusText = "Opp +3 FG",
                        onMinus = { onStepScore(false, -1) },
                        onPlus = { onStepScore(false, 3) },
                        extraButtonText = "+7 TD",
                        onExtra = { onStepScore(false, 7) }
                    )
                }

                GameDayThumbDeckTab.CLOCK_MATH -> {
                    val s = state.session
                    val plan = state.clockBurnPlan

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BigThumbButton(
                            text = if (state.weHavePossession) "POSSESSION: MY OFFENSE" else "POSSESSION: OPP BALL (DEF TO)",
                            subLabel = "Tap to toggle Offense Burn vs Defensive TO Timing [W003.3]",
                            onClick = onTogglePossession,
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = if (state.weHavePossession) MaterialTheme.colorScheme.primary else TacticalAmber,
                            contentColor = Color.Black
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .systemGestureExclusion(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AcceleratedClockRunoff.entries.forEach { runoff ->
                            val selected = state.accelClockRunoff == runoff
                            OutlinedButton(
                                onClick = { onSelectAccelRunoff(runoff) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selected) TacticalAmber else SidelineCard,
                                    contentColor = if (selected) Color.Black else HudMutedText
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(runoff.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(
                            width = if (plan?.canKneelOutImmediately == true || plan?.intentionalSafetyDirective != null) 2.dp else 1.dp,
                            color = when {
                                plan?.canKneelOutImmediately == true -> AlertCrimson
                                plan?.intentionalSafetyDirective != null -> TacticalAmber
                                else -> SidelineCardBorder
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = plan?.directive ?: "Adjust clock and timeouts below.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            plan?.clockRuleSummary?.let { rule ->
                                Text(text = rule, style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                            }
                            plan?.twoMinuteTempo?.let { tempo ->
                                Text(
                                    text = "2-Min Tempo [W003.5]: Spike = −${tempo.spikeClockCostSeconds}s • Hurry-Up Warp = −${tempo.hurryUpWarpCostSeconds}s • ${tempo.tempoDirective}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudMutedText
                                )
                            }
                            Text(
                                text = "Series Runoff Cap: ${plan?.maxClockBurnSecondsCurrentSeries ?: 0}s • Post-Series Clock: ${plan?.projectedClockRemainingAfterSeries ?: 0}s • Def TO Guide: ${plan?.defensiveTimeoutDirective.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = HudMutedText
                            )
                        }
                    }

                    ThumbStepperRow(
                        label = "Game Clock (±5s / ±15s / +1:00)",
                        minusText = "−5s",
                        plusText = "+5s",
                        onMinus = { onStepClock(-5) },
                        onPlus = { onStepClock(5) },
                        extraButtonText = "−15s",
                        onExtra = { onStepClock(-15) }
                    )

                    ThumbStepperRow(
                        label = "Coarse Clock Jump",
                        minusText = "−1:00",
                        plusText = "+1:00",
                        onMinus = { onStepClock(-60) },
                        onPlus = { onStepClock(60) },
                        extraButtonText = "+15s",
                        onExtra = { onStepClock(15) }
                    )

                    ThumbStepperRow(
                        label = "My Timeouts (${s.myTimeouts} Left)",
                        minusText = "Use My TO",
                        plusText = "+1 My TO",
                        onMinus = { onStepMyTimeouts(-1) },
                        onPlus = { onStepMyTimeouts(1) }
                    )

                    ThumbStepperRow(
                        label = "Opponent Timeouts (${s.oppTimeouts} Left)",
                        minusText = "Use Opp TO",
                        plusText = "+1 Opp TO",
                        onMinus = { onStepOppTimeouts(-1) },
                        onPlus = { onStepOppTimeouts(1) }
                    )
                }

                GameDayThumbDeckTab.SHELL_TRACKER -> {
                    val s = state.session

                    // [W012.1] 1-Thumb OFFENSE / DEFENSE Call-Sheet Flip Button
                    BigThumbButton(
                        text = if (state.weHavePossession) "CALL-SHEET: OFFENSE (DRIVE #${s.activeDriveNumber})" else "CALL-SHEET: DEFENSE VS ${s.opponentName.uppercase(Locale.US)}",
                        subLabel = "Tap to flip Offense Play-Caller <-> Defensive Coordinator Call-Sheet [W012.1]",
                        onClick = onTogglePossession,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = if (state.weHavePossession) CfbEmerald else TacticalAmber,
                        contentColor = Color.Black
                    )

                    // Coverage Shell Tiles (Shared across Offense Opponent Shell Scouting & Defense My Shell Call!)
                    CoverageShell.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { shell ->
                                val isSelected = state.selectedShell == shell
                                OutlinedButton(
                                    onClick = { onSelectShell(shell) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 54.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else SidelineCard,
                                        contentColor = if (isSelected) Color.White else HudMutedText
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else SidelineCardBorder
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CoverageShellDiagramCanvas(
                                            shell = shell,
                                            isSelected = isSelected
                                        )
                                        Text(
                                            text = shell.shortLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!state.weHavePossession) {
                        // ==================== WAVE 012: DEFENSIVE CALL-SHEET ====================
                        val def = state.defensiveCallSheet
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.2.dp, TacticalAmber),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "DEFENSIVE COORDINATOR CALL-SHEET [W012]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                                Text(
                                    text = "Counter: ${def.recommendedShellAndContain}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CfbEmerald
                                )
                                Text(
                                    text = def.cfbShellDisguiseCue,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = def.maddenCoachingAdjustments,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaddenElectricBlue
                                )
                                Text(
                                    text = def.personnelByDownNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudMutedText
                                )
                            }
                        }

                        // [W012.2] Opponent Offensive Personnel Chips (11 / 12 / 21 / Empty / 5-Wide)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .systemGestureExclusion()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OpponentPersonnelGroup.entries.forEach { pers ->
                                val chosen = state.selectedOppPersonnel == pers
                                OutlinedButton(
                                    onClick = { onSelectOppPersonnel(pers) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (chosen) TacticalAmber else SidelineCard,
                                        contentColor = if (chosen) Color.Black else Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(pers.label.substringBefore(" ("), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // [W012.4] Defensive Pressure Package Selector + Win Rate %
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .systemGestureExclusion()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DefensivePressurePackage.entries.forEach { pkg ->
                                val chosen = state.selectedDefPressure == pkg
                                val winPct = def.pressureWinRatesByPackage[pkg] ?: 0
                                OutlinedButton(
                                    onClick = { onSelectDefPressure(pkg) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (chosen) MaddenElectricBlue else SidelineCard,
                                        contentColor = if (chosen) Color.Black else Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("${pkg.label} ($winPct%)", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // [W012.3] Opponent Threat Tag (RPO / QB Scramble / Corner-Flood)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .systemGestureExclusion()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OpponentThreatTell.entries.forEach { threat ->
                                val chosen = state.selectedOppThreat == threat
                                OutlinedButton(
                                    onClick = { onSelectOppThreat(threat) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (chosen) AlertCrimson else SidelineCard,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(threat.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BigThumbButton(
                                text = "DEF STOP ✓",
                                subLabel = "${state.selectedDefPressure.label} Won",
                                onClick = { onQuickLogPlay(PlayOutcomeTag.WORKED, customPlayInput, customYardsInput.toIntOrNull()) },
                                modifier = Modifier.weight(1f),
                                containerColor = CfbEmerald,
                                contentColor = Color.Black,
                                hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                            )
                            BigThumbButton(
                                text = "DEF GASHED ✕",
                                subLabel = state.selectedOppThreat.label,
                                onClick = { onQuickLogPlay(PlayOutcomeTag.BURNED_COVERAGE, customPlayInput, customYardsInput.toIntOrNull()) },
                                modifier = Modifier.weight(1f),
                                containerColor = AlertCrimson,
                                contentColor = Color.White,
                                hapticCue = SidelineHapticCue.PLAY_BURNED_THUD
                            )
                        }

                        // [W012.7] Persist Rival Defensive Gameplan Preset in Room
                        BigThumbButton(
                            text = "Save Rival Defensive Preset (${s.opponentName})",
                            subLabel = "Auto-loads historical shell & adjustments next meeting [W012.7]",
                            onClick = onSaveOpponentDefensivePreset,
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = SidelineCard,
                            contentColor = TacticalAmber
                        )
                    } else {
                        // ==================== WAVES 011 & 014: OFFENSIVE PLAY LOGGING & AUDIBLE BAG ====================

                        // Play Category Pills (Run / RPO / Quick / Dropback / PA / Screen) so Explosive Play Rate [W011.2] & 1st-Dn Run Tell [W011.3] classify accurately!
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .systemGestureExclusion()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PlayCategory.entries.forEach { cat ->
                                val chosen = state.selectedCategory == cat
                                OutlinedButton(
                                    onClick = { onSelectPlayCategory(cat) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (chosen) CfbEmerald else SidelineCard,
                                        contentColor = if (chosen) Color.Black else HudMutedText
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(cat.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // [W011.5] Quick-Yardage Wheel (-5 .. +25) + Auto-Advance Ball Spot & Down/Distance toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .systemGestureExclusion()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = onToggleAutoAdvanceSpot,
                                shape = RoundedCornerShape(9.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (state.autoAdvanceSpotOnPlayLog) CfbEmerald.copy(alpha = 0.22f) else SidelineCard,
                                    contentColor = if (state.autoAdvanceSpotOnPlayLog) CfbEmerald else HudMutedText
                                ),
                                contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (state.autoAdvanceSpotOnPlayLog) "Auto-Spot ON" else "Auto-Spot OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            QUICK_YARDAGE_WHEEL.forEach { yds ->
                                val label = if (yds > 0) "+$yds" else "$yds"
                                val active = customYardsInput == yds.toString()
                                OutlinedButton(
                                    onClick = { customYardsInput = yds.toString() },
                                    shape = RoundedCornerShape(9.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (active) TacticalAmber else SidelineCard,
                                        contentColor = if (active) Color.Black else Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text("${label}y", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SidelineTextField(
                                value = customPlayInput,
                                onValueChange = { customPlayInput = it },
                                label = "Your Play Name (optional)",
                                modifier = Modifier.weight(1.7f)
                            )
                            SidelineTextField(
                                value = customYardsInput,
                                onValueChange = { customYardsInput = it },
                                label = "Yds",
                                isNumeric = true,
                                modifier = Modifier.weight(0.8f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BigThumbButton(
                                text = "LOG: WORKED",
                                subLabel = "vs ${state.selectedShell.shortLabel}",
                                onClick = {
                                    onQuickLogPlay(PlayOutcomeTag.WORKED, customPlayInput, customYardsInput.toIntOrNull())
                                    customYardsInput = ""
                                },
                                modifier = Modifier.weight(1f),
                                containerColor = CfbEmerald,
                                contentColor = Color.Black,
                                hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                            )
                            BigThumbButton(
                                text = "LOG: BURNED",
                                subLabel = "Blitz / Clamp",
                                onClick = {
                                    onQuickLogPlay(PlayOutcomeTag.BURNED_PRESSURE, customPlayInput, customYardsInput.toIntOrNull())
                                    customYardsInput = ""
                                },
                                modifier = Modifier.weight(1f),
                                containerColor = AlertCrimson,
                                contentColor = Color.White,
                                hapticCue = SidelineHapticCue.PLAY_BURNED_THUD
                            )
                        }

                        val zoneName = FieldZone.fromYardLine(s.yardLineFromOwnGoal).label
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BigThumbButton(
                                text = if (state.onlyStarredMoneyPlays) "★ Top-6 Money [ON]" else "★ Money Plays",
                                subLabel = "4th Dn / 2-Pt [W014.7]",
                                onClick = onToggleOnlyStarredPlays,
                                modifier = Modifier.weight(1f),
                                containerColor = if (state.onlyStarredMoneyPlays) TacticalAmber else SidelineCard,
                                contentColor = if (state.onlyStarredMoneyPlays) Color.Black else TacticalAmber
                            )
                            BigThumbButton(
                                text = "+ Counter",
                                subLabel = "${state.customCounters.size} saved",
                                onClick = { showAddCounterSheet = true },
                                modifier = Modifier.weight(0.85f),
                                containerColor = SidelineCard,
                                contentColor = CfbEmerald
                            )
                            BigThumbButton(
                                text = "JSON Pack",
                                subLabel = "Share [W014.5]",
                                onClick = { showPlaybookPackJsonSheet = true },
                                modifier = Modifier.weight(0.85f),
                                containerColor = SidelineCard,
                                contentColor = MaddenElectricBlue
                            )
                        }

                        BigThumbButton(
                            text = if (state.filterLogsByCurrentSituation) "Log Filter: ${s.currentDown}th Dn + $zoneName [ON]" else "Log Filter: Showing All Snaps",
                            onClick = onToggleSituationalFilter,
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = if (state.filterLogsByCurrentSituation) MaterialTheme.colorScheme.primaryContainer else SidelineCard,
                            contentColor = Color.White
                        )

                        // [W014.1]–[W014.3] Formation 4-Play Audible Bag & Blindspot Matrix
                        state.formationAudibleBags.forEach { bag ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SidelineCard,
                                border = BorderStroke(1.dp, if (bag.allFourFamiliesGreen) CfbEmerald else TacticalAmber),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "AUDIBLE BAG: ${bag.formationName.uppercase(Locale.US)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (bag.allFourFamiliesGreen) "4/4 SHELLS ✓" else "BLINDSPOT!",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (bag.allFourFamiliesGreen) CfbEmerald else TacticalAmber
                                        )
                                    }
                                    Text(
                                        text = "${if (bag.coversManBlitz) "✓" else "✕"} Man Blitz • ${if (bag.coversOneHighZone) "✓" else "✕"} 1-High • ${if (bag.coversTwoHighZone) "✓" else "✕"} 2-High • ${if (bag.coversMatch) "✓" else "✕"} Match",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (bag.allFourFamiliesGreen) CfbEmerald else HudMutedText
                                    )
                                    bag.slotAssignments.forEach { (slot, ranked) ->
                                        Text(
                                            text = "[${slot.shortPill}] ${ranked.note.playName} (${ranked.posteriorWinRatePct}% Bayes)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                    bag.blindspotWarnings.take(2).forEach { warn ->
                                        Text(
                                            text = "⚠ $warn",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TacticalAmber
                                        )
                                    }
                                }
                            }
                        }

                        // [W010.3] + [W014.4] + [W014.6] + [W014.7] Semantic Search + Bayesian Ranked Playbook Counter Cards
                        var semanticCounterQuery by rememberSaveable { mutableStateOf("") }
                        if (state.bayesianRankedCounters.isNotEmpty()) {
                            SidelineTextField(
                                value = semanticCounterQuery,
                                onValueChange = { semanticCounterQuery = it },
                                label = "Tensor G5 AI Counter Search (e.g. 'beater for cover 3 mable')"
                            )
                        }
                        val bayesMap = remember(state.bayesianRankedCounters) {
                            state.bayesianRankedCounters.associateBy { it.note.id }
                        }
                        val visibleNotes = remember(state.bayesianRankedCounters) {
                            state.bayesianRankedCounters.map { it.note }
                        }
                        val rankedCounters = remember(semanticCounterQuery, visibleNotes) {
                            OnDeviceCoachingBrain.rankPlaybookCounters(semanticCounterQuery, visibleNotes)
                        }

                        rankedCounters.forEach { scored ->
                            val note = scored.note
                            val bayes = bayesMap[note.id]
                            val slotPill = AudibleSlot.entries.firstOrNull { it.name == note.audibleSlotTag }?.shortPill ?: "□/X"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SidelineCard,
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        note.isStarredBreadAndButter -> TacticalAmber
                                        semanticCounterQuery.isNotBlank() && scored.similarityScore >= 0.35f -> CfbEmerald
                                        else -> SidelineCardBorder
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CoverageShellDiagramCanvas(shell = note.targetShell, isSelected = true)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "[$slotPill • ${note.targetShell.shortLabel}] ${note.formationName} — ${note.playName}",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                text = "Bayes Live: ${bayes?.posteriorWinRatePct ?: note.historicalWinRatePct}% (${bayes?.inGameSampleCount ?: 0} snaps) • ${scored.matchBadge}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CfbEmerald
                                            )
                                            if (note.primaryReadAndHotRoute.isNotBlank()) {
                                                Text(
                                                    text = note.primaryReadAndHotRoute,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = HudMutedText
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleStarPlaybookCounter(note) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = if (note.isStarredBreadAndButter) "★" else "☆",
                                                color = TacticalAmber,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        OutlinedButton(
                                            onClick = { onDeletePlaybookCounter(note) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("Del", color = AlertCrimson, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    // [W014.4] Bold Monospace Hot-Route Shorthand Tags (X->Drag, Y->Seam, RB->Texas)
                                    val hotRoutes = bayes?.parsedHotRoutes.orEmpty()
                                    if (hotRoutes.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            hotRoutes.forEach { tag ->
                                                Box(
                                                    modifier = Modifier
                                                        .background(OledTrueBlack, RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                                ) {
                                                    Text(
                                                        text = tag,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.ExtraBold,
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

                    state.recentLogs.forEach { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.dp, SidelineCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val sideBadge = if (log.isDefensiveCallLog) "[DEF]" else "[DRV#${log.driveNumber}]"
                                Text(
                                    text = "$sideBadge ${log.down}&${log.distance} • ${log.playConcept} vs ${log.opponentShell.shortLabel} (${if (log.yardsGained >= 0) "+${log.yardsGained}" else "${log.yardsGained}"} yds)",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = { onDeletePlayLog(log) }) {
                                    Text("×", color = AlertCrimson)
                                }
                            }
                        }
                    }
                }

                GameDayThumbDeckTab.BREAK_CHECKLIST -> {
                    val s = state.session
                    val dm = state.driveMomentum
                    val st = state.specialTeamsAdvisor

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BigThumbButton(
                            text = "+ Next Drive (#${s.activeDriveNumber + 1})",
                            subLabel = "Spot @ Own 25",
                            onClick = { onStartNextDrive(25) },
                            modifier = Modifier.weight(1f),
                            containerColor = CfbEmerald,
                            contentColor = Color.Black
                        )
                        BigThumbButton(
                            text = "Archive / Finish",
                            subLabel = "Schedule + Sheets",
                            onClick = { showArchiveGameSheet = true },
                            modifier = Modifier.weight(1f),
                            containerColor = TacticalAmber,
                            contentColor = Color.Black
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BigThumbButton(
                            text = "Edit Team / Crest",
                            onClick = {
                                startFreshGameMode = false
                                showSetupSheet = true
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = SidelineCard,
                            contentColor = Color.White
                        )
                        BigThumbButton(
                            text = "+ New Opponent",
                            onClick = {
                                startFreshGameMode = true
                                showSetupSheet = true
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = SidelineCard,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    }

                    // [W011.7] Post-Game 3-Bullet "Keys to Victory / What Burned Us" Recap Card upon Q4 0:00
                    if (dm.postGameThreeBullets.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.5.dp, CfbEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Q4 0:00 POST-GAME RECAP • KEYS TO VICTORY / WHAT BURNED US [W011.7]",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CfbEmerald
                                )
                                dm.postGameThreeBullets.forEach { b ->
                                    Text(text = "• $b", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                        }
                    }

                    // [W011.1]–[W011.4] & [W013.6] Drive Momentum, Red-Zone Splits & Hidden-Yardage Net Field Position Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, SidelineCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "DRIVE TRACKER (${dm.drives.size} DRIVES • ${dm.pointsPerDrive} PPD) & HIDDEN YARDS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaddenElectricBlue
                            )
                            VisualStatBar(
                                label = "1st-Dn On-Schedule (>=4y): ${dm.firstDownOnScheduleRatePct}% • Explosive: ${dm.explosivePlayRatePct}%",
                                valueLabel = "Stuff ${dm.stuffRatePct}%",
                                fraction = (dm.firstDownOnScheduleRatePct / 100f).coerceIn(0.05f, 1f),
                                barColor = CfbEmerald
                            )
                            Text(
                                text = "Red-Zone Splits [W011.4]: High RZ (20–11) ${dm.highRedZoneTdPct}% TD • Low RZ (10–1) ${dm.lowRedZoneTdPct}% TD • FG Settle ${dm.redZoneFgSettlePct}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                            st?.let {
                                Text(
                                    text = "Hidden Field Position [W013.6]: ${it.hiddenYardageHeadline}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                            }
                            dm.drives.takeLast(6).forEach { drv ->
                                Text(
                                    text = "Drive #${drv.driveNumber}: Start OWN ${drv.startYardLine} -> ${if (drv.endYardLine >= 100) "TD!" else "Spot ${drv.endYardLine}"} (${drv.playCount} plays, ${if (drv.totalYards >= 0) "+${drv.totalYards}" else "${drv.totalYards}"}y)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HudMutedText
                                )
                            }
                        }
                    }

                    ThumbStepperRow(
                        label = "Opponent Avg Drive Start (OWN ${s.oppAvgStartYardLine}) [W013.6 Hidden Yds]",
                        minusText = "Opp −5y",
                        plusText = "Opp +5y",
                        onMinus = { onStepOppAvgStartYardLine(-5) },
                        onPlus = { onStepOppAvgStartYardLine(5) }
                    )

                    // Dynasty Dashboard Week-by-Week Schedule Scoreboard Strip & Weekly Game Recaps
                    DynastyDashboardScheduleRecapCard(
                        games = state.archivedScheduleGames.map { g ->
                            DdScheduleRecapItem(
                                idKey = "arch_${g.id}",
                                weekNumber = g.sessionWeekNumber,
                                opponentName = g.opponentName,
                                myScore = g.myScore,
                                oppScore = g.oppScore,
                                recapBullets = g.completedRecapHeadline.split(" | ").filter { it.isNotBlank() }
                            )
                        },
                        accentColor = MaterialTheme.colorScheme.primary
                    )

                    val items = listOf(
                        Triple(0, "Turnover & Ball Security Audit (RB High-and-Tight)", s.halftimeTurnoversChecked),
                        Triple(1, "Pass Rush & Blitz Pickup Slide Check (${state.tendencySnapshot?.pressureBurnCount ?: 0} Pressure Burns)", s.halftimePressureChecked),
                        Triple(2, "Run / RPO / Play-Action Tendency Balance Check", s.halftimeRunPassChecked),
                        Triple(
                            3,
                            if (state.activeGame == GameTitle.CFB_27) {
                                "CFB 27 Wear & Tear Sub Check ${if (s.wearAndTearSubAlert.isNotBlank()) "• ${s.wearAndTearSubAlert}" else ""}"
                            } else {
                                "Madden 27 Fatigue & Pass-Rush Rotation ${if (s.wearAndTearSubAlert.isNotBlank()) "• ${s.wearAndTearSubAlert}" else ""}"
                            },
                            s.halftimeWearAndTearChecked
                        )
                    )
                    items.forEach { (idx, title, checked) ->
                        OutlinedButton(
                            onClick = { onToggleChecklist(idx) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (checked) MaterialTheme.colorScheme.primaryContainer else SidelineCard,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(1.dp, if (checked) CfbEmerald else SidelineCardBorder)
                        ) {
                            Text(
                                text = "${if (checked) "[✓] " else "[  ] "}$title",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSetupSheet) {
        ProgramAndMatchupEditorSheet(
            activeGame = state.activeGame,
            existingProgram = state.program,
            existingSession = if (startFreshGameMode) null else state.session,
            startFreshSession = startFreshGameMode,
            onDismiss = { showSetupSheet = false },
            onSave = { team, yr, wk, conf, offPb, defPb, opp, myPts, oppPts, qtr, min, sec, myTo, oppTo, note, logoPath ->
                onSaveProgramAndMatchup(
                    team, yr, wk, conf, offPb, defPb, opp, myPts, oppPts, qtr, min, sec, myTo, oppTo, note, startFreshGameMode, logoPath
                )
                showSetupSheet = false
            }
        )
    }

    if (showAddCounterSheet) {
        AddPlaybookCounterSheet(
            initialShell = state.selectedShell,
            onDismiss = { showAddCounterSheet = false },
            onSave = { shell, zone, form, play, read, rate, slot, hotRoutes, starred ->
                onAddPlaybookCounter(shell, zone, form, play, read, rate, slot, hotRoutes, starred)
                showAddCounterSheet = false
            }
        )
    }

    // [W011.6] "New Game / Archive Completed Game" Confirmation Bottom Sheet
    if (showArchiveGameSheet && state.session != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var nextOpp by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showArchiveGameSheet = false },
            sheetState = sheetState,
            containerColor = OledTrueBlack
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ARCHIVE COMPLETED GAME -> SCHEDULE & SHEETS [W011.6]",
                    style = MaterialTheme.typography.titleMedium,
                    color = CfbEmerald
                )
                Text(
                    text = "Final: ${state.program?.teamName ?: "My Team"} ${state.session.myScore} — ${state.session.oppScore} ${state.session.opponentName}. Saves 3-bullet recap to Dynasty Dashboard Schedule Strip & appends W-L + Drive stats to your Career Vault Spreadsheets!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HudMutedText
                )
                SidelineTextField(
                    value = nextOpp,
                    onValueChange = { nextOpp = it },
                    label = "Next Week's Opponent (optional — leave blank for clean slate)"
                )
                BigThumbButton(
                    text = "Confirm Archive & Sync Spreadsheets",
                    onClick = {
                        onArchiveCompletedGameAndSyncVault(nextOpp)
                        showArchiveGameSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black,
                    hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                )
            }
        }
    }

    // [W014.5] Custom Playbook Counter JSON Pack Import / Export Sheet (Share between Dynasty & Franchise)
    if (showPlaybookPackJsonSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val exportedJson = remember(state.customCounters) { onBuildExportedPlaybookJson() }
        var importJsonText by remember { mutableStateOf("") }
        var copyNotice by remember { mutableStateOf<String?>(null) }

        ModalBottomSheet(
            onDismissRequest = { showPlaybookPackJsonSheet = false },
            sheetState = sheetState,
            containerColor = OledTrueBlack
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "CUSTOM PLAYBOOK JSON PACK (DYNASTY ↔ FRANCHISE) [W014.5]",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaddenElectricBlue
                )
                copyNotice?.let {
                    Text(text = it, style = MaterialTheme.typography.labelSmall, color = CfbEmerald)
                }
                BigThumbButton(
                    text = "Copy My ${state.customCounters.size} Playbook Counter(s) as JSON",
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("SidelineIQ_PlaybookPack", exportedJson))
                        copyNotice = "Copied JSON pack to clipboard! Switch between CFB 27 & Madden 27 and paste below to import."
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = MaddenElectricBlue,
                    contentColor = Color.Black
                )
                SidelineTextField(
                    value = importJsonText,
                    onValueChange = { importJsonText = it },
                    label = "Paste Playbook Counter Pack JSON to Import"
                )
                BigThumbButton(
                    text = "Import JSON Pack Into ${state.activeGame.shortLabel}",
                    onClick = {
                        if (importJsonText.isNotBlank()) {
                            onImportPlaybookPackJson(importJsonText)
                            showPlaybookPackJsonSheet = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black
                )
            }
        }
    }
}

@Composable
private fun SidelineSurfaceColor(): Color = MaterialTheme.colorScheme.surface

@Composable
private fun ProgramAndMatchupEditorSheet(
    activeGame: GameTitle,
    existingProgram: com.sidelineiq.app.data.local.entity.CoachProgramEntity?,
    existingSession: com.sidelineiq.app.data.local.entity.GameSessionEntity?,
    startFreshSession: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, String, String, String, String, Int, Int, Int, Int, Int, Int, Int, String, String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var teamName by remember { mutableStateOf(existingProgram?.teamName.orEmpty()) }
    var teamLogoPath by remember { mutableStateOf(existingProgram?.teamLogoPath.orEmpty()) }
    var seasonYear by remember { mutableStateOf((existingProgram?.seasonYear ?: 2027).toString()) }
    var weekNum by remember { mutableStateOf((existingProgram?.weekNumber ?: 1).toString()) }
    var confOrDiv by remember { mutableStateOf(existingProgram?.conferenceOrDivision.orEmpty()) }
    var offPlaybook by remember { mutableStateOf(existingProgram?.offensivePlaybook.orEmpty()) }
    var defPlaybook by remember { mutableStateOf(existingProgram?.defensivePlaybook.orEmpty()) }

    var opponent by remember { mutableStateOf(existingSession?.opponentName.orEmpty()) }
    var myScore by remember { mutableStateOf((existingSession?.myScore ?: 0).toString()) }
    var oppScore by remember { mutableStateOf((existingSession?.oppScore ?: 0).toString()) }
    var quarter by remember { mutableStateOf((existingSession?.quarter ?: 1).toString()) }
    var clockMin by remember { mutableStateOf(((existingSession?.clockSecondsRemaining ?: 360) / 60).toString()) }
    var clockSec by remember { mutableStateOf(((existingSession?.clockSecondsRemaining ?: 360) % 60).toString()) }
    var myTimeouts by remember { mutableStateOf((existingSession?.myTimeouts ?: 3).toString()) }
    var oppTimeouts by remember { mutableStateOf((existingSession?.oppTimeouts ?: 3).toString()) }
    var wearNote by remember { mutableStateOf(existingSession?.wearAndTearSubAlert.orEmpty()) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                SidelineMediaStore.importPickerPhotoToInternalMedia(context, uri, "team_logo")?.let {
                    teamLogoPath = it
                }
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (startFreshSession) "SET UP ${activeGame.shortLabel} TEAM & NEW GAME" else "EDIT TEAM, CREST & ACTIVE GAME",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SidelineTradingCardAvatar(
                    imagePath = teamLogoPath,
                    monogramText = teamName.ifBlank { activeGame.shortLabel }.take(3),
                    accentColor = MaterialTheme.colorScheme.primary,
                    size = 56.dp
                )
                OutlinedButton(
                    onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (teamLogoPath.isBlank()) "📷 Pick Team Crest / Logo Photo" else "📷 Change Team Crest Photo",
                        style = MaterialTheme.typography.labelLarge,
                        color = TacticalAmber
                    )
                }
            }
            SidelineTextField(value = teamName, onValueChange = { teamName = it }, label = "Your Team Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = seasonYear, onValueChange = { seasonYear = it }, label = "Season Year", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = weekNum, onValueChange = { weekNum = it }, label = "Week #", isNumeric = true, modifier = Modifier.weight(1f))
            }
            SidelineTextField(
                value = confOrDiv,
                onValueChange = { confOrDiv = it },
                label = if (activeGame == GameTitle.CFB_27) "Conference (e.g. SEC / Big Ten)" else "Division (e.g. NFC East)"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = offPlaybook, onValueChange = { offPlaybook = it }, label = "Offensive Playbook", modifier = Modifier.weight(1f))
                SidelineTextField(value = defPlaybook, onValueChange = { defPlaybook = it }, label = "Defensive Playbook", modifier = Modifier.weight(1f))
            }
            SidelineTextField(value = opponent, onValueChange = { opponent = it }, label = "Opponent Team Name")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = myScore, onValueChange = { myScore = it }, label = "My Score", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = oppScore, onValueChange = { oppScore = it }, label = "Opp Score", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = quarter, onValueChange = { quarter = it }, label = "Qtr (1-5)", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = clockMin, onValueChange = { clockMin = it }, label = "Clock Min", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = clockSec, onValueChange = { clockSec = it }, label = "Clock Sec", isNumeric = true, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SidelineTextField(value = myTimeouts, onValueChange = { myTimeouts = it }, label = "My TOs (0-3)", isNumeric = true, modifier = Modifier.weight(1f))
                SidelineTextField(value = oppTimeouts, onValueChange = { oppTimeouts = it }, label = "Opp TOs (0-3)", isNumeric = true, modifier = Modifier.weight(1f))
            }
            SidelineTextField(
                value = wearNote,
                onValueChange = { wearNote = it },
                label = if (activeGame == GameTitle.CFB_27) "Wear & Tear / Sub Note (optional)" else "Matchup / Pass-Pro Note (optional)"
            )
            BigThumbButton(
                text = "Save My Program & Matchup",
                onClick = {
                    onSave(
                        teamName,
                        seasonYear.toIntOrNull() ?: 2027,
                        weekNum.toIntOrNull() ?: 1,
                        confOrDiv,
                        offPlaybook,
                        defPlaybook,
                        opponent,
                        myScore.toIntOrNull() ?: 0,
                        oppScore.toIntOrNull() ?: 0,
                        quarter.toIntOrNull() ?: 1,
                        clockMin.toIntOrNull() ?: 6,
                        clockSec.toIntOrNull() ?: 0,
                        myTimeouts.toIntOrNull() ?: 3,
                        oppTimeouts.toIntOrNull() ?: 3,
                        wearNote,
                        teamLogoPath.ifBlank { null }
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
private fun AddPlaybookCounterSheet(
    initialShell: CoverageShell,
    onDismiss: () -> Unit,
    onSave: (CoverageShell, FieldZone, String, String, String, Int, AudibleSlot, String, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var shell by remember { mutableStateOf(initialShell) }
    var zone by remember { mutableStateOf(FieldZone.OPEN_FIELD) }
    var audibleSlot by remember { mutableStateOf(AudibleSlot.SQUARE_X) }
    var formation by remember { mutableStateOf("") }
    var playName by remember { mutableStateOf("") }
    var hotRoutes by remember { mutableStateOf("") }
    var readNote by remember { mutableStateOf("") }
    var winRate by remember { mutableStateOf("75") }
    var starredMoneyPlay by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ADD PLAYBOOK COUNTER & AUDIBLE SLOT [W014]", style = MaterialTheme.typography.titleMedium, color = TacticalAmber)
            Text("Target Opponent Shell:", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CoverageShell.entries.forEach { s ->
                    OutlinedButton(
                        onClick = { shell = s },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (shell == s) TacticalAmber else SidelineCard,
                            contentColor = if (shell == s) Color.Black else Color.White
                        )
                    ) { Text(s.shortLabel, style = MaterialTheme.typography.labelSmall) }
                }
            }
            Text("EA Formation Audible Slot [W014.1]:", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AudibleSlot.entries.forEach { slot ->
                    OutlinedButton(
                        onClick = { audibleSlot = slot },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (audibleSlot == slot) MaddenElectricBlue else SidelineCard,
                            contentColor = if (audibleSlot == slot) Color.Black else Color.White
                        )
                    ) { Text(slot.controllerTag, style = MaterialTheme.typography.labelSmall) }
                }
            }
            Text("Preferred Field Zone:", style = MaterialTheme.typography.labelSmall, color = HudMutedText)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldZone.entries.forEach { z ->
                    OutlinedButton(
                        onClick = { zone = z },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (zone == z) CfbEmerald else SidelineCard,
                            contentColor = if (zone == z) Color.Black else Color.White
                        )
                    ) { Text(z.name.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                }
            }
            SidelineTextField(value = formation, onValueChange = { formation = it }, label = "Formation (e.g. Gun Trips TE)")
            SidelineTextField(value = playName, onValueChange = { playName = it }, label = "Play Name (e.g. Flood Divide)")
            SidelineTextField(value = hotRoutes, onValueChange = { hotRoutes = it }, label = "Hot-Route Shorthand (e.g. X->Drag, Y->Seam, RB->Texas) [W014.4]")
            SidelineTextField(value = readNote, onValueChange = { readNote = it }, label = "Primary Read Note")
            SidelineTextField(value = winRate, onValueChange = { winRate = it }, label = "Prior Confidence % (1-100)", isNumeric = true)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("★ Pin to Top-6 Bread-and-Butter Money Plays [W014.7]", style = MaterialTheme.typography.labelLarge, color = TacticalAmber)
                Switch(checked = starredMoneyPlay, onCheckedChange = { starredMoneyPlay = it })
            }
            BigThumbButton(
                text = "Save Counter to My Audible Bag",
                onClick = {
                    onSave(
                        shell,
                        zone,
                        formation,
                        playName,
                        readNote,
                        winRate.toIntOrNull() ?: 75,
                        audibleSlot,
                        hotRoutes,
                        starredMoneyPlay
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
private fun ThumbStepperRow(
    label: String,
    minusText: String,
    plusText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    extraButtonText: String? = null,
    onExtra: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SidelineCard,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = HudMutedText
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BigThumbButton(
                    text = minusText,
                    onClick = onMinus,
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = Color.White
                )
                BigThumbButton(
                    text = plusText,
                    onClick = onPlus,
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.Black
                )
                if (extraButtonText != null && onExtra != null) {
                    BigThumbButton(
                        text = extraButtonText,
                        onClick = onExtra,
                        modifier = Modifier.weight(0.85f),
                        containerColor = TacticalAmber,
                        contentColor = Color.Black
                    )
                }
            }
        }
    }
}
