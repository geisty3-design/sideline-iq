package com.sidelineiq.baselineprofile

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * [W005.3] Jetpack Macrobenchmark & Baseline Profile Generator targeting Google Pixel 10 Pro XL
 * (1344 x 2992, 1-120Hz LTPO OLED, Tensor G5 ART ahead-of-time compilation on Android 18 / API 38).
 */
@RunWith(AndroidJUnit4::class)
class SidelineIqBaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @get:Rule
    val macrobenchmarkRule = MacrobenchmarkRule()

    @Test
    fun generatePixel10ProXlTensorG5BaselineProfile() {
        baselineProfileRule.collect(
            packageName = "com.sidelineiq.app",
            includeInStartupProfile = true
        ) {
            pressHome()
            startActivityAndWait()

            // Exercise 5-Tab Full-Screen Dynasty Dashboard navigation across CFB 27 & Madden 27
            device.wait(Until.hasObject(By.textContains("CFB 27")), 3_000)
            device.findObject(By.textContains("Roster"))?.click()
            device.waitForIdle()

            device.findObject(By.textContains("Madden 27"))?.click()
            device.waitForIdle()

            device.findObject(By.textContains("Games"))?.click()
            device.waitForIdle()

            device.findObject(By.textContains("Home"))?.click()
            device.waitForIdle()
        }
    }

    @Test
    fun benchmarkColdStartupAndLtpoThumbScroll() {
        macrobenchmarkRule.measureRepeated(
            packageName = "com.sidelineiq.app",
            metrics = listOf(StartupTimingMetric(), FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            startupMode = StartupMode.COLD,
            iterations = 5
        ) {
            pressHome()
            startActivityAndWait()
            device.waitForIdle()
        }
    }
}
