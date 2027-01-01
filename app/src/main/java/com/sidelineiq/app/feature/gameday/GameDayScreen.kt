package com.sidelineiq.app.feature.gameday

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import com.sidelineiq.app.core.designsystem.CoverageShellDiagramCanvas
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.HudReadoutCard
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineFieldCanvas
import com.sidelineiq.app.core.designsystem.SidelineHapticCue
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.designsystem.VisualGaugeRing
import com.sidelineiq.app.core.media.SidelineMediaStore
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import com.sidelineiq.app.core.model.AcceleratedClockRunoff
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.core.model.WindVectorAxis
import com.sidelineiq.app.data.local.entity.PlayCallLogEntity
import com.sidelineiq.app.data.local.entity.PlaybookCounterNoteEntity
import com.sidelineiq.app.domain.gameday.FourthDownCall
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

@Composable
fun ColumnScope.GameDayTopReadOnlyHud(state: GameDayUiState) {
    val session = state.session
    val program = state.program

    if (session == null) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SidelineTradingCardAvatar(
                imagePath = program?.teamLogoPath.orEmpty(),
                monogramText = program?.teamName?.take(3) ?: state.activeGame.shortLabel.take(3),
                accentColor = MaterialTheme.colorScheme.primary,
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${state.activeGame.shortLabel} • VISUAL SIDELINE TABLET (CLEAN SLATE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = program?.teamName ?: "Set Up Your Program & Matchup",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // [W006.4] Live 100-yard OLED Turf Visualizer even on clean slate before kickoff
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
            title = "TEAM, LOGO & LIVE MATCHUP (${state.customCounters.size} COUNTERS SAVED)",
            primaryValue = "READY FOR KICKOFF",
            secondaryLine = "Tap '+ Set Up My Team & Start Game' below to pick a custom Team Crest photo, enter your team, or snap your TV with 5× OCR.",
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
    val modeRuleBadge = if (state.isPostseasonRules) "POSTSEASON" else "REG"
    val possBadge = if (state.weHavePossession) "MY BALL" else "DEFENSE"

    val fourth = state.fourthDownRec
    val fourthAccent = when (fourth?.recommendedCall) {
        FourthDownCall.GO_FOR_IT -> CfbEmerald
        FourthDownCall.FIELD_GOAL -> TacticalAmber
        else -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SidelineTradingCardAvatar(
            imagePath = program?.teamLogoPath.orEmpty(),
            monogramText = (program?.teamName ?: "TM").take(3),
            accentColor = MaterialTheme.colorScheme.primary,
            size = 42.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${state.activeGame.shortLabel} ($modeRuleBadge) • WK ${program?.weekNumber ?: 1} • $qLabel $clockFormatted • $possBadge",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${program?.teamName ?: "My Team"} ${session.myScore} — ${session.oppScore} ${session.opponentName}",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Timeouts: My ${session.myTimeouts} • Opp ${session.oppTimeouts}",
                style = MaterialTheme.typography.labelSmall,
                color = TacticalAmber
            )
        }
        VisualGaugeRing(
            valueText = "${fourth?.breakEvenConversionPct ?: 50}%",
            caption = "Need >=",
            progressFraction = (fourth?.breakEvenConversionPct ?: 50) / 100f,
            ringColor = fourthAccent,
            size = 46.dp
        )
    }

    // [W006.4] Live 100-Yard OLED Football Turf Visualizer tracking ball spot, hash, 1st-down laser, FG arc & wind!
    SidelineFieldCanvas(
        gameTitle = state.activeGame,
        yardLineFromOwnGoal = session.yardLineFromOwnGoal,
        yardsToGain = session.yardsToGain,
        hashMark = session.currentHash,
        maxFgRangeYards = fourth?.maxEffectiveFgRangeYards ?: 55,
        windMph = state.stadiumWindMph,
        windAxis = state.windAxis
    )

    // [W002.6] Highlight break-even conversion threshold (Need >= X%) directly on the Top 40% HUD 4th-down readout card
    HudReadoutCard(
        title = "${session.currentDown}TH & ${session.yardsToGain} @ $spotText (${session.currentHash.label})",
        badgeText = fourth?.let { "Need >= ${it.breakEvenConversionPct}%" },
        primaryValue = fourth?.let { "${it.recommendedCall.label} (+${it.winProbDeltaPct}% WP)" } ?: "READY",
        secondaryLine = buildString {
            append(fourth?.tacticalRationale ?: "")
            fourth?.let {
                append(" | Net Punt ~${it.expectedNetPuntYards}y (Opp OWN ${it.projectedOppStartYardLine})")
            }
            state.twoPointRec?.let { append(" | 2-Pt: ${it.headline}") }
        },
        accentColor = fourthAccent
    )

    val tendency = state.tendencySnapshot
    val clock = state.clockBurnPlan
    val victoryGuaranteed = clock?.canKneelOutImmediately == true
    val noteLine = if (session.wearAndTearSubAlert.isNotBlank()) {
        " • ${session.wearAndTearSubAlert}"
    } else ""

    // [W003.6] Red flashing border on Top 40% HUD clock card whenever Victory Formation kneel-out is guaranteed
    HudReadoutCard(
        title = "CLOCK (${state.accelClockRunoff.label}) • SHELL ${state.selectedShell.shortLabel.uppercase(Locale.US)} (${tendency?.successRateWorkedPct ?: 0}%)",
        badgeText = if (victoryGuaranteed) "VICTORY KNEEL" else null,
        primaryValue = when {
            victoryGuaranteed -> "KNEEL OUT NOW"
            !state.weHavePossession -> "DEF TO GUIDE"
            clock?.intentionalSafetyDirective != null -> "SAFETY DRAIN"
            else -> "${clock?.firstDownsNeededToIce ?: 1} 1ST DN TO ICE"
        },
        secondaryLine = if (victoryGuaranteed || !state.weHavePossession || clock?.intentionalSafetyDirective != null) {
            clock?.directive ?: ""
        } else {
            "${tendency?.topCounterConcept ?: ""}$noteLine"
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
    onAddPlaybookCounter: (CoverageShell, FieldZone, String, String, String, Int) -> Unit,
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
    onQuickLogPlay: (PlayOutcomeTag, String, Int?) -> Unit,
    onToggleChecklist: (Int) -> Unit
) {
    var showSetupSheet by rememberSaveable { mutableStateOf(false) }
    var startFreshGameMode by rememberSaveable { mutableStateOf(false) }
    var showAddCounterSheet by rememberSaveable { mutableStateOf(false) }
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

    // [W002.7] 4-second non-blocking 1-tap Undo snackbar banner for accidental score / yard-line / clock taps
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
                    text = "Adjusted: $undoLabel",
                    style = MaterialTheme.typography.labelLarge,
                    color = TacticalAmber,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onUndoLastStep,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = TacticalAmber,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("1-TAP UNDO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                }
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
                    BigThumbButton(
                        text = "+ Add Custom Playbook Counter",
                        onClick = { showAddCounterSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = SidelineSurfaceColor(),
                        contentColor = Color.White
                    )
                }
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

                    // [W002.3] CFB 27 OT Period (1OT / 2OT / 3OT+ Alternating 2-Pt Shootout) & [W002.4] Postseason OT Rules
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

                    // [W002.1] Kicker Kick Power (70..99) calibrating exact CFB 27 vs Madden 27 max FG range
                    ThumbStepperRow(
                        label = "Kicker Power KPW ${state.kickerKpw} (Max FG ~${state.fourthDownRec?.maxEffectiveFgRangeYards ?: 55} yds)",
                        minusText = "−2 KPW",
                        plusText = "+2 KPW",
                        onMinus = { onStepKickerKpw(-2) },
                        onPlus = { onStepKickerKpw(2) }
                    )

                    // [W002.2] Stadium Wind Vector (-20..+20 mph Headwind / Tailwind / Crosswind)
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

                    // [W003.3] Possession flip for Offense Kneel/Tempo vs Defensive Timeout Call Timing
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

                    // [W003.2] Accelerated Clock Runoff Slider Pills (Off / 20s / 15s / 10s)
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
                            // [W003.1] CFB 27 <2:00 1st-down stop vs Madden 27 continuous runoff rule
                            plan?.clockRuleSummary?.let { rule ->
                                Text(text = rule, style = MaterialTheme.typography.labelSmall, color = TacticalAmber)
                            }
                            // [W003.5] Spike (-3s) vs Hurry-Up Warp (-8s..14s) comparison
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
                                        .heightIn(min = 56.dp),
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
                                    // [W006.5] Miniature X's & O's Defensive Coverage Shell Diagram inside every tile!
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

                    // [W004.1] Sub-2ms indexed situational tendency filter toggle (sessionId, down, fieldZone)
                    val s = state.session
                    val zoneName = FieldZone.fromYardLine(s.yardLineFromOwnGoal).label
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BigThumbButton(
                            text = if (state.filterLogsByCurrentSituation) "Filter: ${s.currentDown}th Dn + Zone [ON]" else "Filter Logs: All Plays",
                            subLabel = "Indexed: $zoneName",
                            onClick = onToggleSituationalFilter,
                            modifier = Modifier.weight(1f),
                            containerColor = if (state.filterLogsByCurrentSituation) MaterialTheme.colorScheme.primaryContainer else SidelineCard,
                            contentColor = Color.White
                        )
                        BigThumbButton(
                            text = "+ Counter Note",
                            subLabel = "${state.customCounters.size} saved",
                            onClick = { showAddCounterSheet = true },
                            modifier = Modifier.weight(1f),
                            containerColor = SidelineCard,
                            contentColor = TacticalAmber
                        )
                    }

                    state.customCounters.forEach { note ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.dp, SidelineCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CoverageShellDiagramCanvas(shell = note.targetShell, isSelected = true)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "[${note.targetShell.shortLabel}] ${note.formationName} — ${note.playName}",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    if (note.primaryReadAndHotRoute.isNotBlank()) {
                                        Text(
                                            text = note.primaryReadAndHotRoute,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HudMutedText
                                        )
                                    }
                                }
                                OutlinedButton(onClick = { onDeletePlaybookCounter(note) }) {
                                    Text("Del", color = AlertCrimson, style = MaterialTheme.typography.labelSmall)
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
                                Text(
                                    text = "${log.down}&${log.distance} • ${log.playConcept} vs ${log.opponentShell.shortLabel} (${if (log.yardsGained >= 0) "+${log.yardsGained}" else "${log.yardsGained}"} yds)",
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BigThumbButton(
                            text = "Edit Team / Crest",
                            onClick = {
                                startFreshGameMode = false
                                showSetupSheet = true
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = TacticalAmber,
                            contentColor = Color.Black
                        )
                        BigThumbButton(
                            text = "+ New Opponent",
                            onClick = {
                                startFreshGameMode = true
                                showSetupSheet = true
                            },
                            modifier = Modifier.weight(1f),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.Black
                        )
                    }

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
                                .heightIn(min = 54.dp),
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
            onSave = { shell, zone, form, play, read, rate ->
                onAddPlaybookCounter(shell, zone, form, play, read, rate)
                showAddCounterSheet = false
            }
        )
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
            // [W006.6] Picture-Based Team Crest / Logo Picker Row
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
    onSave: (CoverageShell, FieldZone, String, String, String, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var shell by remember { mutableStateOf(initialShell) }
    var zone by remember { mutableStateOf(FieldZone.OPEN_FIELD) }
    var formation by remember { mutableStateOf("") }
    var playName by remember { mutableStateOf("") }
    var readNote by remember { mutableStateOf("") }
    var winRate by remember { mutableStateOf("75") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = OledTrueBlack) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ADD CUSTOM PLAYBOOK COUNTER", style = MaterialTheme.typography.titleMedium, color = TacticalAmber)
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
            SidelineTextField(value = playName, onValueChange = { playName = it }, label = "Play Name (e.g. Levels Divide)")
            SidelineTextField(value = readNote, onValueChange = { readNote = it }, label = "Primary Read / Hot-Route Adjustment")
            SidelineTextField(value = winRate, onValueChange = { winRate = it }, label = "Confidence / Win Rate % (1-100)", isNumeric = true)
            BigThumbButton(
                text = "Save Counter to My Playbook",
                onClick = { onSave(shell, zone, formation, playName, readNote, winRate.toIntOrNull() ?: 75) },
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
