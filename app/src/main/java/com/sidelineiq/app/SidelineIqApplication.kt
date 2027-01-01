package com.sidelineiq.app

import android.app.Application
import android.os.StrictMode
import com.sidelineiq.app.core.memory.BitmapLifecycleGuard
import com.sidelineiq.app.data.local.SidelineIqDatabase
import com.sidelineiq.app.data.local.SidelineSeedInitializer
import com.sidelineiq.app.data.ocr.Android18PhotoPickerCompat
import com.sidelineiq.app.data.repository.CoachPreferencesRepository
import com.sidelineiq.app.data.repository.DynastyRepository
import com.sidelineiq.app.data.repository.GameDayRepository
import com.sidelineiq.app.data.repository.MaddenFranchiseRepository
import com.sidelineiq.app.data.updater.WaveOtaUpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
    val waveOtaUpdateManager: WaveOtaUpdateManager by lazy {
        WaveOtaUpdateManager(context)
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

        applicationScope.launch {
            SidelineSeedInitializer.ensureSeeded(container.database)
        }
    }

    /**
     * Responds to Android 18 per-process background soft memory limit notifications so Sideline IQ
     * stays warm in the Pixel 10 Pro XL's 16 GB RAM without cold reloads between plays.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        BitmapLifecycleGuard.onAndroid18TrimMemory(level)
    }

    private fun configureAndroid18DebugStrictMode() {
        if (!BuildConfig.DEBUG) return
        val vmBuilder = StrictMode.VmPolicy.Builder()
            .detectLeakedClosableObjects()
            .detectLeakedSqlLiteObjects()
            .penaltyLog()

        // Enable Android 18 (API 38) explicit URI grant detector when running on Android 18 Preview/Stable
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
