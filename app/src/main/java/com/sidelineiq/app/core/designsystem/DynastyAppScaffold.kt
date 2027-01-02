package com.sidelineiq.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.model.GameTitle

enum class DynastyNavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Dashboard),
    ROSTER("Roster", Icons.Default.Groups),
    SCOUTING("Scouting", Icons.Default.PersonSearch),
    GAMES("Games", Icons.Default.SportsFootball),
    VAULT("Vault", Icons.Default.TableChart)
}

/**
 * Full-Screen Modern Dynasty Dashboard Shell (replaces the cramped 40%/60% split screen!).
 * - Clean Top Bar with CFB 27 / Madden 27 Universe Pill Switcher, Scan TV action, and subtle Update pill.
 * - 100% full-height spacious scrollable content canvas.
 * - Sleek 5-Tab Bottom Navigation Bar (`Home`, `Roster`, `Scouting`, `Games`, `Vault`).
 */
@Composable
fun DynastyAppScaffold(
    activeGame: GameTitle,
    activeTab: DynastyNavTab,
    onToggleGame: (GameTitle) -> Unit,
    onSelectTab: (DynastyNavTab) -> Unit,
    onOpenTvOcr: () -> Unit,
    hasWaveUpdateReady: Boolean,
    installedWaveLabel: String,
    onOpenWaveUpdater: () -> Unit,
    onThumbTouchActivity: () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .ltpoThumbContactSensor(onThumbTouch = onThumbTouchActivity),
        containerColor = OledTrueBlack,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SidelineSurface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Clean Segmented Game Switcher (CFB 27 | Madden 27)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(OledTrueBlack)
                            .border(1.dp, SidelineCardBorder, RoundedCornerShape(12.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        GameTitle.entries.forEach { game ->
                            val selected = game == activeGame
                            val accent = if (game == GameTitle.CFB_27) CfbEmerald else MaddenElectricBlue
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) accent else Color.Transparent)
                                    .clickable {
                                        SidelineHaptics.trigger(context, view, SidelineHapticCue.STEPPER_TICK)
                                        onToggleGame(game)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (game == GameTitle.CFB_27) "CFB 27" else "Madden 27",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color(0xFF04131D) else HudMutedText
                                )
                            }
                        }
                    }

                    // Clean Action Pills: Scan TV + Update
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                SidelineHaptics.trigger(context, view, SidelineHapticCue.PLAY_WORKED_CLICK)
                                onOpenTvOcr()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = SidelineCard,
                            border = BorderStroke(1.dp, SidelineCardBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Scan TV",
                                    tint = TacticalAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Scan TV",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                SidelineHaptics.trigger(context, view, SidelineHapticCue.STEPPER_TICK)
                                onOpenWaveUpdater()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (hasWaveUpdateReady) CfbEmerald else SidelineCard,
                            border = BorderStroke(
                                1.dp,
                                if (hasWaveUpdateReady) CfbEmerald else SidelineCardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (hasWaveUpdateReady) {
                                    Icon(
                                        imageVector = Icons.Default.SystemUpdate,
                                        contentDescription = "Update Available",
                                        tint = Color(0xFF031B12),
                                        modifier = Modifier.size(15.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                Text(
                                    text = if (hasWaveUpdateReady) "Update" else installedWaveLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (hasWaveUpdateReady) Color(0xFF031B12) else HudMutedText
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = SidelineCardBorder.copy(alpha = 0.6f))
            }
        },
        bottomBar = {
            Column(modifier = Modifier.background(SidelineSurface)) {
                HorizontalDivider(thickness = 1.dp, color = SidelineCardBorder.copy(alpha = 0.6f))
                NavigationBar(
                    containerColor = SidelineSurface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    DynastyNavTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val tabTitle = when (tab) {
                            DynastyNavTab.SCOUTING ->
                                if (activeGame == GameTitle.CFB_27) "Recruiting" else "Draft/Trade"
                            else -> tab.label
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                SidelineHaptics.trigger(context, view, SidelineHapticCue.STEPPER_TICK)
                                onSelectTab(tab)
                            },
                            icon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tabTitle,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tabTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                unselectedIconColor = HudMutedText,
                                unselectedTextColor = HudMutedText
                            )
                        )
                    }
                }
            }
        },
        content = content
    )
}

/**
 * Clean Segmented Pill Selector shared across Roster, Scouting, Games, and Vault tabs.
 */
@Composable
fun DynastySegmentedPills(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SidelineSurface)
            .border(1.dp, SidelineCardBorder, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, title ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(idx) }
                    .padding(vertical = 9.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else HudMutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DynastySectionHeader(
    title: String,
    trailingText: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        trailingText?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                color = HudMutedText
            )
        }
    }
}

@Composable
fun DynastyEmptyStateCard(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SidelineCard,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = HudMutedText
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onCtaClick() }
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                )
            }
        }
    }
}

