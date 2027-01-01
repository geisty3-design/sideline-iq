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
import com.sidelineiq.app.core.designsystem.BigThumbButton
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.TacticalAmber

@Composable
fun WaveUpdateBottomSheet(
    state: WaveUpdateUiState,
    onDismiss: () -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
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
            Text(
                text = "100-WAVE GITHUB OTA AUTO-UPDATER",
                style = MaterialTheme.typography.titleMedium,
                color = CfbEmerald
            )
            Text(
                text = "Installed: Wave %03d • %s (%s)\nSource: github.com/%s".format(
                    state.installedWave,
                    state.installedWaveTitle,
                    state.installedVersionName,
                    state.githubRepo
                ),
                style = MaterialTheme.typography.labelSmall,
                color = HudMutedText
            )

            // Automatic Wave Update Toggle Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SidelineCard,
                border = BorderStroke(1.dp, SidelineCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Auto-Download New Waves on Launch",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Automatically checks GitHub Releases & pre-stages new Wave APKs while preserving all CFB 27 & Madden 27 Room data.",
                            style = MaterialTheme.typography.labelSmall,
                            color = HudMutedText
                        )
                    }
                    Switch(
                        checked = state.autoUpdateEnabled,
                        onCheckedChange = onToggleAutoUpdate
                    )
                }
            }

            // Live OTA Status & Changelog Card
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
                            text = rel.changelog.take(700),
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
                        subLabel = "In-place Android 18 upgrade • Keeps Room DB intact",
                        onClick = onInstallReadyApk,
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = CfbEmerald,
                        contentColor = Color.Black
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
                        contentColor = Color.Black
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
        }
    }
}
