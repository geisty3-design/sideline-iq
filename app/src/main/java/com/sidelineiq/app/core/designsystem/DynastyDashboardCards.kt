package com.sidelineiq.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.media.SidelineTradingCardAvatar
import java.util.Locale

// ==================== DYNASTY DASHBOARD BROADCAST DARK-GLASS PALETTE ====================
val DdNavyDeep = Color(0xFF080E1A)
val DdNavyCard = Color(0xFF0F1829)
val DdNavyHighlight = Color(0xFF16233B)
val DdNavyBorder = Color(0xFF233554)
val DdPillSurface = Color(0xFF09101D)

@Immutable
data class DdBentoMetric(
    val label: String,
    val value: String,
    val accentColor: Color
)

@Immutable
data class DdComparablePlayer(
    val idKey: String,
    val fullName: String,
    val positionTag: String,
    val avatarPath: String = "",
    val badgeMonogram: String,
    val metric1Label: String,
    val metric1Numeric: Double,
    val metric1Display: String,
    val metric2Label: String,
    val metric2Numeric: Double,
    val metric2Display: String,
    val metric3Label: String,
    val metric3Numeric: Double,
    val metric3Display: String,
    val higherMetric2IsBetter: Boolean = true
)

/**
 * [W010.6] Dynasty Dashboard Broadcast Team Header Card (100% Read-Only Top 40% HUD safe: ZERO clickable nodes).
 * Displays Team Crest, League/Season tag, Team Title, OVR / OFF / DEF Rating Pills, Cap/NIL Pill, and Radial Ring.
 */
@Composable
fun DynastyDashboardTeamHeaderCard(
    crestImagePath: String,
    crestMonogram: String,
    leagueBadge: String,
    teamHeadline: String,
    ovrLabel: String,
    offLabel: String,
    defLabel: String,
    capOrNilPill: String,
    gaugeValueText: String,
    gaugeCaption: String,
    gaugeProgress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val gradient = Brush.horizontalGradient(
        colors = listOf(
            DdNavyCard,
            DdNavyHighlight.copy(alpha = 0.92f),
            DdNavyDeep
        )
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(gradient)
            .border(1.2.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SidelineTradingCardAvatar(
                    imagePath = crestImagePath,
                    monogramText = crestMonogram,
                    accentColor = accentColor,
                    size = 42.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = leagueBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = teamHeadline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                VisualGaugeRing(
                    valueText = gaugeValueText,
                    caption = gaugeCaption,
                    progressFraction = gaugeProgress.coerceIn(0.04f, 1.0f),
                    ringColor = accentColor,
                    size = 44.dp
                )
            }

            // Dynasty Dashboard Signature Rating & Cap/NIL Pill Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DdRatingPill(tag = "OVR", value = ovrLabel, accent = accentColor, modifier = Modifier.weight(1f))
                DdRatingPill(tag = "OFF", value = offLabel, accent = CfbEmerald, modifier = Modifier.weight(1f))
                DdRatingPill(tag = "DEF", value = defLabel, accent = MaddenElectricBlue, modifier = Modifier.weight(1f))
                DdRatingPill(tag = "BANK", value = capOrNilPill, accent = TacticalAmber, modifier = Modifier.weight(1.35f))
            }
        }
    }
}

@Composable
private fun DdRatingPill(
    tag: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(DdPillSurface)
            .border(1.dp, DdNavyBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = HudMutedText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * [W010.6] Dynasty Dashboard Weekly Matchup & Tactical Booth Preview Banner (Read-Only Top HUD safe).
 */
@Composable
fun DynastyDashboardMatchupBanner(
    weekAndClockTag: String,
    myTeamLabel: String,
    myScore: Int,
    oppTeamLabel: String,
    oppScore: Int,
    callBadge: String,
    tacticalSubtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DdNavyCard,
        border = BorderStroke(1.dp, DdNavyBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = weekAndClockTag,
                    style = MaterialTheme.typography.labelSmall,
                    color = HudMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .background(accentColor.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = callBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        maxLines = 1
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$myTeamLabel  $myScore",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (myScore >= oppScore) CfbEmerald else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "VS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TacticalAmber,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                Text(
                    text = "$oppScore  $oppTeamLabel",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (oppScore > myScore) AlertCrimson else Color.White,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = tacticalSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dynasty Dashboard Compact Bento Overview Strip (Read-Only Top HUD or Bottom Deck safe).
 */
@Composable
fun DynastyDashboardBentoStatRow(
    metrics: List<DdBentoMetric>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        metrics.forEach { item ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(DdNavyCard)
                    .border(1.dp, DdNavyBorder, RoundedCornerShape(11.dp))
                    .padding(horizontal = 7.dp, vertical = 5.dp)
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = HudMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.value,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = item.accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Dynasty Dashboard Signature Feature: "Compare up to three players to see who's the best"
 * Anchored inside the Bottom 60% Thumb Deck so all tap targets stay 100% one-handed thumb accessible!
 */
@Composable
fun DynastyDashboardThreePlayerCompareCard(
    sectionTitle: String,
    players: List<DdComparablePlayer>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var selectedIdsCsv by rememberSaveable { mutableStateOf("") }

    val validIds = players.map { it.idKey }.toSet()
    val currentSelectedIds = selectedIdsCsv
        .split(",")
        .filter { it.isNotBlank() && it in validIds }
        .ifEmpty { players.take(3).map { it.idKey } }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = DdNavyCard,
        border = BorderStroke(1.2.dp, if (expanded) accentColor else DdNavyBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "DYNASTY DASHBOARD • 3-PLAYER COMPARE",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                    Text(
                        text = if (players.size < 2) {
                            "$sectionTitle (Add 2+ players to compare)"
                        } else {
                            "$sectionTitle (${currentSelectedIds.size.coerceAtMost(3)} of ${players.size} selected)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (players.size >= 2) {
                    OutlinedButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.heightIn(min = 42.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (expanded) accentColor else DdPillSurface,
                            contentColor = if (expanded) Color.Black else accentColor
                        ),
                        border = BorderStroke(1.dp, accentColor),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (expanded) "Hide" else "Compare 3",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            if (expanded && players.size >= 2) {
                // Thumb-zone player picker chips (tap to toggle up to 3 players)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .systemGestureExclusion()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    players.forEach { candidate ->
                        val isChosen = candidate.idKey in currentSelectedIds
                        OutlinedButton(
                            onClick = {
                                val next = if (isChosen) {
                                    if (currentSelectedIds.size > 2) currentSelectedIds - candidate.idKey else currentSelectedIds
                                } else {
                                    (currentSelectedIds + candidate.idKey).takeLast(3)
                                }
                                selectedIdsCsv = next.joinToString(",")
                            },
                            modifier = Modifier.heightIn(min = 40.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isChosen) accentColor.copy(alpha = 0.22f) else DdPillSurface,
                                contentColor = if (isChosen) Color.White else HudMutedText
                            ),
                            border = BorderStroke(1.dp, if (isChosen) accentColor else DdNavyBorder),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${candidate.positionTag} ${candidate.fullName.take(12)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isChosen) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        }
                    }
                }

                val compared = players.filter { it.idKey in currentSelectedIds }.take(3)
                if (compared.size >= 2) {
                    val bestM1 = compared.maxOf { it.metric1Numeric }
                    val bestM2 = if (compared.first().higherMetric2IsBetter) {
                        compared.maxOf { it.metric2Numeric }
                    } else {
                        compared.minOf { it.metric2Numeric }
                    }
                    val bestM3 = compared.maxOf { it.metric3Numeric }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        compared.forEach { p ->
                            val winsCount = (if (p.metric1Numeric == bestM1) 1 else 0) +
                                (if (p.metric2Numeric == bestM2) 1 else 0) +
                                (if (p.metric3Numeric == bestM3) 1 else 0)
                            val isOverallEdge = winsCount >= 2

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DdPillSurface)
                                    .border(
                                        width = if (isOverallEdge) 1.5.dp else 1.dp,
                                        color = if (isOverallEdge) CfbEmerald else DdNavyBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                SidelineTradingCardAvatar(
                                    imagePath = p.avatarPath,
                                    monogramText = p.badgeMonogram,
                                    accentColor = if (isOverallEdge) CfbEmerald else accentColor,
                                    size = 38.dp
                                )
                                Text(
                                    text = p.fullName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (isOverallEdge) "${p.positionTag} • EDGE ★" else p.positionTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOverallEdge) CfbEmerald else HudMutedText,
                                    maxLines = 1
                                )
                                DdCompareMetricCell(
                                    label = p.metric1Label,
                                    value = p.metric1Display,
                                    isLeader = p.metric1Numeric == bestM1
                                )
                                DdCompareMetricCell(
                                    label = p.metric2Label,
                                    value = p.metric2Display,
                                    isLeader = p.metric2Numeric == bestM2
                                )
                                DdCompareMetricCell(
                                    label = p.metric3Label,
                                    value = p.metric3Display,
                                    isLeader = p.metric3Numeric == bestM3
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DdCompareMetricCell(
    label: String,
    value: String,
    isLeader: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(if (isLeader) CfbEmerald.copy(alpha = 0.16f) else DdNavyCard)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = HudMutedText,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = if (isLeader) CfbEmerald else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Immutable
data class DdScheduleRecapItem(
    val idKey: String,
    val weekNumber: Int,
    val opponentName: String,
    val myScore: Int,
    val oppScore: Int,
    val recapBullets: List<String>
)

/**
 * [W011.6]–[W014.6] Dynasty Dashboard Week-by-Week Schedule Scoreboard Strip (`W/L` pills)
 * + Team-vs-Team Score Split Bar + Readable Weekly Game Recap Story Card!
 */
@Composable
fun DynastyDashboardScheduleRecapCard(
    games: List<DdScheduleRecapItem>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    var selectedGameKey by rememberSaveable { mutableStateOf("") }
    val activeGame = games.firstOrNull { it.idKey == selectedGameKey } ?: games.lastOrNull()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = DdNavyCard,
        border = BorderStroke(1.2.dp, DdNavyBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val wins = games.count { it.myScore > it.oppScore }
            val losses = games.count { it.myScore < it.oppScore }
            val ties = games.count { it.myScore == it.oppScore }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DYNASTY DASHBOARD • SCHEDULE & WEEKLY RECAPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
                Text(
                    text = if (games.isEmpty()) "0 GAMES" else "$wins-$losses${if (ties > 0) "-$ties" else ""}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = CfbEmerald
                )
            }

            if (games.isEmpty()) {
                Text(
                    text = "Tap 'Archive Completed Game -> Schedule & Sheets' when Q4 ends to build your Week-by-Week Scoreboard Strip & Weekly Game Recaps.",
                    style = MaterialTheme.typography.labelSmall,
                    color = HudMutedText
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .systemGestureExclusion()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    games.forEach { g ->
                        val isWin = g.myScore > g.oppScore
                        val isLoss = g.myScore < g.oppScore
                        val wlChar = if (isWin) "W" else if (isLoss) "L" else "T"
                        val pillAccent = if (isWin) CfbEmerald else if (isLoss) AlertCrimson else TacticalAmber
                        val isSelected = activeGame?.idKey == g.idKey

                        OutlinedButton(
                            onClick = { selectedGameKey = g.idKey },
                            modifier = Modifier.heightIn(min = 42.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isSelected) pillAccent.copy(alpha = 0.22f) else DdPillSurface,
                                contentColor = Color.White
                            ),
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, pillAccent),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "WK ${g.weekNumber} $wlChar ${g.myScore}-${g.oppScore} ${g.opponentName.take(8)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = pillAccent
                            )
                        }
                    }
                }

                activeGame?.let { g ->
                    val totalPts = (g.myScore + g.oppScore).coerceAtLeast(1)
                    val myShare = (g.myScore.toFloat() / totalPts.toFloat()).coerceIn(0.08f, 0.92f)
                    VisualStatBar(
                        label = "Week ${g.weekNumber} Matchup Split vs ${g.opponentName}",
                        valueLabel = "${g.myScore} - ${g.oppScore}",
                        fraction = myShare,
                        barColor = if (g.myScore >= g.oppScore) CfbEmerald else AlertCrimson
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DdPillSurface)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "WEEK ${g.weekNumber} GAME RECAP • VS ${g.opponentName.uppercase(Locale.US)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = TacticalAmber
                        )
                        g.recapBullets.forEach { bullet ->
                            Text(
                                text = "• $bullet",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

