package com.sidelineiq.app.core.designsystem

import android.view.HapticFeedbackConstants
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.model.GameTitle

enum class BottomNavSection {
    GAME_DAY,
    PROGRAM_OFFICE
}

/**
 * Pixel 10 Pro XL (`1344 x 2992`, 6.8-inch 20:9) Ergonomic Split Scaffold.
 *
 * - Top 40% (`weight(0.40f)`): Strictly read-only, high-contrast situational OLED HUD.
 *   Zero clickable elements are placed here so the coach never shifts grip while holding a controller.
 * - Bottom 60% (`weight(0.60f)`): One-thumb interactive control deck, mode toggles (`CFB 27` vs `MADDEN 27`),
 *   `5x TV` telephoto OCR trigger, and bottom navigation bar.
 */
@Composable
fun ThumbZoneScaffold(
    activeGame: GameTitle,
    activeSection: BottomNavSection,
    onToggleGame: (GameTitle) -> Unit,
    onSelectSection: (BottomNavSection) -> Unit,
    onOpenTvOcr: () -> Unit,
    waveBadgeLabel: String = "W000",
    hasWaveUpdateReady: Boolean = false,
    onOpenWaveUpdater: () -> Unit = {},
    topReadOnlyHud: @Composable ColumnScope.() -> Unit,
    bottomThumbDeck: @Composable ColumnScope.() -> Unit
) {
    val view = LocalView.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledTrueBlack)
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

        // Thumb Horizon Visual Divider (Marks 40% / 60% boundary at ~1196px on Pixel 10 Pro XL)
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
            // Scrollable / Dynamic Feature Controls anchored inside the thumb reach zone
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bottomThumbDeck()
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Persistent Bottom Thumb Bar: CFB 27 <-> Madden 27 Toggle + Wave OTA + 5x TV Snap + Section Nav
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SidelineCard,
                border = BorderStroke(1.dp, SidelineCardBorder),
                modifier = Modifier.fillMaxWidth()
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
                        // Game Mode Pill
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GameTitle.entries.forEach { game ->
                                val selected = game == activeGame
                                OutlinedButton(
                                    onClick = {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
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

                        // 100-Wave GitHub Auto-OTA Trigger Pill
                        OutlinedButton(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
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
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = waveBadgeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        // 5x Telephoto Couch-to-TV OCR Trigger
                        Button(
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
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

                    // Primary Hub Switcher (Live Game-Day vs Dynasty/Franchise Office)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThumbNavTab(
                            modifier = Modifier.weight(1f),
                            label = "Live Sideline",
                            selected = activeSection == BottomNavSection.GAME_DAY,
                            icon = { Icon(Icons.Default.SportsFootball, contentDescription = null) },
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectSection(BottomNavSection.GAME_DAY)
                            }
                        )
                        ThumbNavTab(
                            modifier = Modifier.weight(1f),
                            label = if (activeGame == GameTitle.CFB_27) "Dynasty & NIL" else "Front Office",
                            selected = activeSection == BottomNavSection.PROGRAM_OFFICE,
                            icon = { Icon(Icons.Default.Leaderboard, contentDescription = null) },
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectSection(BottomNavSection.PROGRAM_OFFICE)
                            }
                        )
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
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primary else OledTrueBlack,
            contentColor = if (selected) Color.Black else MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        icon()
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Large 60dp+ thumb-friendly tactile button designed for blind one-handed taps between snaps.
 */
@Composable
fun BigThumbButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.Black,
    subLabel: String? = null
) {
    val view = LocalView.current
    Button(
        onClick = {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            onClick()
        },
        modifier = modifier.heightIn(min = 60.dp),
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
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = SidelineCard,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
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
                    color = HudMutedText
                )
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
