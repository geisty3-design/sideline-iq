package com.sidelineiq.app.feature.tvocr

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sidelineiq.app.core.designsystem.BigThumbButton
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.SidelineCardBorder
import com.sidelineiq.app.core.designsystem.SidelineTextField
import com.sidelineiq.app.core.designsystem.TacticalAmber
import com.sidelineiq.app.core.model.OcrScreenTarget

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

    // Android 18 Photo Picker launcher (handles HEIC/HEIF -> JPEG conversion + inline camera tile)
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

    // Apply 1x / 2x / 5x optical zoom ratio to Pixel 10 Pro XL logical multi-camera
    LaunchedEffect(boundCamera, state.opticalZoomRatio) {
        boundCamera?.cameraControl?.setZoomRatio(state.opticalZoomRatio)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = OledTrueBlack
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Android 18 Memory Compliance Badge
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

            // CameraX Viewfinder with 16:9 TV Framing Guide (Zero Camera1 usage!)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp)),
                color = SidelineCard,
                border = BorderStroke(1.5.dp, TacticalAmber.copy(alpha = 0.7f))
            ) {
                if (hasCameraPermission) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                val previewView = PreviewView(ctx).apply {
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                }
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
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            }
                        )
                        Text(
                            text = "[ ALIGN TV TABLE INSIDE ${state.opticalZoomRatio}× TELEPHOTO FRAME ]",
                            style = MaterialTheme.typography.labelSmall,
                            color = TacticalAmber,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(8.dp)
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
                            text = "Grant CameraX access for 5× Telephoto Couch-to-TV capture, or use Android 18 Photo Picker below (zero permissions needed).",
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

            // 1x / 2x / 5x Optical Zoom Toggle targeting Pixel 10 Pro XL 48 MP 5x Telephoto lens
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1.0f to "1× Wide", 2.0f to "2× Crop", 5.0f to "5× Optical Tele").forEach { (ratio, label) ->
                    val active = state.opticalZoomRatio == ratio
                    OutlinedButton(
                        onClick = { onSelectZoom(ratio) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (active) TacticalAmber else SidelineCard,
                            contentColor = if (active) Color.Black else Color.White
                        ),
                        border = BorderStroke(1.dp, if (active) TacticalAmber else SidelineCardBorder)
                    ) {
                        Text(text = label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Capture + Android 18 Photo Picker Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BigThumbButton(
                    text = "Snap TV (${state.opticalZoomRatio}×)",
                    subLabel = "Auto-free 48MP bitmap",
                    onClick = {
                        if (!hasCameraPermission) {
                            permissionLauncher.launch(Manifest.permission.CAMERA)
                        } else {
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
                    },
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

            // Fast Manual Override Review Cards before committing to Room
            if (state.stagedRows.isNotEmpty()) {
                Text(
                    text = "FAST 1-THUMB OVERRIDE & REVIEW (${state.stagedRows.size} ROWS)",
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onStepRowMetric(idx, -1, 0) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("A −1") }
                                OutlinedButton(
                                    onClick = { onStepRowMetric(idx, 1, 0) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("A +1") }
                                OutlinedButton(
                                    onClick = { onStepRowMetric(idx, 0, -5) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("B −5") }
                                OutlinedButton(
                                    onClick = { onStepRowMetric(idx, 0, 5) },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("B +5") }
                            }
                        }
                    }
                }

                BigThumbButton(
                    text = "Commit Extracted Rows to Room DB",
                    onClick = onCommitStagedRows,
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = CfbEmerald,
                    contentColor = Color.Black
                )
            }
        }
    }
}
