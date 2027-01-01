package com.sidelineiq.app.core.designsystem

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.model.GameTitle

enum class BottomNavSection {
    GAME_DAY,
    PROGRAM_OFFICE,
    STATS_AND_SHEETS
}

/**
 * Pixel 10 Pro XL (`1344 x 2992`, 6.8-inch 20:9) Ergonomic Split Scaffold — Wave 001 Edition:
 * - [W001.1] Left-Handed vs Right-Handed controller-grip mirroring
 * - [W001.2] Android 18 `VibrationEffect.Composition` tactile primitives
 * - [W001.3] Dynamic `64dp` Rapid-Snap No-Huddle minimum touch targets
 * - [W001.4] `Modifier.systemGestureExclusion()` on the bottom `120dp` thumb bar
 */
@Composable
fun ThumbZoneScaffold(
    activeGame: GameTitle,
    activeSection: BottomNavSection,
    onToggleGame: (GameTitle) -> Unit,
    onSelectSection: (BottomNavSection) -> Unit,
    onOpenTvOcr: () -> Unit,
    waveBadgeLabel: String = "W005",
    ltpoBadgeLabel: String = "10Hz LTPO",
    onThumbTouchActivity: () -> Unit = {},
    hasWaveUpdateReady: Boolean = false,
    onOpenWaveUpdater: () -> Unit = {},
    topReadOnlyHud: @Composable ColumnScope.() -> Unit,
    bottomThumbDeck: @Composable ColumnScope.() -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val ergonomics = LocalSidelineErgonomics.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledTrueBlack)
            .ltpoThumbContactSensor(onThumbTouch = onThumbTouchActivity)
    ) {
        // ==================== TOP 40% READ-ONLY SITUATIONAL HUD ====================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.40f)
                .background(OledTrueBlack)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .semantics { heading() },
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            topReadOnlyHud()
        }

        HorizontalDivider(
            thickness = 2.dp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        )

        // ==================== BOTTOM 60% ONE-THUMB CONTROL DECK ====================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.60f)
                .background(SidelineSurface)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bottomThumbDeck()
            }

            Spacer(modifier = Modifier.height(8.dp))

            // [W001.4] System gesture exclusion protects fast bottom-bar thumb taps from accidental edge-back swipes
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SidelineCard,
                border = BorderStroke(1.dp, SidelineCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .systemGestureExclusion()
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val quickToolsBlock: @Composable () -> Unit = {
                            OutlinedButton(
                                onClick = {
                                    SidelineHaptics.trigger(context, view, SidelineHapticCue.STEPPER_TICK)
                                    onOpenWaveUpdater()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (hasWaveUpdateReady) CfbEmerald else OledTrueBlack,
                                    contentColor = if (hasWaveUpdateReady) Color.Black else CfbEmerald
                                ),
                                border = BorderStroke(
                                    width = 1.5.dp,
                                    color = if (hasWaveUpdateReady) CfbEmerald else SidelineCardBorder
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = waveBadgeLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = ltpoBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasWaveUpdateReady) Color.Black else HudMutedText
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    SidelineHaptics.trigger(context, view, SidelineHapticCue.PLAY_WORKED_CLICK)
                                    onOpenTvOcr()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TacticalAmber,
                                    contentColor = Color.Black
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Snap TV Screen 5x OCR"
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "5× TV",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        // [W001.1] Mirror action triggers to left side when Left-Handed Controller Grip is active
                        if (ergonomics.leftHandedGrip) {
                            quickToolsBlock()
                        }

                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GameTitle.entries.forEach { game ->
                                val selected = game == activeGame
                                OutlinedButton(
                                    onClick = {
                                        SidelineHaptics.trigger(context, view, SidelineHapticCue.STEPPER_TICK)
                                        onToggleGame(game)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            Color.Transparent
                                        },
                                        contentColor = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            HudMutedText
                                        }
                                    ),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else SidelineCardBorder
                                    ),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = game.shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (!ergonomics.leftHandedGrip) {
                            quickToolsBlock()
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = if (ergonomics.leftHandedGrip) {
                            listOf(
                                BottomNavSection.STATS_AND_SHEETS,
                                BottomNavSection.PROGRAM_OFFICE,
                                BottomNavSection.GAME_DAY
                            )
                        } else {
                            listOf(
                                BottomNavSection.GAME_DAY,
                                BottomNavSection.PROGRAM_OFFICE,
                                BottomNavSection.STATS_AND_SHEETS
                            )
                        }
                        tabs.forEach { section ->
                            val tabLabel = when (section) {
                                BottomNavSection.GAME_DAY -> "Sideline"
                                BottomNavSection.PROGRAM_OFFICE ->
                                    if (activeGame == GameTitle.CFB_27) "Dynasty" else "Office"
                                BottomNavSection.STATS_AND_SHEETS -> "Stats/Sheets"
                            }
                            val tabIcon = when (section) {
                                BottomNavSection.GAME_DAY -> Icons.Default.SportsFootball
                                BottomNavSection.PROGRAM_OFFICE -> Icons.Default.Leaderboard
                                BottomNavSection.STATS_AND_SHEETS -> Icons.Default.TableChart
                            }
                            ThumbNavTab(
                                modifier = Modifier.weight(1f),
                                label = tabLabel,
                                selected = activeSection == section,
                                icon = {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    SidelineHaptics.trigger(context, view, SidelineHapticCue.STEPPER_TICK)
                                    onSelectSection(section)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThumbNavTab(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val minH = if (LocalSidelineErgonomics.current.rapidSnap64Dp) 58.dp else 52.dp
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = minH),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else OledTrueBlack,
            contentColor = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
    ) {
        icon()
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BigThumbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.Black,
    subLabel: String? = null,
    hapticCue: SidelineHapticCue = SidelineHapticCue.STEPPER_TICK
) {
    val context = LocalContext.current
    val view = LocalView.current
    // [W001.3] Enforce dynamic 64dp+ touch targets when Rapid-Snap No-Huddle mode is active
    val minHeight = if (LocalSidelineErgonomics.current.rapidSnap64Dp) 66.dp else 58.dp

    Button(
        onClick = {
            SidelineHaptics.trigger(context, view, hapticCue)
            onClick()
        },
        modifier = modifier.heightIn(min = minHeight),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subLabel != null) {
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HudReadoutCard(
    title: String,
    primaryValue: String,
    secondaryLine: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    badgeText: String? = null,
    flashingRedBorder: Boolean = false,
    modifier: Modifier = Modifier
) {
    // [W003.6] Red flashing border on Top 40% HUD clock card whenever Victory Formation kneel-out is guaranteed
    val effectiveBorder = if (flashingRedBorder) {
        val pulseTransition = rememberInfiniteTransition(label = "victoryKneelPulse")
        val pulseAlpha = pulseTransition.animateFloat(
            initialValue = 0.28f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520),
                repeatMode = RepeatMode.Reverse
            ),
            label = "victoryRedBorderAlpha"
        ).value
        BorderStroke(2.2.dp, AlertCrimson.copy(alpha = pulseAlpha))
    } else {
        BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SidelineCard,
        border = effectiveBorder
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = HudMutedText,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!badgeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .background(TacticalAmber.copy(alpha = 0.20f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = TacticalAmber
                        )
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .background(accentColor.copy(alpha = 0.18f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = primaryValue,
                        style = MaterialTheme.typography.labelLarge,
                        color = accentColor
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = secondaryLine,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SidelineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isNumeric: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = if (isNumeric) {
            KeyboardOptions(keyboardType = KeyboardType.Decimal)
        } else {
            KeyboardOptions.Default
        },
        modifier = modifier.fillMaxWidth()
    )
}
