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
import com.sidelineiq.app.core.designsystem.BottomNavSection
import com.sidelineiq.app.core.designsystem.SidelineErgonomicsConfig
import com.sidelineiq.app.core.designsystem.SidelineIqTheme
import com.sidelineiq.app.core.designsystem.ThumbZoneScaffold
import com.sidelineiq.app.core.designsystem.rememberIsTheaterDarkRoom
import com.sidelineiq.app.core.designsystem.rememberLtpoFramePacingController
import com.sidelineiq.app.core.memory.BitmapLifecycleGuard
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.navigation.CareerVaultRoute
import com.sidelineiq.app.core.navigation.CfbDynastyHubRoute
import com.sidelineiq.app.core.navigation.GameDayRoute
import com.sidelineiq.app.core.navigation.MaddenFranchiseHubRoute
import com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager
import com.sidelineiq.app.feature.career.CareerVaultBottomThumbDeck
import com.sidelineiq.app.feature.career.CareerVaultTopReadOnlyHud
import com.sidelineiq.app.feature.career.CareerVaultViewModel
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
                        backupStatusBanner = "Exported full JSON backup ($count total records across 15 tables)."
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
                        backupStatusBanner = "Restored full JSON backup ($count records loaded into Room WAL DB)."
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
    val wavePillText = if (hasUpdateReady) {
        "W%03d↑".format(waveState.latestRelease?.remoteWaveNumber ?: (waveState.installedWave + 1))
    } else {
        val star = if (waveState.installedWave > 0 && waveState.installedWave % 5 == 0) "★" else ""
        "W%03d%s".format(waveState.installedWave, star)
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRouteName = backStackEntry?.destination?.route.orEmpty()
    val activeSection = when {
        currentRouteName.contains("CareerVaultRoute") -> BottomNavSection.STATS_AND_SHEETS
        currentRouteName.contains("GameDayRoute") || currentRouteName.isEmpty() -> BottomNavSection.GAME_DAY
        else -> BottomNavSection.PROGRAM_OFFICE
    }

    fun navigateToSection(section: BottomNavSection) {
        when (section) {
            BottomNavSection.GAME_DAY -> {
                navController.navigate(GameDayRoute) {
                    popUpTo<GameDayRoute> { inclusive = false }
                    launchSingleTop = true
                }
            }
            BottomNavSection.PROGRAM_OFFICE -> {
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
            BottomNavSection.STATS_AND_SHEETS -> {
                navController.navigate(CareerVaultRoute) {
                    popUpTo<GameDayRoute> { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    LaunchedEffect(activeGame) {
        if (activeSection == BottomNavSection.PROGRAM_OFFICE) {
            navigateToSection(BottomNavSection.PROGRAM_OFFICE)
        }
    }

    val ergonomics = SidelineErgonomicsConfig(
        leftHandedGrip = leftHandedGrip,
        rapidSnap64Dp = rapidSnap64Dp,
        theaterDimmed = isTheaterDarkRoom
    )

    SidelineIqTheme(activeGame = activeGame, ergonomics = ergonomics) {
        NavHost(
            navController = navController,
            startDestination = GameDayRoute
        ) {
            composable<GameDayRoute> {
                ThumbZoneScaffold(
                    activeGame = activeGame,
                    activeSection = BottomNavSection.GAME_DAY,
                    onToggleGame = { nextGame -> scope.launch { container.prefsRepository.setActiveGame(nextGame) } },
                    onSelectSection = ::navigateToSection,
                    onOpenTvOcr = { showTvOcrSheet = true },
                    waveBadgeLabel = wavePillText,
                    ltpoBadgeLabel = ltpoTelemetry.modeBadge,
                    onThumbTouchActivity = notifyThumbTouch,
                    hasWaveUpdateReady = hasUpdateReady,
                    onOpenWaveUpdater = { showWaveUpdaterSheet = true },
                    topReadOnlyHud = { GameDayTopReadOnlyHud(state = gameDayState) },
                    bottomThumbDeck = {
                        GameDayBottomThumbDeck(
                            state = gameDayState,
                            onSelectTab = gameDayVm::selectTab,
                            onSaveProgramAndMatchup = gameDayVm::saveProgramAndMatchup,
                            onAddPlaybookCounter = gameDayVm::addCustomPlaybookCounter,
                            onToggleStarPlaybookCounter = gameDayVm::toggleStarPlaybookCounter,
                            onBuildExportedPlaybookJson = gameDayVm::buildExportedPlaybookPackJson,
                            onImportPlaybookPackJson = gameDayVm::importPlaybookPackFromJson,
                            onDeletePlaybookCounter = gameDayVm::deletePlaybookCounter,
                            onDeletePlayLog = gameDayVm::deletePlayLog,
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
                            onToggleWindAxis = gameDayVm::toggleWindAxis,
                            onCycleOtPeriod = gameDayVm::cycleOvertimePeriod,
                            onTogglePostseason = gameDayVm::togglePostseasonRules,
                            onTogglePossession = gameDayVm::togglePossession,
                            onSelectAccelRunoff = gameDayVm::selectAccelClockRunoff,
                            onToggleSituationalFilter = gameDayVm::toggleSituationalLogFilter,
                            onUndoLastStep = gameDayVm::undoLastSessionStep,
                            onSelectShell = gameDayVm::selectShell,
                            onSelectPlayCategory = gameDayVm::selectPlayCategory,
                            onSelectOppPersonnel = gameDayVm::selectOppPersonnel,
                            onSelectDefPressure = gameDayVm::selectDefPressure,
                            onSelectOppThreat = gameDayVm::selectOppThreat,
                            onToggleAutoAdvanceSpot = gameDayVm::toggleAutoAdvanceSpot,
                            onToggleOnlyStarredPlays = gameDayVm::toggleOnlyStarredMoneyPlays,
                            onStartNextDrive = gameDayVm::startNextDrive,
                            onStepOppAvgStartYardLine = gameDayVm::stepOppAvgStartYardLine,
                            onSaveOpponentDefensivePreset = gameDayVm::saveOpponentDefensiveGameplanPreset,
                            onArchiveCompletedGameAndSyncVault = gameDayVm::archiveCompletedGameAndSyncVault,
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
                    onSelectSection = ::navigateToSection,
                    onOpenTvOcr = { showTvOcrSheet = true },
                    waveBadgeLabel = wavePillText,
                    ltpoBadgeLabel = ltpoTelemetry.modeBadge,
                    onThumbTouchActivity = notifyThumbTouch,
                    hasWaveUpdateReady = hasUpdateReady,
                    onOpenWaveUpdater = { showWaveUpdaterSheet = true },
                    topReadOnlyHud = { CfbDynastyTopReadOnlyHud(state = cfbState) },
                    bottomThumbDeck = {
                        CfbDynastyBottomThumbDeck(
                            state = cfbState,
                            onSelectTab = cfbVm::selectTab,
                            onSelectStageFilter = cfbVm::selectStageFilter,
                            onSaveBudget = cfbVm::saveDynastyBudget,
                            onStepBudgetBucket = cfbVm::stepBudgetBucket,
                            onAddNilPlayer = cfbVm::addNilPlayer,
                            onStepNilOffer = cfbVm::stepNilOffer,
                            onDeleteNilPlayer = cfbVm::deleteNilPlayer,
                            onAddRecruit = cfbVm::addRecruit,
                            onStepRecruitStage = cfbVm::stepRecruitStage,
                            onStepRecruitHours = cfbVm::stepRecruitHours,
                            onToggleMaddenTag = cfbVm::toggleMaddenDraftTag,
                            onDeleteRecruit = cfbVm::deleteRecruit
                        )
                    }
                )
            }

            composable<MaddenFranchiseHubRoute> {
                ThumbZoneScaffold(
                    activeGame = activeGame,
                    activeSection = BottomNavSection.PROGRAM_OFFICE,
                    onToggleGame = { nextGame -> scope.launch { container.prefsRepository.setActiveGame(nextGame) } },
                    onSelectSection = ::navigateToSection,
                    onOpenTvOcr = { showTvOcrSheet = true },
                    waveBadgeLabel = wavePillText,
                    ltpoBadgeLabel = ltpoTelemetry.modeBadge,
                    onThumbTouchActivity = notifyThumbTouch,
                    hasWaveUpdateReady = hasUpdateReady,
                    onOpenWaveUpdater = { showWaveUpdaterSheet = true },
                    topReadOnlyHud = { MaddenFranchiseTopReadOnlyHud(state = maddenState) },
                    bottomThumbDeck = {
                        MaddenFranchiseBottomThumbDeck(
                            state = maddenState,
                            onSelectTab = maddenVm::selectTab,
                            onSaveBaseCap = maddenVm::saveBaseCapSpace,
                            onAddContract = maddenVm::addContract,
                            onSelectCapMove = maddenVm::selectCapMove,
                            onDeleteContract = maddenVm::deleteContract,
                            onAddDraftProspect = maddenVm::addDraftProspect,
                            onDeleteDraftProspect = maddenVm::deleteDraftProspect,
                            onImportCfbStorylines = maddenVm::importGraduatingCfbStorylines,
                            onSaveWebhookConfig = maddenVm::saveWebhookEndpoint,
                            onPullLiveWebhook = maddenVm::triggerLiveWebhookSync,
                            onImportRawJson = maddenVm::importPastedRawJson
                        )
                    }
                )
            }

            composable<CareerVaultRoute> {
                ThumbZoneScaffold(
                    activeGame = activeGame,
                    activeSection = BottomNavSection.STATS_AND_SHEETS,
                    onToggleGame = { nextGame -> scope.launch { container.prefsRepository.setActiveGame(nextGame) } },
                    onSelectSection = ::navigateToSection,
                    onOpenTvOcr = { showTvOcrSheet = true },
                    waveBadgeLabel = wavePillText,
                    ltpoBadgeLabel = ltpoTelemetry.modeBadge,
                    onThumbTouchActivity = notifyThumbTouch,
                    hasWaveUpdateReady = hasUpdateReady,
                    onOpenWaveUpdater = { showWaveUpdaterSheet = true },
                    topReadOnlyHud = { CareerVaultTopReadOnlyHud(state = careerState) },
                    bottomThumbDeck = {
                        CareerVaultBottomThumbDeck(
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
                )
            }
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
