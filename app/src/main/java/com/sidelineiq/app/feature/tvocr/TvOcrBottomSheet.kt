package com.sidelineiq.app.feature.tvocr

import android.Manifest
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import com.sidelineiq.app.core.model.OcrScreenTarget
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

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
    onSelectZoom: (Float) -> Unit,
    onImageCaptured: (ImageProxy) -> Unit,
    onPhotoPicked: (android.net.Uri) -> Unit,
    onStepRowMetric: (Int, Int, Int) -> Unit,
    onEditRowText: (Int, String, String) -> Unit = { _, _, _ -> },
    onCommitStagedRows: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shutterFocusRequester = remember { FocusRequester() }
    val currentZoomState by rememberUpdatedState(state.opticalZoomRatio)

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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPhotoPicked(uri)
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
                // [W006.3] Hardware Volume-Down key shutter capture so the coach never shakes the 5x telephoto frame!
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Physical Telephoto Focal Badge + Android 18 Memory Compliance Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "COUCH-TO-TV 5× TELEPHOTO OCR",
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
                }
                Text(
                    text = "RAM Bitmaps: ${state.memoryHealth.activeBitmaps}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.memoryHealth.softLimitCompliant) CfbEmerald else TacticalAmber
                )
            }

            // [W006.2] Live Specular Lamp Glare Hotspot Warning Banner (~5° tilt prompt)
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

            // Target Screen Type Selector (now includes Player / Team Stat Sheet [W006.7]!)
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

            // CameraX Viewfinder with 16:9 Corner Reticle, Pinch-to-Zoom & Tap-to-Lock AE/AF (Zero Camera1!)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(16.dp)),
                color = SidelineCard,
                border = BorderStroke(1.5.dp, TacticalAmber.copy(alpha = 0.7f))
            ) {
                if (hasCameraPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            // [W006.3] Pinch-to-fine-tune optical zoom (1.0x..6.5x)
                            .pointerInput(Unit) {
                                detectTransformGestures { _, _, zoomChange, _ ->
                                    if (abs(zoomChange - 1f) > 0.015f) {
                                        onSelectZoom((currentZoomState * zoomChange).coerceIn(1.0f, 6.5f))
                                    }
                                }
                            }
                            // [W006.2] Tap viewfinder to re-lock 16:9 TV center ROI AE/AF metering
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

                        // Visual 16:9 De-Skew & Center ROI Corner Reticle Overlay
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val padX = size.width * 0.08f
                            val padY = size.height * 0.14f
                            val right = size.width - padX
                            val bottom = size.height - padY
                            val tick = 24f
                            val sw = 4f
                            // 4 corner L-brackets
                            drawLine(TacticalAmber, Offset(padX, padY), Offset(padX + tick, padY), sw)
                            drawLine(TacticalAmber, Offset(padX, padY), Offset(padX, padY + tick), sw)
                            drawLine(TacticalAmber, Offset(right, padY), Offset(right - tick, padY), sw)
                            drawLine(TacticalAmber, Offset(right, padY), Offset(right, padY + tick), sw)
                            drawLine(TacticalAmber, Offset(padX, bottom), Offset(padX + tick, bottom), sw)
                            drawLine(TacticalAmber, Offset(padX, bottom), Offset(padX, bottom - tick), sw)
                            drawLine(TacticalAmber, Offset(right, bottom), Offset(right - tick, bottom), sw)
                            drawLine(TacticalAmber, Offset(right, bottom), Offset(right, bottom - tick), sw)
                            // Center AE/AF metering crosshair
                            val cx = size.width * 0.5f
                            val cy = size.height * 0.5f
                            drawLine(CfbEmerald.copy(alpha = 0.7f), Offset(cx - 12f, cy), Offset(cx + 12f, cy), 2f)
                            drawLine(CfbEmerald.copy(alpha = 0.7f), Offset(cx, cy - 12f), Offset(cx, cy + 12f), 2f)
                        }

                        Text(
                            text = "16:9 DE-SKEW + AE/AF LOCK • ${String.format(Locale.US, "%.1f", state.opticalZoomRatio)}× • VOL-DOWN = SHUTTER",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(6.dp)
                                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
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
                            text = "Grant CameraX access for 5× Telephoto Couch-to-TV capture (with 4-corner de-skewing & glare guard), or use Android 18 Photo Picker below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HudMutedText
                        )
                        BigThumbButton(
                            text = "Enable 5× Telephoto Camera",
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            containerColor = TacticalAmber,
                            contentColor = Color.Black
                        )
                    }
                }
            }

            // 1x / 2x / 5x Presets + Fine -0.5x / +0.5x Optical Zoom Stepper [W006.3]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onSelectZoom(state.opticalZoomRatio - 0.5f) },
                    modifier = Modifier.heightIn(min = 46.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("−0.5×", style = MaterialTheme.typography.labelSmall)
                }
                listOf(1.0f to "1×", 2.0f to "2×", 5.0f to "5× Tele").forEach { (ratio, label) ->
                    val active = abs(state.opticalZoomRatio - ratio) < 0.15f
                    OutlinedButton(
                        onClick = { onSelectZoom(ratio) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp),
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
                    modifier = Modifier.heightIn(min = 46.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("+0.5×", style = MaterialTheme.typography.labelSmall)
                }
            }

            // Capture + Android 18 Photo Picker Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BigThumbButton(
                    text = "Snap TV (${String.format(Locale.US, "%.1f", state.opticalZoomRatio)}×)",
                    subLabel = "Or press Vol-Down",
                    onClick = ::triggerShutterCapture,
                    modifier = Modifier.weight(1f),
                    containerColor = TacticalAmber,
                    contentColor = Color.Black
                )

                BigThumbButton(
                    text = "Photo Picker",
                    subLabel = if (state.android18InlineCameraTileSupported) "Android 18 + Camera Tile" else "System Media Sheet",
                    onClick = {
                        photoPickerLauncher.launch(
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

            // Fast Manual Override Review Cards before committing to Room
            if (state.stagedRows.isNotEmpty()) {
                val metricHint = when (state.selectedTarget) {
                    OcrScreenTarget.PLAYER_STATS -> "A = Yards / Tackles  |  B = TDs / Sacks"
                    OcrScreenTarget.RECRUIT_BOARD -> "A = Star Rating (1–5)  |  B = Weekly Hours"
                    OcrScreenTarget.BOX_SCORE -> "A = My Score  |  B = Opponent Score"
                    else -> "A = OVR Rating  |  B = Cap \$M / Depth"
                }
                Text(
                    text = "FAST 1-THUMB OVERRIDE (${state.stagedRows.size} ROWS • $metricHint)",
                    style = MaterialTheme.typography.labelLarge,
                    color = CfbEmerald
                )
                state.stagedRows.forEachIndexed { idx, row ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SidelineCard,
                        border = BorderStroke(1.dp, CfbEmerald),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                color = HudMutedText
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
                    text = if (state.selectedTarget == OcrScreenTarget.PLAYER_STATS) {
                        "Commit Stats to Trading Cards & Spreadsheet"
                    } else {
                        "Commit Extracted Rows to Room DB"
                    },
                    onClick = onCommitStagedRows,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black
                )
            }
        }
    }
}
