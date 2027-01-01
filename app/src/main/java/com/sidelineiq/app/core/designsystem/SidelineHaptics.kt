package com.sidelineiq.app.core.designsystem

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

enum class SidelineHapticCue {
    STEPPER_TICK,
    PLAY_WORKED_CLICK,
    PLAY_BURNED_THUD
}

/**
 * Wave 001 ([W001.2] & [W001.5] & [W001.7]):
 * - Android 18 `VibrationEffect.Composition` tactile feedback (`PRIMITIVE_TICK`, `PRIMITIVE_CLICK`, `PRIMITIVE_THUD`)
 * - Ambient living-room light sensor (`Sensor.TYPE_LIGHT`) dimming `#FFFFFF` glare in `< 18 lux` rooms
 * - Pixel 10 Pro XL (`1344 x 2992`) 40/60 thumb-zone coordinate validator
 */
object SidelineHaptics {

    fun trigger(context: Context, view: View, cue: SidelineHapticCue) {
        val vibrator = context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        if (vibrator != null && vibrator.hasVibrator()) {
            val primitive = when (cue) {
                SidelineHapticCue.STEPPER_TICK -> VibrationEffect.Composition.PRIMITIVE_TICK
                SidelineHapticCue.PLAY_WORKED_CLICK -> VibrationEffect.Composition.PRIMITIVE_CLICK
                SidelineHapticCue.PLAY_BURNED_THUD -> VibrationEffect.Composition.PRIMITIVE_THUD
            }
            if (vibrator.areAllPrimitivesSupported(primitive)) {
                val effect = VibrationEffect.startComposition().apply {
                    when (cue) {
                        SidelineHapticCue.STEPPER_TICK -> addPrimitive(primitive, 0.55f)
                        SidelineHapticCue.PLAY_WORKED_CLICK -> addPrimitive(primitive, 0.85f)
                        SidelineHapticCue.PLAY_BURNED_THUD -> {
                            addPrimitive(primitive, 1.0f)
                            addPrimitive(primitive, 0.85f, 55)
                        }
                    }
                }.compose()
                val attrs = VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH)
                vibrator.vibrate(effect, attrs)
                return
            }
        }
        val fallback = when (cue) {
            SidelineHapticCue.STEPPER_TICK -> HapticFeedbackConstants.CLOCK_TICK
            SidelineHapticCue.PLAY_WORKED_CLICK -> HapticFeedbackConstants.CONFIRM
            SidelineHapticCue.PLAY_BURNED_THUD -> HapticFeedbackConstants.REJECT
        }
        view.performHapticFeedback(fallback)
    }
}

@Composable
fun rememberIsTheaterDarkRoom(enabled: Boolean): State<Boolean> {
    val context = LocalContext.current
    val isDarkState = remember { mutableStateOf(false) }

    DisposableEffect(context, enabled) {
        if (!enabled) {
            isDarkState.value = false
            return@DisposableEffect onDispose {}
        }
        val sensorManager = context.getSystemService(SensorManager::class.java)
        val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (sensorManager == null || lightSensor == null) {
            return@DisposableEffect onDispose {}
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val lux = event.values.firstOrNull() ?: 50f
                isDarkState.value = lux < 18f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }
    return isDarkState
}

object ErgonomicZoneValidator {
    const val PIXEL_10_PRO_XL_WIDTH_PX: Int = 1344
    const val PIXEL_10_PRO_XL_HEIGHT_PX: Int = 2992
    const val TOP_READ_ONLY_HUD_RATIO: Float = 0.40f

    /** Returns true iff an interactive touch target sits strictly inside the bottom 60% thumb reach zone. */
    fun isInteractiveNodeAllowed(
        nodeTopPx: Float,
        viewportHeightPx: Int = PIXEL_10_PRO_XL_HEIGHT_PX
    ): Boolean {
        val horizonPx = viewportHeightPx * TOP_READ_ONLY_HUD_RATIO
        return nodeTopPx >= horizonPx
    }
}
