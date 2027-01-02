package com.sidelineiq.app.feature.updater

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.DynastySegmentedPills
import com.sidelineiq.app.core.designsystem.LocalSportsPalette
import com.sidelineiq.app.core.designsystem.SportsCard

/**
 * Clean Consumer Settings, Appearance, Backup & App Updates Bottom Sheet
 * (zero developer diagnostic toggles or hardware jargon).
 */
@Composable
fun WaveUpdateBottomSheet(
    state: WaveUpdateUiState,
    isLightTheme: Boolean,
    backupStatusBanner: String?,
    onDismiss: () -> Unit,
    onSelectLightTheme: (Boolean) -> Unit,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onExportJsonBackup: () -> Unit,
    onRestoreJsonBackup: () -> Unit,
    onWipeAllLocalData: () -> Unit,
    onCheckNow: () -> Unit,
    onDownloadAndInstall: () -> Unit,
    onInstallReadyApk: () -> Unit,
    onOpenPermissionSettings: () -> Unit
) {
    val palette = LocalSportsPalette.current
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings & App Updates",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                TextButton(onClick = onDismiss) {
                    Text("Done", color = palette.teamAccent, fontWeight = FontWeight.Bold)
                }
            }

            // 1. Appearance (Clean Light vs Midnight Dark)
            SportsCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    DynastySegmentedPills(
                        options = listOf("Clean Light", "Midnight Dark"),
                        selectedIndex = if (isLightTheme) 0 else 1,
                        onSelect = { idx -> onSelectLightTheme(idx == 0) }
                    )
                }
            }

            // 2. App Updates
            SportsCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "App Updates",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Version ${state.installedVersionName.substringBefore("-")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Switch(
                            checked = state.autoUpdateEnabled,
                            onCheckedChange = onToggleAutoUpdate
                        )
                    }

                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = when (state.stage) {
                            OtaStage.READY_TO_INSTALL, OtaStage.UPDATE_AVAILABLE -> palette.winGreen
                            OtaStage.ERROR -> palette.lossRed
                            else -> palette.textSecondary
                        }
                    )

                    if (state.stage == OtaStage.DOWNLOADING) {
                        LinearProgressIndicator(
                            progress = { (state.downloadProgressPct / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                            color = palette.teamAccent
                        )
                    }

                    if (!state.canInstallUnknownApps) {
                        OutlinedButton(
                            onClick = onOpenPermissionSettings,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.hairline)
                        ) {
                            Text("Allow In-App Updates in Android Settings", color = palette.textPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        when (state.stage) {
                            OtaStage.READY_TO_INSTALL -> {
                                Button(
                                    onClick = onInstallReadyApk,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.winGreen,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Install Update Now", fontWeight = FontWeight.Bold)
                                }
                            }
                            OtaStage.UPDATE_AVAILABLE -> {
                                Button(
                                    onClick = onDownloadAndInstall,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 46.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.teamAccent,
                                        contentColor = palette.onTeamAccent
                                    )
                                ) {
                                    Text("Download & Install Update", fontWeight = FontWeight.Bold)
                                }
                            }
                            else -> {
                                OutlinedButton(
                                    onClick = onCheckNow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, palette.hairline)
                                ) {
                                    Text("Check for Update", color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Backup & Data
            SportsCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Data & Backups",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Saves all dynasties, rosters, schedules, spreadsheets, and uploaded photos in one backup file.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    backupStatusBanner?.let { msg ->
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = palette.teamAccent)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onExportJsonBackup,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.hairline)
                        ) {
                            Text("Export Backup", color = palette.textPrimary)
                        }
                        OutlinedButton(
                            onClick = onRestoreJsonBackup,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.hairline)
                        ) {
                            Text("Restore Backup", color = palette.textPrimary)
                        }
                    }
                    HorizontalDivider(color = palette.hairline)
                    if (!confirmReset) {
                        TextButton(
                            onClick = { confirmReset = true },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Reset All Local Data...", color = palette.lossRed)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Erase all saves & rosters?", style = MaterialTheme.typography.bodySmall, color = palette.lossRed)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { confirmReset = false }) {
                                    Text("Cancel", color = palette.textSecondary)
                                }
                                Button(
                                    onClick = {
                                        confirmReset = false
                                        onWipeAllLocalData()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.lossRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Erase", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
