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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsFootball
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.sidelineiq.app.core.model.SportsTeamPreset

enum class DynastyNavTab(val label: String, val icon: ImageVector) {
    HOME("Hub", Icons.Default.Home),
    GAMES("Schedule", Icons.Default.CalendarMonth),
    ROSTER("Roster", Icons.Default.Groups),
    SCOUTING("Scouting", Icons.Default.PersonSearch),
    VAULT("Career", Icons.Default.EmojiEvents)
}

/**
 * Clean Apple Sports / ESPN / Sleeper App Shell:
 * - Top Bar: Active Team / Save Switcher Pill on the left; 1-tap Light/Dark toggle, optional Live Coach,
 *   TV Camera Scan, and Settings/Update icon on the right (zero technical jargon!).
 * - 5 Clean Bottom Tabs: Hub, Schedule, Roster, Recruiting/Draft, Career.
 */
@Composable
fun DynastyAppScaffold(
    activeGame: GameTitle,
    activeTab: DynastyNavTab,
    teamPreset: SportsTeamPreset,
    teamLogoPath: String,
    seasonYear: Int?,
    hasConfiguredTeam: Boolean,
    isLightTheme: Boolean,
    onOpenSaveSwitcher: () -> Unit,
    onToggleLightTheme: () -> Unit,
    onOpenLiveCoach: () -> Unit,
    onSelectTab: (DynastyNavTab) -> Unit,
    onOpenTvOcr: () -> Unit,
    hasWaveUpdateReady: Boolean,
    onOpenSettingsAndUpdates: () -> Unit,
    onThumbTouchActivity: () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = LocalSportsPalette.current

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .ltpoThumbContactSensor(onThumbTouch = onThumbTouchActivity),
        containerColor = palette.canvas,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surface)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Active Dynasty / Franchise Switcher Pill
                    Surface(
                        onClick = onOpenSaveSwitcher,
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceMuted,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TeamCrestBadge(
                                teamPreset = teamPreset,
                                logoPath = teamLogoPath,
                                size = 30.dp
                            )
                            Spacer(modifier = Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = if (hasConfiguredTeam) teamPreset.name else "Choose Your Team",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (hasConfiguredTeam && seasonYear != null) {
                                        "$seasonYear • ${activeGame.shortLabel}"
                                    } else {
                                        "${activeGame.shortLabel} • Tap to Switch or Create"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ExpandMore,
                                contentDescription = "Switch Dynasty or Franchise",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Right: Clean subtle utility icons (Live Coach tucked neatly here!)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onOpenLiveCoach,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsFootball,
                                contentDescription = "Live Game Coach",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onOpenTvOcr,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Scan TV Screen",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleLightTheme,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = if (isLightTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = "Toggle Light or Dark Theme",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = onOpenSettingsAndUpdates,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Settings and Updates",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            if (hasWaveUpdateReady) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 6.dp, end = 6.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(palette.winGreen)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = palette.hairline)
            }
        },
        bottomBar = {
            Column(modifier = Modifier.background(palette.surface)) {
                HorizontalDivider(thickness = 1.dp, color = palette.hairline)
                NavigationBar(
                    containerColor = palette.surface,
                    tonalElevation = 0.dp,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    DynastyNavTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val tabTitle = when (tab) {
                            DynastyNavTab.SCOUTING ->
                                if (activeGame == GameTitle.CFB_27) "Recruiting" else "Draft"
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
                                selectedIconColor = palette.teamAccent,
                                selectedTextColor = palette.teamAccent,
                                indicatorColor = palette.teamAccent.copy(alpha = 0.13f),
                                unselectedIconColor = palette.textSecondary,
                                unselectedTextColor = palette.textSecondary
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
 * Clean Apple Sports / Sleeper Segmented Control.
 */
@Composable
fun DynastySegmentedPills(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceMuted)
            .border(1.dp, palette.hairline, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { idx, title ->
            val selected = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) palette.surface else Color.Transparent)
                    .then(
                        if (selected) Modifier.border(1.dp, palette.hairline, RoundedCornerShape(9.dp))
                        else Modifier
                    )
                    .clickable { onSelect(idx) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) palette.textPrimary else palette.textSecondary,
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
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        trailingText?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (onTrailingClick != null) palette.teamAccent else palette.textSecondary,
                modifier = if (onTrailingClick != null) Modifier.clickable { onTrailingClick() } else Modifier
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
    val palette = LocalSportsPalette.current
    SportsCard(modifier = modifier, contentPadding = 20.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
            Surface(
                onClick = onCtaClick,
                shape = RoundedCornerShape(12.dp),
                color = palette.teamAccent
            ) {
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.onTeamAccent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }
}
