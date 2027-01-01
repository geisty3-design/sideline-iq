package com.sidelineiq.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sidelineiq.app.core.designsystem.BottomNavSection
import com.sidelineiq.app.core.designsystem.SidelineIqTheme
import com.sidelineiq.app.core.designsystem.ThumbZoneScaffold
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.navigation.CfbDynastyHubRoute
import com.sidelineiq.app.core.navigation.GameDayRoute
import com.sidelineiq.app.core.navigation.MaddenFranchiseHubRoute
import com.sidelineiq.app.feature.cfb27.CfbDynastyBottomThumbDeck
import com.sidelineiq.app.feature.cfb27.CfbDynastyTopReadOnlyHud
import com.sidelineiq.app.feature.cfb27.CfbDynastyViewModel
import com.sidelineiq.app.feature.gameday.GameDayBottomThumbDeck
import com.sidelineiq.app.feature.gameday.GameDayTopReadOnlyHud
import com.sidelineiq.app.feature.gameday.GameDayViewModel
import com.sidelineiq.app.feature.madden27.MaddenFranchiseBottomThumbDeck
import com.sidelineiq.app.feature.madden27.MaddenFranchiseTopReadOnlyHud
import com.sidelineiq.app.feature.madden27.MaddenFranchiseViewModel
import com.sidelineiq.app.feature.tvocr.TvOcrBottomSheet
import com.sidelineiq.app.feature.tvocr.TvOcrViewModel
import com.sidelineiq.app.feature.updater.OtaStage
import com.sidelineiq.app.feature.updater.WaveUpdateBottomSheet
import com.sidelineiq.app.feature.updater.WaveUpdateViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        val container = (application as SidelineIqApplication).container

        setContent {
            SidelineIqRootApp(container = container)
        }
    }
}

@Composable
fun SidelineIqRootApp(container: SidelineAppContainer) {
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val activeGame by container.prefsRepository.activeGameFlow.collectAsStateWithLifecycle(
        initialValue = GameTitle.CFB_27
    )

    val gameDayVm: GameDayViewModel = viewModel(
        factory = GameDayViewModel.factory(container.prefsRepository, container.gameDayRepository)
    )
    val cfbVm: CfbDynastyViewModel = viewModel(
        factory = CfbDynastyViewModel.factory(container.dynastyRepository)
    )
    val maddenVm: MaddenFranchiseViewModel = viewModel(
        factory = MaddenFranchiseViewModel.factory(container.franchiseRepository)
    )
    val ocrVm: TvOcrViewModel = viewModel(
        factory = TvOcrViewModel.factory(
            prefsRepo = container.prefsRepository,
            gameDayDao = container.database.gameDayDao(),
            gameDayRepo = container.gameDayRepository,
            dynastyRepo = container.dynastyRepository,
            franchiseRepo = container.franchiseRepository,
            syncAuditDao = container.database.syncAuditDao()
        )
    )
    val waveUpdaterVm: WaveUpdateViewModel = viewModel(
        factory = WaveUpdateViewModel.factory(container.prefsRepository, container.waveOtaUpdateManager)
    )

    val gameDayState by gameDayVm.uiState.collectAsStateWithLifecycle()
    val cfbState by cfbVm.uiState.collectAsStateWithLifecycle()
    val maddenState by maddenVm.uiState.collectAsStateWithLifecycle()
    val ocrState by ocrVm.uiState.collectAsStateWithLifecycle()
    val waveState by waveUpdaterVm.uiState.collectAsStateWithLifecycle()

    var showTvOcrSheet by rememberSaveable { mutableStateOf(false) }
    var showWaveUpdaterSheet by rememberSaveable { mutableStateOf(false) }
    var hasAutoPromptedThisSession by rememberSaveable { mutableStateOf(false) }

    // Automatically present 1-tap Install sheet when a new GitHub Wave APK finishes background staging
    LaunchedEffect(waveState.stage) {
        if (waveState.stage == OtaStage.READY_TO_INSTALL && !hasAutoPromptedThisSession) {
            hasAutoPromptedThisSession = true
            showWaveUpdaterSheet = true
        }
    }

    val hasUpdateReady = waveState.stage == OtaStage.READY_TO_INSTALL ||
        waveState.stage == OtaStage.UPDATE_AVAILABLE
    val wavePillText = if (hasUpdateReady) {
        "W%03d↑".format(waveState.latestRelease?.remoteWaveNumber ?: (waveState.installedWave + 1))
    } else {
        "W%03d".format(waveState.installedWave)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = backStackEntry?.destination?.route.orEmpty()
    val activeSection = if (currentRouteName.contains("GameDayRoute") || currentRouteName.isEmpty()) {
        BottomNavSection.GAME_DAY
    } else {
        BottomNavSection.PROGRAM_OFFICE
    }

    LaunchedEffect(activeGame) {
        if (activeSection == BottomNavSection.PROGRAM_OFFICE) {
            if (activeGame == GameTitle.CFB_27) {
                navController.navigate(CfbDynastyHubRoute) {
                    popUpTo<GameDayRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            } else {
                navController.navigate(MaddenFranchiseHubRoute) {
                    popUpTo<GameDayRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    SidelineIqTheme(activeGame = activeGame) {
        NavHost(
            navController = navController,
            startDestination = GameDayRoute
        ) {
            composable<GameDayRoute> {
                ThumbZoneScaffold(
                    activeGame = activeGame,
                    activeSection = BottomNavSection.GAME_DAY,
                    onToggleGame = { nextGame -> scope.launch { container.prefsRepository.setActiveGame(nextGame) } },
                    onSelectSection = { section ->
                        if (section == BottomNavSection.PROGRAM_OFFICE) {
                            if (activeGame == GameTitle.CFB_27) {
                                navController.navigate(CfbDynastyHubRoute) { launchSingleTop = true }
                            } else {
                                navController.navigate(MaddenFranchiseHubRoute) { launchSingleTop = true }
                            }
                        }
                    },
                    onOpenTvOcr = { showTvOcrSheet = true },
                    waveBadgeLabel = wavePillText,
                    hasWaveUpdateReady = hasUpdateReady,
                    onOpenWaveUpdater = { showWaveUpdaterSheet = true },
                    topReadOnlyHud = { GameDayTopReadOnlyHud(state = gameDayState) },
                    bottomThumbDeck = {
                        GameDayBottomThumbDeck(
                            state = gameDayState,
                            onSelectTab = gameDayVm::selectTab,
                            onStepDistance = gameDayVm::stepYardsToGain,
                            onStepYardLine = gameDayVm::stepFieldPosition,
                            onCycleDown = gameDayVm::cycleDown,
                            onCycleHash = gameDayVm::cycleHash,
                            onStepScore = gameDayVm::stepScore,
                            onStepClock = gameDayVm::stepClockSeconds,
                            onStepOppTimeouts = gameDayVm::stepOppTimeouts,
                            onSelectShell = gameDayVm::selectShell,
                            onQuickLogPlay = gameDayVm::quickLogPlay,
                            onToggleChecklist = gameDayVm::toggleChecklistFlag
                        )
                    }
                )
            }

            composable<CfbDynastyHubRoute> {
                ThumbZoneScaffold(
                    activeGame = activeGame,
                    activeSection = BottomNavSection.PROGRAM_OFFICE,
                    onToggleGame = { nextGame -> scope.launch { container.prefsRepository.setActiveGame(nextGame) } },
                    onSelectSection = { section ->
                        if (section == BottomNavSection.GAME_DAY) {
                            navController.navigate(GameDayRoute) {
                                popUpTo(GameDayRoute) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                    onOpenTvOcr = { showTvOcrSheet = true },
                    waveBadgeLabel = wavePillText,
                    hasWaveUpdateReady = hasUpdateReady,
                    onOpenWaveUpdater = { showWaveUpdaterSheet = true },
                    topReadOnlyHud = { CfbDynastyTopReadOnlyHud(state = cfbState) },
                    bottomThumbDeck = {
                        CfbDynastyBottomThumbDeck(
                            state = cfbState,
                            onSelectTab = cfbVm::selectTab,
                            onSelectStageFilter = cfbVm::selectStageFilter,
                            onStepBudgetBucket = cfbVm::stepBudgetBucket,
                            onStepNilOffer = cfbVm::stepNilOffer,
                            onStepRecruitStage = cfbVm::stepRecruitStage,
                            onStepRecruitHours = cfbVm::stepRecruitHours,
                            onToggleMaddenTag = cfbVm::toggleMaddenDraftTag
                        )
                    }
                )
            }

            composable<MaddenFranchiseHubRoute> {
                ThumbZoneScaffold(
                    activeGame = activeGame,
                    activeSection = BottomNavSection.PROGRAM_OFFICE,
                    onToggleGame = { nextGame -> scope.launch { container.prefsRepository.setActiveGame(nextGame) } },
                    onSelectSection = { section ->
                        if (section == BottomNavSection.GAME_DAY) {
                            navController.navigate(GameDayRoute) {
                                popUpTo(GameDayRoute) { inclusive = false }
                                launchSingleTop = true
                            }
                        }
                    },
                    onOpenTvOcr = { showTvOcrSheet = true },
                    waveBadgeLabel = wavePillText,
                    hasWaveUpdateReady = hasUpdateReady,
                    onOpenWaveUpdater = { showWaveUpdaterSheet = true },
                    topReadOnlyHud = { MaddenFranchiseTopReadOnlyHud(state = maddenState) },
                    bottomThumbDeck = {
                        MaddenFranchiseBottomThumbDeck(
                            state = maddenState,
                            onSelectTab = maddenVm::selectTab,
                            onSelectCapMove = maddenVm::selectCapMove,
                            onImportCfbStorylines = maddenVm::importGraduatingCfbStorylines,
                            onPullLiveWebhook = maddenVm::triggerLiveWebhookSync,
                            onSimulateWebhookPayload = maddenVm::simulateSampleCompanionWebhookPayload
                        )
                    }
                )
            }
        }

        if (showTvOcrSheet) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            TvOcrBottomSheet(
                state = ocrState,
                onDismiss = { showTvOcrSheet = false },
                onSelectTarget = ocrVm::selectTarget,
                onSelectZoom = ocrVm::setOpticalZoom,
                onImageCaptured = ocrVm::processCameraXCapture,
                onPhotoPicked = { uri -> ocrVm.processPhotoPickerUri(ctx, uri) },
                onStepRowMetric = ocrVm::stepStagedRowMetric,
                onCommitStagedRows = {
                    ocrVm.commitStagedRowsToRoom { showTvOcrSheet = false }
                }
            )
        }

        if (showWaveUpdaterSheet) {
            WaveUpdateBottomSheet(
                state = waveState,
                onDismiss = { showWaveUpdaterSheet = false },
                onToggleAutoUpdate = waveUpdaterVm::setAutoUpdateEnabled,
                onCheckNow = { waveUpdaterVm.checkForWaveUpdate(autoDownloadIfNewer = false) },
                onDownloadAndInstall = { waveUpdaterVm.downloadAndStageUpdate(autoPromptInstall = true) },
                onInstallReadyApk = waveUpdaterVm::triggerInstallStagedApk,
                onOpenPermissionSettings = waveUpdaterVm::openInstallPermissionSettings
            )
        }
    }
}
