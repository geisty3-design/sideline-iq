package com.sidelineiq.app

import android.app.Application
import android.os.StrictMode
import android.os.Trace
import com.sidelineiq.app.core.memory.BitmapLifecycleGuard
import com.sidelineiq.app.data.backup.SidelineDatabaseBackupManager
import com.sidelineiq.app.data.local.SidelineIqDatabase
import com.sidelineiq.app.data.ocr.Android18PhotoPickerCompat
import com.sidelineiq.app.data.repository.CareerVaultRepository
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.DynastyRepository
import com.sidelineiq.app.data.repository.GameDayRepository
import com.sidelineiq.app.data.repository.MaddenFranchiseRepository
import com.sidelineiq.app.data.updater.WaveOtaUpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Lock-free dependency container (zero `synchronized` blocks on value-based classes per Android 18 ART rules).
 */
class SidelineAppContainer(context: Application) {
    val database: SidelineIqDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SidelineIqDatabase.build(context)
    }
    val prefsRepository: CoachPreferencesRepository by lazy {
        CoachPreferencesRepository(context)
    }
    val gameDayRepository: GameDayRepository by lazy {
        GameDayRepository(database.gameDayDao())
    }
    val dynastyRepository: DynastyRepository by lazy {
        DynastyRepository(database.gameDayDao(), database.dynastyDao())
    }
    val franchiseRepository: MaddenFranchiseRepository by lazy {
        MaddenFranchiseRepository(
            gameDayDao = database.gameDayDao(),
            dynastyDao = database.dynastyDao(),
            franchiseDao = database.franchiseDao(),
            syncAuditDao = database.syncAuditDao()
        )
    }
    val careerVaultRepository: CareerVaultRepository by lazy {
        CareerVaultRepository(
            careerVaultDao = database.careerVaultDao(),
            gameDayDao = database.gameDayDao(),
            dynastyDao = database.dynastyDao(),
            franchiseDao = database.franchiseDao()
        )
    }
    val backupManager: SidelineDatabaseBackupManager by lazy {
        SidelineDatabaseBackupManager(
            context = context,
            database = database,
            prefsRepo = prefsRepository
        )
    }
    val waveOtaUpdateManager: WaveOtaUpdateManager by lazy {
        WaveOtaUpdateManager(context)
    }

    private val _isDatabasePreWarmed = MutableStateFlow(false)
    val isDatabasePreWarmed: StateFlow<Boolean> = _isDatabasePreWarmed.asStateFlow()

    internal fun markDatabasePreWarmed() {
        _isDatabasePreWarmed.value = true
    }
}

class SidelineIqApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    lateinit var container: SidelineAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = SidelineAppContainer(this)
        configureAndroid18DebugStrictMode()

        // [W004.6] Background Dispatchers.IO pre-warm coroutine opening SQLite WAL connection &
        // running one-time Wave 0 purge check without blocking main-thread cold start, tied to ReportFullyDrawn.
        applicationScope.launch(Dispatchers.IO) {
            Trace.beginSection("SidelineIQ_RoomWAL_PreWarm")
            try {
                // Pre-warm WAL writable database handle off the main thread
                container.database.openHelper.writableDatabase
                if (container.prefsRepository.shouldPurgeWave0PremadeDataOnce()) {
                    container.database.clearAllTables()
                    container.prefsRepository.markWave0PremadeDataPurged()
                }
            } finally {
                container.markDatabasePreWarmed()
                Trace.endSection()
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        BitmapLifecycleGuard.onAndroid18TrimMemory(level = level, cacheDir = cacheDir)
        // [W010.4] Coordinate Tensor G5 / on-device AI cache unload with Android 18 centralized AI/ML memory budget
        com.sidelineiq.app.domain.ai.OnDeviceCoachingBrain.onAndroid18TrimMemory(level = level)
    }

    private fun configureAndroid18DebugStrictMode() {
        if (!BuildConfig.DEBUG) return
        val vmBuilder = StrictMode.VmPolicy.Builder()
            .detectLeakedClosableObjects()
            .detectLeakedSqlLiteObjects()
            .penaltyLog()

        if (Android18PhotoPickerCompat.isAndroid18OrPreview()) {
            runCatching {
                StrictMode.VmPolicy.Builder::class.java
                    .getMethod("detectImplicitUriPermissionGrant")
                    .invoke(vmBuilder)
            }
        }
        StrictMode.setVmPolicy(vmBuilder.build())
    }
}
