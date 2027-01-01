package com.sidelineiq.app.feature.tvocr

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sidelineiq.app.core.designsystem.AlertCrimson
import com.sidelineiq.app.core.designsystem.BigThumbButton
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.designsystem.VisualGaugeRing
import com.sidelineiq.app.core.designsystem.VisualStatBar
import com.sidelineiq.app.core.media.SidelineHeroCoverBanner
import com.sidelineiq.app.core.model.OcrScreenTarget
import com.sidelineiq.app.data.ocr.Android18EmbeddedPhotoPickerPanel
import com.sidelineiq.app.data.ocr.EaSportsMenuSpatialParser
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.roundToInt

@androidx.annotation.OptIn(ExperimentalCamera2Interop::class)
private fun resolveTelephotoOpticsBadge(camera: Camera?, zoomRatio: Float): String {
    val focalLengths = runCatching {
        camera?.let {
            Camera2CameraInfo.from(it.cameraInfo)
                .getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
        }
    }.getOrNull()
    val maxPhysicalMm = focalLengths?.maxOrNull()
    return when {
        zoomRatio >= 4.5f -> {
            val physNote = if (maxPhysicalMm != null) String.format(Locale.US, "%.1fmm", maxPhysicalMm) else "18.0mm"
            "110mm eq. ($physNote) • 5× PERISCOPE TELE ACTIVE"
        }
        zoomRatio >= 1.9f -> "48mm eq. • 2× IN-SENSOR CROP"
        else -> "24mm eq. • 1× MAIN WIDE"
    }
}

private fun lockCenterTv16x9Metering(camera: Camera?, previewView: PreviewView?) {
    val cam = camera ?: return
    val pv = previewView ?: return
    runCatching {
        val factory = pv.meteringPointFactory
        val centerPoint = factory.createPoint(pv.width * 0.5f, pv.height * 0.5f, 0.45f)
        val action = FocusMeteringAction.Builder(
            centerPoint,
            FocusMeteringAction.FLAG_AE or FocusMeteringAction.FLAG_AF
        )
            .setAutoCancelDuration(6, TimeUnit.SECONDS)
            .build()
        cam.cameraControl.startFocusAndMetering(action)
    }
}

@Composable
fun TvOcrBottomSheet(
    state: TvOcrUiState,
    onDismiss: () -> Unit,
    onSelectTarget: (OcrScreenTarget) -> Unit,
    onSelectSourceMode: (TvCaptureSourceMode) -> Unit,
    onSelectZoom: (Float) -> Unit,
    onToggleBatchMultiSnap: () -> Unit,
    onClearBatchQueue: () -> Unit,
    onSaveKeystoreApiKey: (String) -> Unit,
    onToggleOfflineWifiReparse: (Boolean) -> Unit,
    onReparseOfflineQueueNow: () -> Unit,
    onImageCaptured: (ImageProxy) -> Unit,
    onPhotosPicked: (List<Uri>) -> Unit,
    onStepRowMetric: (Int, Int, Int) -> Unit,
    onEditRowText: (Int, String, String) -> Unit = { _, _, _ -> },
    onCommitStagedRows: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shutterFocusRequester = remember { FocusRequester() }
    val currentZoomState by rememberUpdatedState(state.opticalZoomRatio)
    var showKeystoreVaultDrawer by rememberSaveable { mutableStateOf(false) }
    var apiKeyInput by rememberSaveable { mutableStateOf("") }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    // [W007.7] & [W008.5] Multi-screenshot Photo Picker (up to 4 PS5/Xbox or TV pages in one batch!)
    val multiPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onPhotosPicked(uris)
        }
    }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var activePreviewView by remember { mutableStateOf<PreviewView?>(null) }

    fun triggerShutterCapture() {
        if (state.captureSourceMode != TvCaptureSourceMode.CAMERAX_5X_TELEPHOTO) {
            onSelectSourceMode(TvCaptureSourceMode.CAMERAX_5X_TELEPHOTO)
            return
        }
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        } else if (!state.isProcessing) {
            lockCenterTv16x9Metering(boundCamera, activePreviewView)
            imageCapture.takePicture(
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageCapturedCallback() {
                    override fun onCaptureSuccess(image: ImageProxy) {
                        onImageCaptured(image)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        // Handled gracefully if emulator lacks virtual camera scene
                    }
                }
            )
        }
    }

    LaunchedEffect(boundCamera, state.opticalZoomRatio) {
        boundCamera?.cameraControl?.setZoomRatio(state.opticalZoomRatio)
        lockCenterTv16x9Metering(boundCamera, activePreviewView)
    }

    LaunchedEffect(Unit) {
        runCatching { shutterFocusRequester.requestFocus() }
    }

    val opticsFocalBadge = remember(boundCamera, state.opticalZoomRatio) {
        resolveTelephotoOpticsBadge(boundCamera, state.opticalZoomRatio)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OledTrueBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(shutterFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.key == Key.VolumeDown && keyEvent.type == KeyEventType.KeyDown) {
                        triggerShutterCapture()
                        true
                    } else {
                        false
                    }
                }
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            // Header + Physical Telephoto Focal Badge + Wave 009 Token/Latency Telemetry + RAM Guard
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "COUCH-TO-TV 5× OCR & ANDROID 18 PICKER",
                        style = MaterialTheme.typography.titleMedium,
                        color = TacticalAmber
                    )
                    Text(
                        text = opticsFocalBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaddenElectricBlue,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.lastEngineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = CfbEmerald
                    )
                    // [W009.5] Per-capture token usage, bezel crop savings & latency telemetry badge
                    Text(
                        text = state.lastTokenLatencyBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = HudMutedText
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "RAM Bmps: ${state.memoryHealth.activeBitmaps}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (state.memoryHealth.softLimitCompliant) CfbEmerald else TacticalAmber
                    )
                    OutlinedButton(
                        onClick = { showKeystoreVaultDrawer = !showKeystoreVaultDrawer },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (state.hasKeystoreGeminiKey) "🔒 Keystore ON" else "🔑 Helium Key",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.hasKeystoreGeminiKey) CfbEmerald else TacticalAmber
                        )
                    }
                }
            }

            // [W009.2] & [W009.6] Hardware Keystore AES-256-GCM API Key Vault & Offline Wi-Fi Re-Parse Drawer
            if (showKeystoreVaultDrawer) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SidelineCard,
                    border = BorderStroke(1.dp, MaddenElectricBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "PIXEL HARDWARE KEYSTORE (AES-256-GCM • STORE=FALSE • <3.5S RTT CAP)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaddenElectricBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                        SidelineTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = if (state.hasKeystoreGeminiKey) "Replace Optional gemini-helium Key (Encrypted)" else "Optional gemini-helium API Key"
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BigThumbButton(
                                text = "Save to Keystore",
                                onClick = {
                                    onSaveKeystoreApiKey(apiKeyInput)
                                    apiKeyInput = ""
                                    showKeystoreVaultDrawer = false
                                },
                                modifier = Modifier.weight(1.2f),
                                containerColor = CfbEmerald,
                                contentColor = Color.Black
                            )
                            if (state.hasKeystoreGeminiKey) {
                                OutlinedButton(
                                    onClick = {
                                        onSaveKeystoreApiKey("")
                                        apiKeyInput = ""
                                    },
                                    modifier = Modifier.weight(0.8f).heightIn(min = 48.dp)
                                ) {
                                    Text("Clear Key", color = AlertCrimson, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Airplane/Offline SHA-256 Queue -> Re-Parse on Wi-Fi (${state.pendingOfflineQueueCount} queued)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = state.offlineWifiCloudReparseEnabled,
                                onCheckedChange = onToggleOfflineWifiReparse
                            )
                        }
                        if (state.pendingOfflineQueueCount > 0) {
                            BigThumbButton(
                                text = "Re-Parse ${state.pendingOfflineQueueCount} Offline Capture(s) Over Wi-Fi",
                                onClick = onReparseOfflineQueueNow,
                                modifier = Modifier.fillMaxWidth(),
                                containerColor = MaddenElectricBlue,
                                contentColor = Color.Black
                            )
                        }
                    }
                }
            }

            // [W006.2] Live Specular Lamp Glare Hotspot Warning Banner
            state.glareWarningBanner?.let { glareMsg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AlertCrimson.copy(alpha = 0.20f),
                    border = BorderStroke(1.5.dp, AlertCrimson),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⚠️ $glareMsg",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // [W008.1]–[W008.3] Capture Source Mode Switcher: 5x CameraX Live vs Android 18 Embedded Photo Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvCaptureSourceMode.entries.forEach { mode ->
                    val selected = state.captureSourceMode == mode
                    OutlinedButton(
                        onClick = { onSelectSourceMode(mode) },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selected) MaddenElectricBlue else SidelineCard,
                            contentColor = if (selected) Color.Black else Color.White
                        ),
                        border = BorderStroke(1.dp, if (selected) MaddenElectricBlue else SidelineCardBorder)
                    ) {
                        Text(mode.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Target Screen Type Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OcrScreenTarget.entries.forEach { target ->
                    val selected = state.selectedTarget == target
                    OutlinedButton(
                        onClick = { onSelectTarget(target) },
                        modifier = Modifier.heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selected) TacticalAmber else SidelineCard,
                            contentColor = if (selected) Color.Black else Color.White
                        ),
                        border = BorderStroke(1.dp, if (selected) TacticalAmber else SidelineCardBorder),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(text = target.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Viewfinder OR Android 18 Embedded Photo Picker Panel [W008.1]..[W008.5]
            if (state.captureSourceMode == TvCaptureSourceMode.ANDROID18_EMBEDDED_PICKER) {
                Android18EmbeddedPhotoPickerPanel(
                    onUrisPicked = onPhotosPicked,
                    onSwitchTo5xCameraViewfinder = {
                        // [W008.3] EmbeddedPhotoPickerClient.onCameraButtonClicked() jumps straight to 5.0x CameraX!
                        onSelectSourceMode(TvCaptureSourceMode.CAMERAX_5X_TELEPHOTO)
                    },
                    onLaunchSystemMultiPhotoPicker = {
                        multiPhotoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(192.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    color = SidelineCard,
                    border = BorderStroke(1.5.dp, TacticalAmber.copy(alpha = 0.7f))
                ) {
                    if (hasCameraPermission) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, _, zoomChange, _ ->
                                        if (abs(zoomChange - 1f) > 0.015f) {
                                            onSelectZoom((currentZoomState * zoomChange).coerceIn(1.0f, 6.5f))
                                        }
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures {
                                        lockCenterTv16x9Metering(boundCamera, activePreviewView)
                                    }
                                }
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    val previewView = PreviewView(ctx).apply {
                                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    }
                                    activePreviewView = previewView
                                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                                    providerFuture.addListener({
                                        val provider = providerFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }
                                        runCatching {
                                            provider.unbindAll()
                                            boundCamera = provider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                imageCapture
                                            )
                                            boundCamera?.cameraControl?.setZoomRatio(state.opticalZoomRatio)
                                            lockCenterTv16x9Metering(boundCamera, previewView)
                                        }
                                    }, ContextCompat.getMainExecutor(ctx))
                                    previewView
                                }
                            )

                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val padX = size.width * 0.08f
                                val padY = size.height * 0.14f
                                val right = size.width - padX
                                val bottom = size.height - padY
                                val tick = 24f
                                val sw = 4f
                                drawLine(TacticalAmber, Offset(padX, padY), Offset(padX + tick, padY), sw)
                                drawLine(TacticalAmber, Offset(padX, padY), Offset(padX, padY + tick), sw)
                                drawLine(TacticalAmber, Offset(right, padY), Offset(right - tick, padY), sw)
                                drawLine(TacticalAmber, Offset(right, padY), Offset(right, padY + tick), sw)
                                drawLine(TacticalAmber, Offset(padX, bottom), Offset(padX + tick, bottom), sw)
                                drawLine(TacticalAmber, Offset(padX, bottom), Offset(padX, bottom - tick), sw)
                                drawLine(TacticalAmber, Offset(right, bottom), Offset(right - tick, bottom), sw)
                                drawLine(TacticalAmber, Offset(right, bottom), Offset(right, bottom - tick), sw)
                                val cx = size.width * 0.5f
                                val cy = size.height * 0.5f
                                drawLine(CfbEmerald.copy(alpha = 0.7f), Offset(cx - 12f, cy), Offset(cx + 12f, cy), 2f)
                                drawLine(CfbEmerald.copy(alpha = 0.7f), Offset(cx, cy - 12f), Offset(cx, cy + 12f), 2f)
                            }

                            Text(
                                text = "BEZEL-CROP + ±4° ROW ALIGN • ${String.format(Locale.US, "%.1f", state.opticalZoomRatio)}× • VOL-DOWN = SNAP",
                                style = MaterialTheme.typography.labelSmall,
                                color = TacticalAmber,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(6.dp)
                                    .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                            if (state.isProcessing) {
                                CircularProgressIndicator(
                                    color = TacticalAmber,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Grant CameraX access for 5× Periscope TV capture, or switch to 'Android 18 Picker / PS5·Xbox' above (zero permissions needed).",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HudMutedText
                            )
                            BigThumbButton(
                                text = "Enable 5× Telephoto Camera",
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                containerColor = TacticalAmber,
                                contentColor = Color.Black
                            )
                        }
                    }
                }

                // 1x / 2x / 5x Presets + Fine -0.5x / +0.5x Optical Zoom Stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSelectZoom(state.opticalZoomRatio - 0.5f) },
                        modifier = Modifier.heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) { Text("−0.5×", style = MaterialTheme.typography.labelSmall) }

                    listOf(1.0f to "1×", 2.0f to "2×", 5.0f to "5× Tele").forEach { (ratio, label) ->
                        val active = abs(state.opticalZoomRatio - ratio) < 0.15f
                        OutlinedButton(
                            onClick = { onSelectZoom(ratio) },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (active) TacticalAmber else SidelineCard,
                                contentColor = if (active) Color.Black else Color.White
                            ),
                            border = BorderStroke(1.dp, if (active) TacticalAmber else SidelineCardBorder),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    OutlinedButton(
                        onClick = { onSelectZoom(state.opticalZoomRatio + 0.5f) },
                        modifier = Modifier.heightIn(min = 44.dp),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) { Text("+0.5×", style = MaterialTheme.typography.labelSmall) }
                }
            }

            // [W007.7] Batch Multi-Snap Queue Bar (`Snap Page 1 -> Scroll TV -> Snap Page 2 -> Commit All`)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onToggleBatchMultiSnap,
                    modifier = Modifier.weight(1.3f).heightIn(min = 42.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (state.batchMultiSnapEnabled) CfbEmerald.copy(alpha = 0.22f) else SidelineCard,
                        contentColor = if (state.batchMultiSnapEnabled) CfbEmerald else HudMutedText
                    ),
                    border = BorderStroke(1.dp, if (state.batchMultiSnapEnabled) CfbEmerald else SidelineCardBorder)
                ) {
                    Text(
                        text = if (state.batchMultiSnapEnabled) {
                            "Batch Queue [ON] • ${state.queuedPageCount} Pg / ${state.stagedRows.size} Rows"
                        } else {
                            "Batch Multi-Snap [OFF]"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.stagedRows.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearBatchQueue,
                        modifier = Modifier.heightIn(min = 42.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Clear Queue", style = MaterialTheme.typography.labelSmall, color = AlertCrimson)
                    }
                }
            }

            // Primary Snap Next Page + Multi-Screenshot Picker Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BigThumbButton(
                    text = if (state.batchMultiSnapEnabled && state.queuedPageCount > 0) {
                        "+ Snap Page ${state.queuedPageCount + 1}"
                    } else {
                        "Snap TV (${String.format(Locale.US, "%.1f", state.opticalZoomRatio)}×)"
                    },
                    subLabel = "Frees 48MP before next",
                    onClick = ::triggerShutterCapture,
                    modifier = Modifier.weight(1f),
                    containerColor = TacticalAmber,
                    contentColor = Color.Black
                )

                BigThumbButton(
                    text = "Pick PS5/Xbox/TV",
                    subLabel = "Multi-Page HDR->SDR",
                    onClick = {
                        multiPhotoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.weight(1f),
                    containerColor = SidelineCard,
                    contentColor = Color.White
                )
            }

            state.statusBanner?.let { banner ->
                Text(
                    text = banner,
                    style = MaterialTheme.typography.labelSmall,
                    color = CfbEmerald
                )
            }

            // [W007.5] Visual Quarter-by-Quarter Box-Score & Drive Efficiency Card
            state.boxScoreSummary?.let { box ->
                QuarterBoxScoreVisualCard(summary = box)
            }

            // [W007.6] Picture-Based Annotated Crop Thumbnail & Confidence-Ring Override Cards!
            if (state.stagedRows.isNotEmpty()) {
                val lowConfCount = state.stagedRows.count { it.isLowConfidenceAmberAlert }
                val headerColor = if (lowConfCount > 0) TacticalAmber else CfbEmerald
                Text(
                    text = buildString {
                        append("VISUAL REVIEW QUEUE (${state.stagedRows.size} ROWS • ${state.queuedPageCount.coerceAtLeast(1)} PAGE)")
                        if (lowConfCount > 0) append(" • ⚠️ $lowConfCount AMBER (<78% CONF)")
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = headerColor
                )

                state.stagedRows.forEachIndexed { idx, row ->
                    val isAmberAlert = row.isLowConfidenceAmberAlert
                    val cardBorderColor = if (isAmberAlert) TacticalAmber else CfbEmerald
                    val confPct = (row.confidence * 100f).roundToInt().coerceIn(10, 100)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isAmberAlert) TacticalAmber.copy(alpha = 0.10f) else SidelineCard,
                        border = BorderStroke(if (isAmberAlert) 1.8.dp else 1.dp, cardBorderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            // [W007.6] Picture-based TV crop thumbnail banner + Confidence Ring Gauge!
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SidelineHeroCoverBanner(
                                    imagePath = row.cropThumbnailPath,
                                    title = "${row.positionOrTag} • ${row.primaryLabel}",
                                    subtitleBadge = buildString {
                                        if (isAmberAlert) append("⚠️ VERIFY LOW-CONF • ")
                                        if (row.matchedFbsRival.isNotBlank()) append("FBS: ${row.matchedFbsRival} • ")
                                        if (row.normalizedDevTraitName.isNotBlank()) append("${row.normalizedDevTraitName} • ")
                                        if (row.extractedPitchGrades.isNotEmpty()) append(row.extractedPitchGrades.joinToString("/"))
                                        else append("SPATIAL ROW #${idx + 1}")
                                    },
                                    accentColor = cardBorderColor,
                                    height = 66.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                VisualGaugeRing(
                                    valueText = "$confPct%",
                                    caption = if (isAmberAlert) "Verify" else "Conf",
                                    progressFraction = row.confidence,
                                    ringColor = cardBorderColor,
                                    size = 50.dp
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SidelineTextField(
                                    value = row.primaryLabel,
                                    onValueChange = { onEditRowText(idx, it, row.positionOrTag) },
                                    label = "Name / Team",
                                    modifier = Modifier.weight(1.6f)
                                )
                                SidelineTextField(
                                    value = row.positionOrTag,
                                    onValueChange = { onEditRowText(idx, row.primaryLabel, it) },
                                    label = "Pos",
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                            Text(
                                text = "Metric A: ${row.numericMetricA}  |  Metric B: ${row.numericMetricB}  (${row.rawNotes})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAmberAlert) TacticalAmber else HudMutedText
                            )
                            val stepA = if (state.selectedTarget == OcrScreenTarget.PLAYER_STATS) 10 else 1
                            val stepB = if (state.selectedTarget == OcrScreenTarget.PLAYER_STATS) 1 else 5
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onStepRowMetric(idx, -stepA, 0) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("A −$stepA") }
                                OutlinedButton(
                                    onClick = { onStepRowMetric(idx, stepA, 0) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("A +$stepA") }
                                OutlinedButton(
                                    onClick = { onStepRowMetric(idx, 0, -stepB) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("B −$stepB") }
                                OutlinedButton(
                                    onClick = { onStepRowMetric(idx, 0, stepB) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("B +$stepB") }
                            }
                        }
                    }
                }

                BigThumbButton(
                    text = "Commit All ${state.stagedRows.size} Row(s) -> Room & Spreadsheets",
                    subLabel = "Auto-syncs Player_Game_Stats & Gaming_Dynasty_List",
                    onClick = onCommitStagedRows,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black
                )
            }
        }
    }
}

@Composable
private fun QuarterBoxScoreVisualCard(
    summary: EaSportsMenuSpatialParser.QuarterBoxScoreSummary
) {
    val my = summary.myTeamLine
    val opp = summary.opponentLine
    val totalPts = (my.total + opp.total).coerceAtLeast(1)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SidelineCard,
        border = BorderStroke(1.5.dp, MaddenElectricBlue),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "QUARTER-BY-QUARTER BOX SCORE & DRIVE EFFICIENCY [W007.5]",
                style = MaterialTheme.typography.labelSmall,
                color = MaddenElectricBlue,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "${my.teamName}: Q1 ${my.q1} | Q2 ${my.q2} | Q3 ${my.q3} | Q4 ${my.q4}${if (summary.hasOvertimeColumn) " | OT ${my.ot}" else ""}  =  ${my.total}",
                style = MaterialTheme.typography.bodyMedium,
                color = CfbEmerald,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${opp.teamName}: Q1 ${opp.q1} | Q2 ${opp.q2} | Q3 ${opp.q3} | Q4 ${opp.q4}${if (summary.hasOvertimeColumn) " | OT ${opp.ot}" else ""}  =  ${opp.total}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White
            )
            VisualStatBar(
                label = summary.driveEfficiencyHeadline,
                valueLabel = "${my.total}-${opp.total}",
                fraction = my.total.toFloat() / totalPts.toFloat(),
                barColor = CfbEmerald
            )
        }
    }
}
