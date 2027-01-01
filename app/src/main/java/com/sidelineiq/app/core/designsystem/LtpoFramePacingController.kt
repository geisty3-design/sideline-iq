package com.sidelineiq.app.core.designsystem

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

@Immutable
data class LtpoTelemetryState(
    val adaptiveEnabled: Boolean = true,
    val currentTargetHz: Int = 10,
    val modeBadge: String = "10Hz LTPO"
)

/**
 * [W005.4] Pure state machine + Android 18 / API 38 LTPO 1-120Hz Adaptive Frame-Rate Engine
 * tailored for the Google Pixel 10 Pro XL 6.8" 20:9 LTPO OLED panel.
 *
 * - Idle Top 40% HUD between plays -> drops to `10Hz` (`10f` fps) to save battery across 4-quarter sessions.
 * - Active Victory Formation crimson pulse -> steps to `60Hz` (`60f` fps) for smooth border pulsing.
 * - Thumb contact anywhere on the Bottom 60% deck -> ramps immediately to `120Hz` (`120f` fps).
 */
object LtpoFramePacingStateMachine {
    const val IDLE_LTPO_HZ: Float = 10f
    const val ALERT_PULSE_HZ: Float = 60f
    const val ACTIVE_THUMB_120_HZ: Float = 120f
    const val IDLE_COOLDOWN_MS: Long = 2_400L

    fun resolveTargetHz(
        adaptiveEnabled: Boolean,
        isThumbActiveWindow: Boolean,
        hasContinuousAlertPulse: Boolean
    ): Float = when {
        !adaptiveEnabled -> ACTIVE_THUMB_120_HZ
        isThumbActiveWindow -> ACTIVE_THUMB_120_HZ
        hasContinuousAlertPulse -> ALERT_PULSE_HZ
        else -> IDLE_LTPO_HZ
    }

    fun formatModeBadge(adaptiveEnabled: Boolean, targetHz: Float): String {
        val hzInt = targetHz.toInt()
        return when {
            !adaptiveEnabled -> "120Hz LOCK"
            hzInt >= 120 -> "120Hz TOUCH"
            hzInt >= 60 -> "60Hz PULSE"
            else -> "10Hz LTPO"
        }
    }
}

object LtpoWindowHardwareBridge {

    fun applyTargetFrameRate(context: Context, rootView: View, targetHz: Float) {
        // 1. Native Android View adaptive frame-rate hint (API 35+ / minSdk 36..38)
        runCatching {
            rootView.setRequestedFrameRate(targetHz)
        }

        // 2. Window preferredRefreshRate + Android 18 Window.setFrameRate hint when available
        val activity = context.findHostActivity() ?: return
        val window: Window = activity.window ?: return
        runCatching {
            val attrs = window.attributes
            if (attrs.preferredRefreshRate != targetHz) {
                attrs.preferredRefreshRate = targetHz
                window.attributes = attrs
            }
        }
        runCatching {
            // Invoke Android 18 Window.setFrameRate(float) if exposed on the API 38 Window class
            Window::class.java
                .getMethod("setFrameRate", Float::class.javaPrimitiveType)
                .invoke(window, targetHz)
        }
    }

    private tailrec fun Context.findHostActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findHostActivity()
        else -> null
    }
}

/**
 * Zero-consumption pointer pass observer that wakes LTPO pacing to 120Hz on the very first touch sample.
 */
fun Modifier.ltpoThumbContactSensor(onThumbTouch: () -> Unit): Modifier =
    this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.pressed }) {
                    onThumbTouch()
                }
            }
        }
    }

@Composable
fun rememberLtpoFramePacingController(
    adaptiveEnabled: Boolean,
    hasContinuousAlertPulse: Boolean = false
): Pair<LtpoTelemetryState, () -> Unit> {
    val context = LocalContext.current
    val rootView = LocalView.current

    var lastTouchNanoOrEpochMs by remember { mutableLongStateOf(0L) }
    var isThumbActive by remember { mutableStateOf(false) }

    val onThumbContact = remember {
        {
            lastTouchNanoOrEpochMs = System.currentTimeMillis()
            isThumbActive = true
        }
    }

    LaunchedEffect(lastTouchNanoOrEpochMs, adaptiveEnabled) {
        if (adaptiveEnabled && lastTouchNanoOrEpochMs > 0L) {
            delay(LtpoFramePacingStateMachine.IDLE_COOLDOWN_MS)
            val elapsed = System.currentTimeMillis() - lastTouchNanoOrEpochMs
            if (elapsed >= LtpoFramePacingStateMachine.IDLE_COOLDOWN_MS) {
                isThumbActive = false
            }
        }
    }

    val targetHz = LtpoFramePacingStateMachine.resolveTargetHz(
        adaptiveEnabled = adaptiveEnabled,
        isThumbActiveWindow = isThumbActive,
        hasContinuousAlertPulse = hasContinuousAlertPulse
    )

    LaunchedEffect(targetHz) {
        LtpoWindowHardwareBridge.applyTargetFrameRate(context, rootView, targetHz)
    }

    val telemetry = LtpoTelemetryState(
        adaptiveEnabled = adaptiveEnabled,
        currentTargetHz = targetHz.toInt(),
        modeBadge = LtpoFramePacingStateMachine.formatModeBadge(adaptiveEnabled, targetHz)
    )
    return telemetry to onThumbContact
}
