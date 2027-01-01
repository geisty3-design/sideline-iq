package com.sidelineiq.app.feature.updater

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.AlertCrimson
import com.sidelineiq.app.core.designsystem.BigThumbButton
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineHapticCue
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.memory.BitmapLifecycleGuard

@Composable
fun WaveUpdateBottomSheet(
    state: WaveUpdateUiState,
    leftHandedGrip: Boolean,
    rapidSnap64Dp: Boolean,
    autoTheaterDimming: Boolean,
    ltpoAdaptive120Hz: Boolean,
    ltpoModeBadge: String,
    memoryHealth: BitmapLifecycleGuard.MemoryHealthSnapshot,
    backupStatusBanner: String?,
    onDismiss: () -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onToggleLeftHandedGrip: (Boolean) -> Unit,
    onToggleRapidSnap64Dp: (Boolean) -> Unit,
    onToggleAutoTheaterDimming: (Boolean) -> Unit,
    onToggleLtpoAdaptive120Hz: (Boolean) -> Unit,
    onRunMultitaskingCertification: () -> Unit,
    onExportJsonBackup: () -> Unit,
    onRestoreJsonBackup: () -> Unit,
    onWipeAllLocalData: () -> Unit,
    onCheckNow: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onInstallReadyApk: () -> Unit,
    onOpenPermissionSettings: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OledTrueBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val majorLabel = if (state.installedMajorUpgrade > 0) {
                " • MAJOR UPGRADE #%02d".format(state.installedMajorUpgrade)
            } else ""
            Text(
                text = "100-WAVE OTA & ANDROID 18 ENGINE$majorLabel",
                style = MaterialTheme.typography.titleMedium,
                color = CfbEmerald
            )
            Text(
                text = "Installed: Wave %03d • %s (%s)\nLTPO Display: %s • Source: github.com/%s".format(
                    state.installedWave,
                    state.installedWaveTitle,
                    state.installedVersionName,
                    ltpoModeBadge,
                    state.githubRepo
                ),
                style = MaterialTheme.typography.labelSmall,
                color = HudMutedText
            )

            // [W005.4] Pixel 10 Pro XL LTPO 10Hz Idle / 120Hz Active Thumb Contact Pacing
            SettingSwitchCard(
                title = "LTPO 10Hz Idle / 120Hz Thumb Pacing [W005.4]",
                subtitle = "Drops idle Top 40% HUD to 10Hz between snaps and ramps to 120Hz on thumb contact ($ltpoModeBadge).",
                checked = ltpoAdaptive120Hz,
                onCheckedChange = onToggleLtpoAdaptive120Hz
            )
            SettingSwitchCard(
                title = "Left-Handed Controller Grip Mirror [W001.1]",
                subtitle = "Mirrors bottom thumb bar & primary buttons toward your left thumb arc.",
                checked = leftHandedGrip,
                onCheckedChange = onToggleLeftHandedGrip
            )
            SettingSwitchCard(
                title = "Rapid-Snap 64dp+ Touch Pads [W001.3]",
                subtitle = "Enlarges bottom action buttons to 66dp height for blind no-huddle taps.",
                checked = rapidSnap64Dp,
                onCheckedChange = onToggleRapidSnap64Dp
            )
            SettingSwitchCard(
                title = "Ambient Theater OLED Dimming [W001.5]",
                subtitle = "Uses Pixel 10 Pro XL light sensor (<18 lux) to soften glare in dark rooms.",
                checked = autoTheaterDimming,
                onCheckedChange = onToggleAutoTheaterDimming
            )
            SettingSwitchCard(
                title = "Auto-Download New Waves on Launch",
                subtitle = "Automatically stages new GitHub Wave APKs while keeping your custom Room DB intact.",
                checked = state.autoUpdateEnabled,
                onCheckedChange = onToggleAutoUpdate
            )

            // [W005.7] Android 18 <14 MB 4-App Multitasking Soft-Memory Certification Card
            val cert = memoryHealth.latestCertification
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SidelineCard,
                border = BorderStroke(1.2.dp, if (cert.certifiedUnder14Mb) CfbEmerald else AlertCrimson),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = cert.badgeSummary,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (cert.certifiedUnder14Mb) CfbEmerald else AlertCrimson
                    )
                    Text(
                        text = "Active Bitmaps: ${memoryHealth.activeBitmaps} • Recycled Frames: ${memoryHealth.totalFramesRecycled} • Trim Cycles: ${memoryHealth.trimEventsHandled}",
                        style = MaterialTheme.typography.labelSmall,
                        color = HudMutedText
                    )
                    BigThumbButton(
                        text = "Verify 4-App <14 MB Soft Budget [W005.7]",
                        subLabel = "Simulates Android 18 background trim & certifies 0 cold reloads",
                        onClick = onRunMultitaskingCertification,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = OledTrueBlack,
                        contentColor = CfbEmerald
                    )
                }
            }

            val accent = when (state.stage) {
                OtaStage.READY_TO_INSTALL, OtaStage.UPDATE_AVAILABLE -> TacticalAmber
                OtaStage.UP_TO_DATE -> CfbEmerald
                else -> MaddenElectricBlue
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SidelineCard,
                border = BorderStroke(1.5.dp, accent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )

                    if (state.stage == OtaStage.DOWNLOADING) {
                        LinearProgressIndicator(
                            progress = { state.downloadProgressPct / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = TacticalAmber
                        )
                        Text(
                            text = "${state.downloadProgressPct}% downloaded",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudMutedText
                        )
                    }

                    state.latestRelease?.let { rel ->
                        Text(
                            text = "${rel.title} (${rel.tagName})",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Text(
                            text = rel.changelog.take(850),
                            style = MaterialTheme.typography.labelSmall,
                            color = HudMutedText
                        )
                    }
                }
            }

            if (!state.canInstallUnknownApps) {
                BigThumbButton(
                    text = "Allow Sideline IQ Self-Updates (1-Time)",
                    subLabel = "Opens Android 18 Install Unknown Apps permission",
                    onClick = onOpenPermissionSettings,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = TacticalAmber,
                    contentColor = Color.Black
                )
            }

            when (state.stage) {
                OtaStage.READY_TO_INSTALL -> {
                    BigThumbButton(
                        text = "Install Staged Wave %03d Update Now".format(
                            state.latestRelease?.remoteWaveNumber ?: state.installedWave
                        ),
                        subLabel = "In-place Android 18 upgrade • Keeps your custom DB intact",
                        onClick = onInstallReadyApk,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = CfbEmerald,
                        contentColor = Color.Black,
                        hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                    )
                }

                OtaStage.UPDATE_AVAILABLE -> {
                    BigThumbButton(
                        text = "Download & Install Wave %03d".format(
                            state.latestRelease?.remoteWaveNumber ?: (state.installedWave + 1)
                        ),
                        subLabel = "Streams directly from GitHub Releases",
                        onClick = onDownloadAndInstall,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = TacticalAmber,
                        contentColor = Color.Black,
                        hapticCue = SidelineHapticCue.PLAY_WORKED_CLICK
                    )
                }

                else -> Unit
            }

            BigThumbButton(
                text = "Check GitHub for Next Wave Now",
                subLabel = "Queries latest release on ${state.githubRepo}",
                onClick = onCheckNow,
                modifier = Modifier.fillMaxWidth(),
                containerColor = SidelineCard,
                contentColor = Color.White
            )

            backupStatusBanner?.let { banner ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SidelineCard,
                    border = BorderStroke(1.dp, CfbEmerald),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.labelLarge,
                        color = CfbEmerald,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BigThumbButton(
                    text = "Export JSON Backup",
                    subLabel = "All 11 Room tables [W004.7]",
                    onClick = onExportJsonBackup,
                    modifier = Modifier.weight(1f),
                    containerColor = MaddenElectricBlue,
                    contentColor = Color.Black
                )
                BigThumbButton(
                    text = "Restore JSON",
                    subLabel = "Import backup file",
                    onClick = onRestoreJsonBackup,
                    modifier = Modifier.weight(1f),
                    containerColor = SidelineCard,
                    contentColor = TacticalAmber
                )
            }

            BigThumbButton(
                text = "Wipe All Local Data (Clean Slate)",
                subLabel = "Clears all programs, sessions, recruits, and contracts",
                onClick = onWipeAllLocalData,
                modifier = Modifier.fillMaxWidth(),
                containerColor = AlertCrimson.copy(alpha = 0.22f),
                contentColor = AlertCrimson,
                hapticCue = SidelineHapticCue.PLAY_BURNED_THUD
            )
        }
    }
}

@Composable
private fun SettingSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SidelineCard,
        border = BorderStroke(1.dp, SidelineCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = HudMutedText
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}
