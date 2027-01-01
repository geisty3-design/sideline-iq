package com.sidelineiq.app.feature.gameday

import androidx.compose.foundation.BorderStroke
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
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.domain.gameday.FourthDownCall
import java.util.Locale

@Composable
fun ColumnScope.GameDayTopReadOnlyHud(state: GameDayUiState) {
    val session = state.session
    val program = state.program
    val clockFormatted = session?.let {
        String.format(Locale.US, "%02d:%02d", it.clockSecondsRemaining / 60, it.clockSecondsRemaining % 60)
    } ?: "00:00"
    val spotText = session?.let {
        if (it.yardLineFromOwnGoal > 50) "OPP ${100 - it.yardLineFromOwnGoal}" else "OWN ${it.yardLineFromOwnGoal}"
    } ?: "OPP 38"

    // Row 1: Scoreboard + Clock + Timeouts
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${state.activeGame.shortLabel} • WK ${program?.weekNumber ?: 1} • Q${session?.quarter ?: 4} $clockFormatted",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${program?.teamName ?: "My Team"} ${session?.myScore ?: 24} — ${session?.oppScore ?: 21} ${session?.opponentName ?: "Opponent"}",
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "TOs ${session?.myTimeouts ?: 3}-${session?.oppTimeouts ?: 1}",
            style = MaterialTheme.typography.labelLarge,
            color = TacticalAmber
        )
    }

    // Row 2: 4th-Down & 2-Point Live Decision Card
    val fourth = state.fourthDownRec
    val fourthAccent = when (fourth?.recommendedCall) {
        FourthDownCall.GO_FOR_IT -> CfbEmerald
        FourthDownCall.FIELD_GOAL -> TacticalAmber
        else -> MaterialTheme.colorScheme.primary
    }
    HudReadoutCard(
        title = "SITUATIONAL: ${session?.currentDown ?: 4}TH & ${session?.yardsToGain ?: 3} @ $spotText (${session?.currentHash?.label ?: "R-Hash"})",
        primaryValue = fourth?.let { "${it.recommendedCall.label} (+${it.winProbDeltaPct}% WP)" } ?: "ANALYZING",
        secondaryLine = buildString {
            append(fourth?.tacticalRationale ?: "")
            state.twoPointRec?.let {
                append(" | Next TD: ${it.headline}")
            }
        },
        accentColor = fourthAccent
    )

    // Row 3: Clock Math + Coverage Shell Counter + CFB 27 Wear & Tear Alert
    val tendency = state.tendencySnapshot
    val clock = state.clockBurnPlan
    HudReadoutCard(
        title = "SHELL: ${state.selectedShell.shortLabel.uppercase(Locale.US)} • LOG WIN ${tendency?.successRateWorkedPct ?: 0}%",
        primaryValue = if (clock?.canKneelOutImmediately == true) "KNEEL OUT NOW" else "${clock?.firstDownsNeededToIce ?: 1} 1ST DN TO ICE",
        secondaryLine = "${tendency?.topCounterConcept ?: ""}\n${session?.wearAndTearSubAlert ?: ""}",
        accentColor = if (clock?.canKneelOutImmediately == true) CfbEmerald else MaterialTheme.colorScheme.primary
    )
}

@Composable
fun ColumnScope.GameDayBottomThumbDeck(
    state: GameDayUiState,
    onSelectTab: (GameDayThumbDeckTab) -> Unit,
    onStepDistance: (Int) -> Unit,
    onStepYardLine: (Int) -> Unit,
    onCycleDown: () -> Unit,
    onCycleHash: () -> Unit,
    onStepScore: (Boolean, Int) -> Unit,
    onStepClock: (Int) -> Unit,
    onStepOppTimeouts: (Int) -> Unit,
    onSelectShell: (CoverageShell) -> Unit,
    onQuickLogPlay: (PlayOutcomeTag) -> Unit,
    onToggleChecklist: (Int) -> Unit
) {
    // Sub-mode horizontal thumb pills
    Row(
        modifier = Modifier.fillMaxWidth(),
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when (state.selectedTab) {
            GameDayThumbDeckTab.SITUATIONAL_4TH -> {
                // One-thumb Down/Hash + Distance + Field Position steppers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "Down: ${state.session?.currentDown ?: 4}th",
                        subLabel = "Tap to cycle 1-4",
                        onClick = onCycleDown,
                        modifier = Modifier.weight(1f),
                        containerColor = SidelineCard,
                        contentColor = Color.White
                    )
                    BigThumbButton(
                        text = state.session?.currentHash?.label ?: "R-Hash",
                        subLabel = "Tap to shift hash",
                        onClick = onCycleHash,
                        modifier = Modifier.weight(1f),
                        containerColor = SidelineCard,
                        contentColor = TacticalAmber
                    )
                }

                ThumbStepperRow(
                    label = "Yards To Go (${state.session?.yardsToGain ?: 3} yds)",
                    minusText = "−1 Yd",
                    plusText = "+1 Yd",
                    onMinus = { onStepDistance(-1) },
                    onPlus = { onStepDistance(1) }
                )

                val spot = state.session?.yardLineFromOwnGoal ?: 62
                val spotPretty = if (spot > 50) "OPP ${100 - spot}" else "OWN $spot"
                ThumbStepperRow(
                    label = "Ball Spot ($spotPretty)",
                    minusText = "−5 Yds",
                    plusText = "+5 Yds",
                    onMinus = { onStepYardLine(-5) },
                    onPlus = { onStepYardLine(5) }
                )

                ThumbStepperRow(
                    label = "My Score (${state.session?.myScore ?: 24}) vs Opp (${state.session?.oppScore ?: 21})",
                    minusText = "My +3 / +7",
                    plusText = "Opp +3 / +7",
                    onMinus = { onStepScore(true, 3) },
                    onPlus = { onStepScore(false, 3) }
                )
            }

            GameDayThumbDeckTab.CLOCK_MATH -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SidelineCard,
                    border = BorderStroke(1.dp, SidelineCardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = state.clockBurnPlan?.directive ?: "Adjust clock and timeouts below.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Series Runoff Cap: ${state.clockBurnPlan?.maxClockBurnSecondsCurrentSeries ?: 0}s • Post-Series Clock: ${state.clockBurnPlan?.projectedClockRemainingAfterSeries ?: 0}s",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudMutedText
                        )
                    }
                }

                ThumbStepperRow(
                    label = "Game Clock (±15 Seconds)",
                    minusText = "−15s Burn",
                    plusText = "+15s Add",
                    onMinus = { onStepClock(-15) },
                    onPlus = { onStepClock(15) }
                )

                ThumbStepperRow(
                    label = "Opponent Timeouts (${state.session?.oppTimeouts ?: 1} Left)",
                    minusText = "Use Opp TO",
                    plusText = "+1 Opp TO",
                    onMinus = { onStepOppTimeouts(-1) },
                    onPlus = { onStepOppTimeouts(1) }
                )
            }

            GameDayThumbDeckTab.SHELL_TRACKER -> {
                // Big 2-column coverage shell buttons
                val featuredShells = listOf(
                    CoverageShell.COVER_2,
                    CoverageShell.COVER_3_SKY,
                    CoverageShell.MATCH_PALMS,
                    CoverageShell.COVER_0_BLITZ,
                    CoverageShell.COVER_4_QUARTERS,
                    CoverageShell.MAN_COVER_1
                )
                featuredShells.chunked(2).forEach { pair ->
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
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else SidelineCard,
                                    contentColor = if (isSelected) Color.White else HudMutedText
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else SidelineCardBorder
                                )
                            ) {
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

                // Giant bottom-anchored WORKED vs BURNED tap targets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "LOG: WORKED",
                        subLabel = "+Yds vs ${state.selectedShell.shortLabel}",
                        onClick = { onQuickLogPlay(PlayOutcomeTag.WORKED) },
                        modifier = Modifier.weight(1f),
                        containerColor = CfbEmerald,
                        contentColor = Color.Black
                    )
                    BigThumbButton(
                        text = "LOG: BURNED",
                        subLabel = "Blitz / Clamp",
                        onClick = { onQuickLogPlay(PlayOutcomeTag.BURNED_PRESSURE) },
                        modifier = Modifier.weight(1f),
                        containerColor = AlertCrimson,
                        contentColor = Color.White
                    )
                }
            }

            GameDayThumbDeckTab.BREAK_CHECKLIST -> {
                val s = state.session
                val items = listOf(
                    Triple(0, "Turnover & Ball Security Audit (RB High-and-Tight in Traffic)", s?.halftimeTurnoversChecked == true),
                    Triple(1, "Pass Rush & Blitz Pickup Slide Check (${state.tendencySnapshot?.pressureBurnCount ?: 0} Pressure Burns)", s?.halftimePressureChecked == true),
                    Triple(2, "Run / RPO / Play-Action Tendency Balance Check", s?.halftimeRunPassChecked == true),
                    Triple(
                        3,
                        if (state.activeGame == GameTitle.CFB_27) {
                            "CFB 27 Wear & Tear Sub Check: ${s?.wearAndTearSubAlert ?: "Rotate fatigued starters"}"
                        } else {
                            "Madden 27 Progressive Fatigue & Pass-Rush Rotation Check"
                        },
                        s?.halftimeWearAndTearChecked == true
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
                        border = BorderStroke(
                            1.dp,
                            if (checked) CfbEmerald else SidelineCardBorder
                        )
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

@Composable
private fun ThumbStepperRow(
    label: String,
    minusText: String,
    plusText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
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
            }
        }
    }
}
