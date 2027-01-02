package com.sidelineiq.app

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sidelineiq.app.core.designsystem.DynastyAppScaffold
import com.sidelineiq.app.core.designsystem.DynastyNavTab
import com.sidelineiq.app.core.designsystem.SidelineErgonomicsConfig
import com.sidelineiq.app.core.designsystem.SidelineIqTheme
import com.sidelineiq.app.core.designsystem.rememberIsTheaterDarkRoom
import com.sidelineiq.app.core.designsystem.rememberLtpoFramePacingController
import com.sidelineiq.app.core.memory.BitmapLifecycleGuard
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.navigation.CareerVaultRoute
import com.sidelineiq.app.core.navigation.DashboardHomeRoute
import com.sidelineiq.app.core.navigation.GamesAndCoachRoute
import com.sidelineiq.app.core.navigation.ScoutingHubRoute
import com.sidelineiq.app.core.navigation.TeamRosterRoute
import com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager
import com.sidelineiq.app.feature.career.CareerVaultFullScreen
import com.sidelineiq.app.feature.career.CareerVaultViewModel
import com.sidelineiq.app.feature.cfb27.CfbDynastyViewModel
import com.sidelineiq.app.feature.gameday.GameDayViewModel
import com.sidelineiq.app.feature.gameday.GamesAndCoachScreen
import com.sidelineiq.app.feature.gameday.LiveCoachPullUpBottomSheet
import com.sidelineiq.app.feature.home.DashboardHomeScreen
import com.sidelineiq.app.feature.madden27.MaddenFranchiseViewModel
import com.sidelineiq.app.feature.roster.TeamRosterHubScreen
import com.sidelineiq.app.feature.scouting.ScoutingAndTradesScreen
import com.sidelineiq.app.feature.tvocr.TvOcrBottomSheet
import com.sidelineiq.app.feature.tvocr.TvOcrViewModel
import com.sidelineiq.app.feature.updater.OtaStage
import com.sidelineiq.app.feature.updater.WaveUpdateBottomSheet
import com.sidelineiq.app.feature.updater.WaveUpdateViewModel
import kotlinx.coroutines.Dispatchers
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
            SidelineIqRootApp(
                container = container,
                onReportFullyDrawnReady = {
                    runCatching { reportFullyDrawn() }
                }
            )
        }
    }
}

@Composable
fun SidelineIqRootApp(
    container: SidelineAppContainer,
    onReportFullyDrawnReady: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()

    val isDbPreWarmed by container.isDatabasePreWarmed.collectAsStateWithLifecycle()
    var hasReportedFullyDrawn by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(isDbPreWarmed) {
        if (isDbPreWarmed && !hasReportedFullyDrawn) {
            hasReportedFullyDrawn = true
            onReportFullyDrawnReady()
        }
    }

    val activeGame by container.prefsRepository.activeGameFlow.collectAsStateWithLifecycle(
        initialValue = GameTitle.CFB_27
    )
    val leftHandedGrip by container.prefsRepository.leftHandedGripFlow.collectAsStateWithLifecycle(
        initialValue = false
    )
    val rapidSnap64Dp by container.prefsRepository.rapidSnap64DpModeFlow.collectAsStateWithLifecycle(
        initialValue = false
    )
    val autoTheaterDimming by container.prefsRepository.autoTheaterDimmingFlow.collectAsStateWithLifecycle(
        initialValue = true
    )
    val ltpoAdaptive120Hz by container.prefsRepository.ltpoAdaptive120HzFlow.collectAsStateWithLifecycle(
        initialValue = true
    )
    val isTheaterDarkRoom by rememberIsTheaterDarkRoom(enabled = autoTheaterDimming)
    val memoryHealth by BitmapLifecycleGuard.health.collectAsStateWithLifecycle()

    val gameDayVm: GameDayViewModel = viewModel(
        factory = GameDayViewModel.factory(
            prefsRepo = container.prefsRepository,
            gameDayRepo = container.gameDayRepository,
            careerVaultRepo = container.careerVaultRepository
        )
    )
    val cfbVm: CfbDynastyViewModel = viewModel(
        factory = CfbDynastyViewModel.factory(container.prefsRepository, container.dynastyRepository)
    )
    val maddenVm: MaddenFranchiseViewModel = viewModel(
        factory = MaddenFranchiseViewModel.factory(container.prefsRepository, container.franchiseRepository)
    )
    val careerVm: CareerVaultViewModel = viewModel(
        factory = CareerVaultViewModel.factory(
            prefsRepo = container.prefsRepository,
            careerRepo = container.careerVaultRepository,
            gameDayRepo = container.gameDayRepository
        )
    )
    val ocrVm: TvOcrViewModel = viewModel(
        factory = TvOcrViewModel.factory(
            prefsRepo = container.prefsRepository,
            gameDayDao = container.database.gameDayDao(),
            gameDayRepo = container.gameDayRepository,
            dynastyRepo = container.dynastyRepository,
            franchiseRepo = container.franchiseRepository,
            careerRepo = container.careerVaultRepository,
            syncAuditDao = container.database.syncAuditDao()
        )
    )
    val waveUpdaterVm: WaveUpdateViewModel = viewModel(
        factory = WaveUpdateViewModel.factory(container.prefsRepository, container.waveOtaUpdateManager)
    )

    val gameDayState by gameDayVm.uiState.collectAsStateWithLifecycle()
    val cfbState by cfbVm.uiState.collectAsStateWithLifecycle()
    val maddenState by maddenVm.uiState.collectAsStateWithLifecycle()
    val careerState by careerVm.uiState.collectAsStateWithLifecycle()
    val ocrState by ocrVm.uiState.collectAsStateWithLifecycle()
    val waveState by waveUpdaterVm.uiState.collectAsStateWithLifecycle()

    val victoryPulseActive = gameDayState.clockBurnPlan?.canKneelOutImmediately == true
    val (ltpoTelemetry, notifyThumbTouch) = rememberLtpoFramePacingController(
        adaptiveEnabled = ltpoAdaptive120Hz,
        hasContinuousAlertPulse = victoryPulseActive
    )

    var showTvOcrSheet by rememberSaveable { mutableStateOf(false) }
    var showWaveUpdaterSheet by rememberSaveable { mutableStateOf(false) }
    var showLiveCoachSheet by rememberSaveable { mutableStateOf(false) }
    var hasAutoPromptedThisSession by rememberSaveable { mutableStateOf(false) }
    var backupStatusBanner by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCsvImportSheetName by rememberSaveable { mutableStateOf("Imported CSV Sheet") }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        if (uri != null) {
            scope.launch {
                container.backupManager.exportToDocumentUri(uri)
                    .onSuccess { count ->
                        backupStatusBanner = "Exported full JSON backup ($count total records)."
                    }
                    .onFailure { err ->
                        backupStatusBanner = "Backup export failed: ${err.message}"
                    }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        if (uri != null) {
            scope.launch {
                container.backupManager.restoreFromDocumentUri(uri)
                    .onSuccess { count ->
                        backupStatusBanner = "Restored full JSON backup ($count records loaded)."
                    }
                    .onFailure { err ->
                        backupStatusBanner = "Backup restore failed: ${err.message}"
                    }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        if (uri != null) {
            val csvText = careerVm.buildCurrentCsvText()
            scope.launch {
                container.backupManager.writeRawCsvToDocumentUri(uri, csvText)
                    .onSuccess {
                        careerVm.postBanner("Exported '${careerState.activeGrid.sheetTitle}' (.csv) for Google Sheets / Excel!")
                    }
                    .onFailure { err ->
                        careerVm.postBanner("CSV export failed: ${err.message}")
                    }
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = if (result.resultCode == Activity.RESULT_OK) result.data?.data else null
        if (uri != null) {
            scope.launch {
                container.backupManager.readRawTextFromDocumentUri(uri)
                    .onSuccess { rawCsv ->
                        careerVm.importCsvIntoCustomSheet(pendingCsvImportSheetName, rawCsv)
                    }
                    .onFailure { err ->
                        careerVm.postBanner("CSV import failed: ${err.message}")
                    }
            }
        }
    }

    LaunchedEffect(waveState.stage) {
        if (waveState.stage == OtaStage.READY_TO_INSTALL && !hasAutoPromptedThisSession) {
            hasAutoPromptedThisSession = true
            showWaveUpdaterSheet = true
        }
    }

    val hasUpdateReady = waveState.stage == OtaStage.READY_TO_INSTALL ||
        waveState.stage == OtaStage.UPDATE_AVAILABLE
    val versionPillLabel = "v1.${waveState.installedWave}"

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = backStackEntry?.destination?.route.orEmpty()
    val activeTab = when {
        currentRouteName.contains("TeamRosterRoute") -> DynastyNavTab.ROSTER
        currentRouteName.contains("ScoutingHubRoute") -> DynastyNavTab.SCOUTING
        currentRouteName.contains("GamesAndCoachRoute") -> DynastyNavTab.GAMES
        currentRouteName.contains("CareerVaultRoute") -> DynastyNavTab.VAULT
        else -> DynastyNavTab.HOME
    }

    fun navigateToTab(tab: DynastyNavTab) {
        when (tab) {
            DynastyNavTab.HOME -> {
                navController.navigate(DashboardHomeRoute) {
                    popUpTo<DashboardHomeRoute> { inclusive = false }
                    launchSingleTop = true
                }
            }
            DynastyNavTab.ROSTER -> {
                navController.navigate(TeamRosterRoute) {
                    popUpTo<DashboardHomeRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            DynastyNavTab.SCOUTING -> {
                navController.navigate(ScoutingHubRoute) {
                    popUpTo<DashboardHomeRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            DynastyNavTab.GAMES -> {
                navController.navigate(GamesAndCoachRoute) {
                    popUpTo<DashboardHomeRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            DynastyNavTab.VAULT -> {
                navController.navigate(CareerVaultRoute) {
                    popUpTo<DashboardHomeRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    val ergonomics = SidelineErgonomicsConfig(
        leftHandedGrip = leftHandedGrip,
        rapidSnap64Dp = rapidSnap64Dp,
        theaterDimmed = isTheaterDarkRoom
    )

    SidelineIqTheme(activeGame = activeGame, ergonomics = ergonomics) {
        DynastyAppScaffold(
            activeGame = activeGame,
            activeTab = activeTab,
            onToggleGame = { nextGame -> scope.launch { container.prefsRepository.setActiveGame(nextGame) } },
            onSelectTab = ::navigateToTab,
            onOpenTvOcr = { showTvOcrSheet = true },
            hasWaveUpdateReady = hasUpdateReady,
            installedWaveLabel = versionPillLabel,
            onOpenWaveUpdater = { showWaveUpdaterSheet = true },
            onThumbTouchActivity = notifyThumbTouch
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = DashboardHomeRoute
            ) {
                composable<DashboardHomeRoute> {
                    DashboardHomeScreen(
                        contentPadding = innerPadding,
                        activeGame = activeGame,
                        gameDayState = gameDayState,
                        cfbState = cfbState,
                        maddenState = maddenState,
                        careerState = careerState,
                        onSaveTeamProfile = gameDayVm::saveTeamProfileOnly,
                        onQuickLogGameScore = gameDayVm::quickLogCompletedGame,
                        onOpenLiveCoach = { showLiveCoachSheet = true },
                        onNavigateToTab = ::navigateToTab
                    )
                }

                composable<TeamRosterRoute> {
                    TeamRosterHubScreen(
                        contentPadding = innerPadding,
                        activeGame = activeGame,
                        cfbState = cfbState,
                        maddenState = maddenState,
                        onSaveMaddenBaseCap = maddenVm::saveBaseCapSpace,
                        onAddMaddenContract = maddenVm::addContract,
                        onSelectMaddenCapMove = maddenVm::selectCapMove,
                        onDeleteMaddenContract = maddenVm::deleteContract,
                        onAddCfbNilPlayer = cfbVm::addNilPlayer,
                        onStepCfbNilOffer = cfbVm::stepNilOffer,
                        onDeleteCfbNilPlayer = cfbVm::deleteNilPlayer
                    )
                }

                composable<ScoutingHubRoute> {
                    ScoutingAndTradesScreen(
                        contentPadding = innerPadding,
                        activeGame = activeGame,
                        cfbState = cfbState,
                        maddenState = maddenState,
                        onSelectStageFilter = cfbVm::selectStageFilter,
                        onAddRecruit = cfbVm::addRecruit,
                        onStepRecruitStage = cfbVm::stepRecruitStage,
                        onStepRecruitHours = cfbVm::stepRecruitHours,
                        onToggleMaddenTag = cfbVm::toggleMaddenDraftTag,
                        onDeleteRecruit = cfbVm::deleteRecruit,
                        onSaveDynastyBudget = cfbVm::saveDynastyBudget,
                        onStepBudgetBucket = cfbVm::stepBudgetBucket,
                        onAddDraftProspect = maddenVm::addDraftProspect,
                        onDeleteDraftProspect = maddenVm::deleteDraftProspect,
                        onImportCfbStorylines = maddenVm::importGraduatingCfbStorylines,
                        onSaveWebhookConfig = maddenVm::saveWebhookEndpoint,
                        onPullLiveWebhook = maddenVm::triggerLiveWebhookSync,
                        onImportRawJson = maddenVm::importPastedRawJson
                    )
                }

                composable<GamesAndCoachRoute> {
                    GamesAndCoachScreen(
                        contentPadding = innerPadding,
                        state = gameDayState,
                        onQuickLogCompletedGame = gameDayVm::quickLogCompletedGame,
                        onSaveProgramAndMatchup = gameDayVm::saveProgramAndMatchup,
                        onArchiveCompletedGameAndSyncVault = gameDayVm::archiveCompletedGameAndSyncVault,
                        onStepDistance = gameDayVm::stepYardsToGain,
                        onStepYardLine = gameDayVm::stepFieldPosition,
                        onCycleDown = gameDayVm::cycleDown,
                        onCycleQuarter = gameDayVm::cycleQuarter,
                        onCycleHash = gameDayVm::cycleHash,
                        onStepScore = gameDayVm::stepScore,
                        onStepClock = gameDayVm::stepClockSeconds,
                        onStepMyTimeouts = gameDayVm::stepMyTimeouts,
                        onStepOppTimeouts = gameDayVm::stepOppTimeouts,
                        onStepKickerKpw = gameDayVm::stepKickerKpw,
                        onStepWindMph = gameDayVm::stepStadiumWindMph,
                        onTogglePossession = gameDayVm::togglePossession,
                        onToggleAutoAdvanceSpot = gameDayVm::toggleAutoAdvanceSpot,
                        onStartNextDrive = gameDayVm::startNextDrive,
                        onUndoLastStep = gameDayVm::undoLastSessionStep,
                        onSelectShell = gameDayVm::selectShell,
                        onQuickLogPlay = gameDayVm::quickLogPlay,
                        onDeletePlayLog = gameDayVm::deletePlayLog,
                        onAddPlaybookCounter = gameDayVm::addCustomPlaybookCounter,
                        onToggleStarPlaybookCounter = gameDayVm::toggleStarPlaybookCounter,
                        onDeletePlaybookCounter = gameDayVm::deletePlaybookCounter,
                        onBuildExportedPlaybookJson = gameDayVm::buildExportedPlaybookPackJson,
                        onImportPlaybookPackJson = gameDayVm::importPlaybookPackFromJson
                    )
                }

                composable<CareerVaultRoute> {
                    CareerVaultFullScreen(
                        contentPadding = innerPadding,
                        state = careerState,
                        onSelectTab = careerVm::selectTab,
                        onSelectStatusFilter = careerVm::selectStatusFilter,
                        onSelectStatFilter = careerVm::selectStatFilter,
                        onSelectWorkbookTab = careerVm::selectWorkbookTab,
                        onSelectCustomSheetName = careerVm::selectCustomSheetName,
                        onSaveCampaign = careerVm::saveCampaign,
                        onUpdateCampaignCoverPhoto = careerVm::updateCampaignCoverPhoto,
                        onUpdatePlayerStatPhoto = careerVm::updatePlayerStatPhoto,
                        onActivateCampaignOnSideline = careerVm::activateCampaignOnSideline,
                        onDeleteCampaign = careerVm::deleteCampaign,
                        onSaveSeasonRecord = careerVm::saveSeasonRecord,
                        onDeleteSeasonRecord = careerVm::deleteSeasonRecord,
                        onSavePlayerStatLine = careerVm::savePlayerStatLine,
                        onQuickBumpStat = careerVm::quickBumpPlayerStat,
                        onDeletePlayerStatLine = careerVm::deletePlayerStatLine,
                        onSaveCustomSheetRow = careerVm::saveCustomSpreadsheetRow,
                        onDeleteCustomSheetRow = careerVm::deleteCustomSpreadsheetRow,
                        onExportActiveCsv = {
                            val fileName = SidelineDatabaseBackupManager.defaultCsvFileName(
                                careerState.selectedWorkbookTab.slug
                            )
                            exportCsvLauncher.launch(
                                SidelineDatabaseBackupManager.buildCreateCsvDocumentIntent(fileName)
                            )
                        },
                        onImportCustomCsv = { targetSheet ->
                            pendingCsvImportSheetName = targetSheet
                            importCsvLauncher.launch(
                                SidelineDatabaseBackupManager.buildOpenCsvDocumentIntent()
                            )
                        },
                        onCopyTsvToClipboard = { includeHeaders ->
                            val tsv = careerVm.buildCurrentTsvText(includeHeaders = includeHeaders)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Sideline IQ Sheet TSV", tsv))
                            careerVm.postBanner(
                                "Copied ${careerState.activeGrid.rows.size} TSV rows to clipboard — paste into Google Sheets ${if (includeHeaders) "A1" else "A2"}!"
                            )
                        },
                        onOpenGoogleSheet = { sheetUrl ->
                            runCatching {
                                val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(sheetUrl)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(openIntent)
                            }.onFailure { err ->
                                careerVm.postBanner("Could not open Google Sheet URL: ${err.message}")
                            }
                        },
                        onSaveGoogleSheetUrl = careerVm::saveGoogleSheetUrl
                    )
                }
            }
        }

        if (showLiveCoachSheet) {
            LiveCoachPullUpBottomSheet(
                state = gameDayState,
                onDismiss = { showLiveCoachSheet = false },
                onStartFreshMatchup = { team, opp, qtr, mins ->
                    gameDayVm.saveProgramAndMatchup(
                        teamName = team,
                        seasonYear = gameDayState.program?.seasonYear ?: 2027,
                        weekNumber = gameDayState.program?.weekNumber ?: 1,
                        conferenceOrDiv = gameDayState.program?.conferenceOrDivision.orEmpty(),
                        offPlaybook = gameDayState.program?.offensivePlaybook.orEmpty(),
                        defPlaybook = gameDayState.program?.defensivePlaybook.orEmpty(),
                        opponentName = opp,
                        myScore = 0,
                        oppScore = 0,
                        quarter = qtr,
                        clockMinutes = mins,
                        clockSeconds = 0,
                        myTimeouts = 3,
                        oppTimeouts = 3,
                        wearAndTearNote = "",
                        startFreshSession = true,
                        teamLogoPath = gameDayState.program?.teamLogoPath
                    )
                },
                onArchiveCompletedGameAndSyncVault = {
                    gameDayVm.archiveCompletedGameAndSyncVault("")
                },
                onStepDistance = gameDayVm::stepYardsToGain,
                onStepYardLine = gameDayVm::stepFieldPosition,
                onCycleDown = gameDayVm::cycleDown,
                onCycleQuarter = gameDayVm::cycleQuarter,
                onCycleHash = gameDayVm::cycleHash,
                onStepScore = gameDayVm::stepScore,
                onStepClock = gameDayVm::stepClockSeconds,
                onStepMyTimeouts = gameDayVm::stepMyTimeouts,
                onStepOppTimeouts = gameDayVm::stepOppTimeouts,
                onStepKickerKpw = gameDayVm::stepKickerKpw,
                onStepWindMph = gameDayVm::stepStadiumWindMph,
                onTogglePossession = gameDayVm::togglePossession,
                onToggleAutoAdvanceSpot = gameDayVm::toggleAutoAdvanceSpot,
                onStartNextDrive = gameDayVm::startNextDrive,
                onUndoLastStep = gameDayVm::undoLastSessionStep,
                onSelectShell = gameDayVm::selectShell,
                onQuickLogPlay = gameDayVm::quickLogPlay,
                onDeletePlayLog = gameDayVm::deletePlayLog
            )
        }

        if (showTvOcrSheet) {
            TvOcrBottomSheet(
                state = ocrState,
                onDismiss = {
                    ocrVm.onSheetDismissed(context.cacheDir)
                    showTvOcrSheet = false
                },
                onSelectTarget = ocrVm::selectTarget,
                onSelectSourceMode = ocrVm::selectCaptureSourceMode,
                onSelectZoom = ocrVm::setOpticalZoom,
                onToggleBatchMultiSnap = ocrVm::toggleBatchMultiSnap,
                onClearBatchQueue = ocrVm::clearBatchQueue,
                onSaveKeystoreApiKey = ocrVm::saveKeystoreGeminiApiKey,
                onToggleOfflineWifiReparse = ocrVm::setOfflineWifiCloudReparse,
                onReparseOfflineQueueNow = { ocrVm.reparsePendingOfflineQueueOnWifi(context) },
                onImageCaptured = { proxy -> ocrVm.processCameraXCapture(context, proxy) },
                onPhotosPicked = { uris -> ocrVm.processPhotoPickerUris(context, uris) },
                onStepRowMetric = ocrVm::stepStagedRowMetric,
                onEditRowText = ocrVm::editStagedRowText,
                onCommitStagedRows = {
                    ocrVm.commitStagedRowsToRoom {
                        ocrVm.onSheetDismissed(context.cacheDir)
                        showTvOcrSheet = false
                    }
                }
            )
        }

        if (showWaveUpdaterSheet) {
            WaveUpdateBottomSheet(
                state = waveState,
                leftHandedGrip = leftHandedGrip,
                rapidSnap64Dp = rapidSnap64Dp,
                autoTheaterDimming = autoTheaterDimming,
                ltpoAdaptive120Hz = ltpoAdaptive120Hz,
                ltpoModeBadge = ltpoTelemetry.modeBadge,
                memoryHealth = memoryHealth,
                backupStatusBanner = backupStatusBanner,
                onDismiss = { showWaveUpdaterSheet = false },
                onToggleAutoUpdate = waveUpdaterVm::setAutoUpdateEnabled,
                onToggleLeftHandedGrip = { scope.launch { container.prefsRepository.setLeftHandedGrip(it) } },
                onToggleRapidSnap64Dp = { scope.launch { container.prefsRepository.setRapidSnap64DpMode(it) } },
                onToggleAutoTheaterDimming = { scope.launch { container.prefsRepository.setAutoTheaterDimming(it) } },
                onToggleLtpoAdaptive120Hz = { scope.launch { container.prefsRepository.setLtpoAdaptive120Hz(it) } },
                onRunMultitaskingCertification = {
                    scope.launch(Dispatchers.IO) {
                        BitmapLifecycleGuard.certifyFourAppMultitaskingBudget(cacheDir = context.cacheDir)
                    }
                },
                onExportJsonBackup = {
                    exportBackupLauncher.launch(SidelineDatabaseBackupManager.buildCreateBackupDocumentIntent())
                },
                onRestoreJsonBackup = {
                    restoreBackupLauncher.launch(SidelineDatabaseBackupManager.buildOpenBackupDocumentIntent())
                },
                onWipeAllLocalData = {
                    scope.launch(Dispatchers.IO) {
                        container.database.clearAllTables()
                        container.prefsRepository.setMaddenBaseCapMillions(0.0)
                    }
                    backupStatusBanner = "Local Room DB wiped to a clean slate."
                    showWaveUpdaterSheet = false
                },
                onCheckNow = { waveUpdaterVm.checkForWaveUpdate(autoDownloadIfNewer = false) },
                onDownloadAndInstall = { waveUpdaterVm.downloadAndStageUpdate(autoPromptInstall = true) },
                onInstallReadyApk = waveUpdaterVm::triggerInstallStagedApk,
                onOpenPermissionSettings = waveUpdaterVm::openInstallPermissionSettings
            )
        }
    }
}
