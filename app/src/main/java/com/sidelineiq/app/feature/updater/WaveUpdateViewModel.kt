package com.sidelineiq.app.feature.updater

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sidelineiq.app.BuildConfig
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.updater.WaveOtaUpdateManager
import com.sidelineiq.app.data.updater.WaveReleaseInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class OtaStage {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    UPDATE_AVAILABLE,
    DOWNLOADING,
    READY_TO_INSTALL,
    ERROR
}

@Immutable
data class WaveUpdateUiState(
    val installedWave: Int = BuildConfig.CURRENT_WAVE,
    val installedMajorUpgrade: Int = BuildConfig.MAJOR_UPGRADE,
    val installedWaveTitle: String = BuildConfig.WAVE_TITLE,
    val installedVersionName: String = BuildConfig.VERSION_NAME,
    val githubRepo: String = BuildConfig.GITHUB_REPO,
    val autoUpdateEnabled: Boolean = true,
    val stage: OtaStage = OtaStage.IDLE,
    val latestRelease: WaveReleaseInfo? = null,
    val downloadProgressPct: Int = 0,
    val stagedApkFile: File? = null,
    val canInstallUnknownApps: Boolean = true,
    val statusMessage: String = "Wave %03d Active • Auto-OTA Enabled".format(BuildConfig.CURRENT_WAVE)
)

class WaveUpdateViewModel(
    private val prefsRepo: CoachPreferencesRepository,
    private val updateManager: WaveOtaUpdateManager
) : ViewModel() {

    private val stageFlow = MutableStateFlow(OtaStage.IDLE)
    private val releaseFlow = MutableStateFlow<WaveReleaseInfo?>(null)
    private val progressFlow = MutableStateFlow(0)
    private val apkFileFlow = MutableStateFlow<File?>(null)
    private val msgFlow = MutableStateFlow(
        "Installed: Wave %03d (%s)".format(BuildConfig.CURRENT_WAVE, BuildConfig.WAVE_TITLE)
    )

    val uiState: StateFlow<WaveUpdateUiState> = combine(
        prefsRepo.autoWaveOtaEnabledFlow,
        stageFlow,
        releaseFlow,
        progressFlow,
        combine(apkFileFlow, msgFlow) { file, msg -> file to msg }
    ) { autoEnabled, stage, release, pct, (apkFile, msg) ->
        WaveUpdateUiState(
            autoUpdateEnabled = autoEnabled,
            stage = stage,
            latestRelease = release,
            downloadProgressPct = pct,
            stagedApkFile = apkFile,
            canInstallUnknownApps = updateManager.canInstallPackages(),
            statusMessage = msg
        )
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = WaveUpdateUiState()
        )

    init {
        viewModelScope.launch {
            if (prefsRepo.autoWaveOtaEnabledFlow.first()) {
                checkForWaveUpdate(autoDownloadIfNewer = true)
            }
        }
    }

    fun setAutoUpdateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoWaveOtaEnabled(enabled)
            if (enabled) {
                checkForWaveUpdate(autoDownloadIfNewer = true)
            }
        }
    }

    fun checkForWaveUpdate(autoDownloadIfNewer: Boolean = false) {
        if (stageFlow.value == OtaStage.CHECKING || stageFlow.value == OtaStage.DOWNLOADING) return
        stageFlow.value = OtaStage.CHECKING
        msgFlow.value = "Checking GitHub (${BuildConfig.GITHUB_REPO}) for newer Wave builds..."

        viewModelScope.launch {
            updateManager.checkLatestRelease().fold(
                onSuccess = { info ->
                    releaseFlow.value = info
                    if (info.isNewerThanInstalled) {
                        stageFlow.value = OtaStage.UPDATE_AVAILABLE
                        val majorTag = if (info.isMajorUpgrade) " [MAJOR UPGRADE #${info.remoteWaveNumber / 5}]" else ""
                        msgFlow.value = "Wave %03d$majorTag available on GitHub!".format(info.remoteWaveNumber)
                        if (autoDownloadIfNewer) {
                            downloadAndStageUpdate(autoPromptInstall = false)
                        }
                    } else {
                        stageFlow.value = OtaStage.UP_TO_DATE
                        msgFlow.value = "Up to date on Wave %03d (${info.tagName}).".format(BuildConfig.CURRENT_WAVE)
                    }
                },
                onFailure = { err ->
                    stageFlow.value = OtaStage.ERROR
                    msgFlow.value = "OTA check standby: ${err.message ?: "No release published yet"}"
                }
            )
        }
    }

    fun downloadAndStageUpdate(autoPromptInstall: Boolean = true) {
        val release = releaseFlow.value ?: return
        if (stageFlow.value == OtaStage.DOWNLOADING) return

        stageFlow.value = OtaStage.DOWNLOADING
        progressFlow.value = 0
        msgFlow.value = "Downloading Wave %03d APK...".format(release.remoteWaveNumber)

        viewModelScope.launch {
            updateManager.downloadWaveApk(release) { pct ->
                progressFlow.value = pct
            }.fold(
                onSuccess = { apk ->
                    apkFileFlow.value = apk
                    stageFlow.value = OtaStage.READY_TO_INSTALL
                    msgFlow.value = "Wave %03d staged (${apk.length() / 1024} KB) — Tap Install to upgrade!".format(
                        release.remoteWaveNumber
                    )
                    if (autoPromptInstall) {
                        updateManager.launchApkInstaller(apk)
                    }
                },
                onFailure = { err ->
                    stageFlow.value = OtaStage.ERROR
                    msgFlow.value = "APK download failed: ${err.message}"
                }
            )
        }
    }

    fun triggerInstallStagedApk() {
        val apk = apkFileFlow.value ?: return
        updateManager.launchApkInstaller(apk)
    }

    fun openInstallPermissionSettings() {
        updateManager.launchUnknownSourcesSettings()
    }

    companion object {
        fun factory(
            prefsRepo: CoachPreferencesRepository,
            updateManager: WaveOtaUpdateManager
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return WaveUpdateViewModel(prefsRepo, updateManager) as T
            }
        }
    }
}
