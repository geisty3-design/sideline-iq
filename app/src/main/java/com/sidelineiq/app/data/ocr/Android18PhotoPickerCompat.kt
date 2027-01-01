package com.sidelineiq.app.data.ocr

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.view.SurfaceControlViewHost
import android.view.SurfaceView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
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
import com.sidelineiq.app.core.designsystem.BigThumbButton
import com.sidelineiq.app.core.designsystem.CfbEmerald
import com.sidelineiq.app.core.designsystem.HudMutedText
import com.sidelineiq.app.core.designsystem.MaddenElectricBlue
import com.sidelineiq.app.core.designsystem.SidelineCard
import com.sidelineiq.app.core.designsystem.TacticalAmber
import java.lang.reflect.Proxy
import java.util.concurrent.Executor
import kotlin.math.abs

/**
 * Wave 008 — Android 18 (API 38) Embedded Photo Picker & Scoped Console/HDR Media Bridge:
 * - [W008.1] Embeds `EmbeddedPhotoPickerSession` SurfacePackage inside the bottom 60% thumb sheet on API 38
 * - [W008.2] Restricts tabs via `setAllowedNavigationTabs` to `NAV_TAB_PHOTOS` and `NAV_TAB_COLLECTIONS`
 * - [W008.3] Routes `EmbeddedPhotoPickerClient.onCameraButtonClicked()` straight to `5.0×` CameraX viewfinder
 * - [W008.4] Hides expanded search chrome via `setSearchBarVisibleInExpandedMode(false)`
 * - [W008.5] Detects PS5 / Xbox Series X 16:9 capture-app screenshots synced to Google Photos
 * - [W008.6] Pairs with SDR `sRGB` software tone-mapping for Ultra HDR (`JPEG_R`) and 10-bit HEIC
 */
object Android18PhotoPickerCompat {

    @Immutable
    data class EmbeddedPickerConfigAudit(
        val maxSelectionLimit: Int,
        val cameraButtonEnabled: Boolean,
        val searchBarVisibleInExpandedMode: Boolean,
        val allowedTabs: List<String>
    )

    @Immutable
    data class ConsoleMediaClassification(
        val isDirect16x9ConsoleScreenshot: Boolean,
        val isUltraHdrOrWideGamutInput: Boolean,
        val skipPerspectiveWarp: Boolean,
        val sourceBadge: String
    )

    fun isAndroid18OrPreview(): Boolean =
        Build.VERSION.SDK_INT >= 38 || Build.VERSION.CODENAME.equals("Dev", ignoreCase = true)

    fun expectedWave008ConfigAudit(maxSelectionLimit: Int = 4): EmbeddedPickerConfigAudit =
        EmbeddedPickerConfigAudit(
            maxSelectionLimit = maxSelectionLimit,
            cameraButtonEnabled = true,
            searchBarVisibleInExpandedMode = false,
            allowedTabs = listOf("NAV_TAB_PHOTOS", "NAV_TAB_COLLECTIONS")
        )

    /**
     * [W008.5] & [W008.6] Classifies PS5 / Xbox Series X direct 16:9 capture-app screenshots
     * (`3840x2160`, `2560x1440`, `1920x1080`) and Ultra HDR (`JPEG_R`) / 10-bit HEIC inputs.
     */
    fun classifyPickerMediaSource(
        mimeType: String?,
        width: Int,
        height: Int,
        wasWideGamutOrHdr: Boolean
    ): ConsoleMediaClassification {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        val aspect = safeW.toDouble() / safeH.toDouble()
        val isExact16x9 = safeW >= 1280 && abs(aspect - (16.0 / 9.0)) <= 0.022
        val mimeLower = mimeType.orEmpty().lowercase()
        val isHeicOrHdrMime = mimeLower.contains("heic") || mimeLower.contains("heif") || wasWideGamutOrHdr

        val badge = buildString {
            if (isExact16x9) {
                append("PS5/Xbox 16:9 Capture")
            } else {
                append("Photo Picker Frame")
            }
            if (isHeicOrHdrMime) {
                append(" • HDR/HEIC->SDR Tone-Mapped")
            }
        }

        return ConsoleMediaClassification(
            isDirect16x9ConsoleScreenshot = isExact16x9,
            isUltraHdrOrWideGamutInput = isHeicOrHdrMime,
            // Direct 16:9 console screenshots have zero couch perspective distortion!
            skipPerspectiveWarp = isExact16x9,
            sourceBadge = badge
        )
    }

    /**
     * Builds an `android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo` on Android 18 (API 38+):
     * - [W008.2] `setAllowedNavigationTabs([NAV_TAB_PHOTOS, NAV_TAB_COLLECTIONS])`
     * - [W008.3] `setCameraButtonEnabled(true)`
     * - [W008.4] `setSearchBarVisibleInExpandedMode(false)`
     */
    fun createEmbeddedPickerFeatureInfoOrNull(
        maxSelectionLimit: Int = 4,
        accentColorArgb: Long = 0xFFF59E0BL
    ): Any? {
        if (!isAndroid18OrPreview()) return null
        return runCatching {
            val featureClass = Class.forName("android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo")
            val builderClass = Class.forName("android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo\$Builder")
            val builder = builderClass.getDeclaredConstructor().newInstance()

            runCatching {
                builderClass.getMethod("setMaxSelectionLimit", Int::class.javaPrimitiveType)
                    .invoke(builder, maxSelectionLimit)
            }
            runCatching {
                builderClass.getMethod("setAccentColor", Long::class.javaPrimitiveType)
                    .invoke(builder, accentColorArgb)
            }
            // [W008.3] Android 18 inline camera tile inside Embedded Photo Picker grid
            runCatching {
                builderClass.getMethod("setCameraButtonEnabled", Boolean::class.javaPrimitiveType)
                    .invoke(builder, true)
            }
            // [W008.4] Hide expanded search chrome to preserve one-handed bottom 60% thumb ergonomics
            runCatching {
                builderClass.getMethod("setSearchBarVisibleInExpandedMode", Boolean::class.javaPrimitiveType)
                    .invoke(builder, false)
            }
            // [W008.2] Restrict tabs to NAV_TAB_PHOTOS and NAV_TAB_COLLECTIONS
            runCatching {
                val photosTab = runCatching { featureClass.getField("NAV_TAB_PHOTOS").get(null) }.getOrNull()
                val collectionsTab = runCatching { featureClass.getField("NAV_TAB_COLLECTIONS").get(null) }.getOrNull()
                if (photosTab != null && collectionsTab != null) {
                    val tabsList = listOf(photosTab, collectionsTab)
                    builderClass.methods.firstOrNull { it.name == "setAllowedNavigationTabs" }
                        ?.invoke(builder, tabsList)
                }
            }

            builderClass.getMethod("build").invoke(builder)
        }.getOrNull()
    }

    /**
     * [W008.1] & [W008.3] Opens an Android 18 `EmbeddedPhotoPickerSession` bound to [surfaceView]
     * and wires `EmbeddedPhotoPickerClient.onCameraButtonClicked()` straight to [onInlineCameraTileClicked].
     * Returns an `AutoCloseable` session handle when the API 38 system service attaches, or `null` for fallback.
     */
    @Suppress("UNCHECKED_CAST")
    fun openEmbeddedPhotoPickerSessionOrNull(
        context: Context,
        surfaceView: SurfaceView,
        maxSelectionLimit: Int = 4,
        onUrisSelected: (List<Uri>) -> Unit,
        onInlineCameraTileClicked: () -> Unit,
        onProviderUnavailable: () -> Unit
    ): AutoCloseable? {
        if (!isAndroid18OrPreview()) return null
        val featureInfo = createEmbeddedPickerFeatureInfoOrNull(maxSelectionLimit) ?: return null
        val hostToken: IBinder = surfaceView.hostToken ?: return null

        return runCatching {
            val factoryClass = Class.forName("android.widget.photopicker.EmbeddedPhotoPickerProviderFactory")
            val providerClass = Class.forName("android.widget.photopicker.EmbeddedPhotoPickerProvider")
            val clientInterface = Class.forName("android.widget.photopicker.EmbeddedPhotoPickerClient")
            val featureClass = Class.forName("android.widget.photopicker.EmbeddedPhotoPickerFeatureInfo")

            val provider = factoryClass.getMethod("create", Context::class.java).invoke(null, context)
            val mainExecutor = ContextCompat.getMainExecutor(context)
            var activeSessionRef: Any? = null

            val clientProxy = Proxy.newProxyInstance(
                clientInterface.classLoader,
                arrayOf(clientInterface)
            ) { _, method, args ->
                when (method.name) {
                    "onSessionOpened" -> {
                        val session = args?.firstOrNull()
                        activeSessionRef = session
                        val pkg = runCatching {
                            session?.javaClass?.getMethod("getSurfacePackage")?.invoke(session)
                                as? SurfaceControlViewHost.SurfacePackage
                        }.getOrNull()
                        if (pkg != null) {
                            surfaceView.setZOrderOnTop(true)
                            surfaceView.setChildSurfacePackage(pkg)
                        }
                        null
                    }
                    "onUriPermissionGranted" -> {
                        val uris = (args?.firstOrNull() as? List<*>)?.filterIsInstance<Uri>().orEmpty()
                        if (uris.isNotEmpty()) {
                            onUrisSelected(uris)
                        }
                        null
                    }
                    // [W008.3] Inline Camera tile inside Android 18 Embedded Photo Picker jumps straight to 5x CameraX!
                    "onCameraButtonClicked" -> {
                        onInlineCameraTileClicked()
                        null
                    }
                    "onSessionError" -> {
                        onProviderUnavailable()
                        null
                    }
                    "equals" -> false
                    "hashCode" -> System.identityHashCode(this)
                    "toString" -> "SidelineIqEmbeddedPhotoPickerClient"
                    else -> null
                }
            }

            val displayId = surfaceView.display?.displayId ?: 0
            val w = surfaceView.width.coerceAtLeast(640)
            val h = surfaceView.height.coerceAtLeast(420)

            val openMethod = providerClass.getMethod(
                "openSession",
                IBinder::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                featureClass,
                Executor::class.java,
                clientInterface
            )
            openMethod.invoke(provider, hostToken, displayId, w, h, featureInfo, mainExecutor, clientProxy)

            AutoCloseable {
                runCatching {
                    activeSessionRef?.let { sess ->
                        sess.javaClass.getMethod("close").invoke(sess)
                    }
                }
            }
        }.onFailure {
            onProviderUnavailable()
        }.getOrNull()
    }
}

/**
 * [W008.1]–[W008.5] Bottom-60% Embedded Android 18 Photo Picker Panel with `NAV_TAB_PHOTOS` +
 * `NAV_TAB_COLLECTIONS`, hidden expanded search chrome, `onCameraButtonClicked()` -> `5.0×` CameraX routing,
 * and zero-permission PS5 / Xbox Series X Google Photos screenshot multi-select fallback.
 */
@Composable
fun Android18EmbeddedPhotoPickerPanel(
    onUrisPicked: (List<Uri>) -> Unit,
    onSwitchTo5xCameraViewfinder: () -> Unit,
    onLaunchSystemMultiPhotoPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isApi38 = remember { Android18PhotoPickerCompat.isAndroid18OrPreview() }
    var embeddedAttached by remember { mutableStateOf(isApi38) }
    var sessionHandle by remember { mutableStateOf<AutoCloseable?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { sessionHandle?.close() }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(206.dp)
            .clip(RoundedCornerShape(16.dp)),
        color = SidelineCard,
        border = BorderStroke(1.5.dp, MaddenElectricBlue)
    ) {
        if (embeddedAttached) {
            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        SurfaceView(ctx).apply {
                            post {
                                val opened = Android18PhotoPickerCompat.openEmbeddedPhotoPickerSessionOrNull(
                                    context = ctx,
                                    surfaceView = this,
                                    maxSelectionLimit = 4,
                                    onUrisSelected = onUrisPicked,
                                    onInlineCameraTileClicked = onSwitchTo5xCameraViewfinder,
                                    onProviderUnavailable = { embeddedAttached = false }
                                )
                                if (opened == null) {
                                    embeddedAttached = false
                                } else {
                                    sessionHandle = opened
                                }
                            }
                        }
                    }
                )
                Text(
                    text = "ANDROID 18 EMBEDDED PICKER • PHOTOS & COLLECTIONS • CAMERA TILE -> 5× TELE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaddenElectricBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(6.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "PS5 / XBOX CAPTURE & ULTRA-HDR PHOTO PICKER (ZERO PERMISSIONS)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaddenElectricBlue,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Import synced PS5 / Xbox Series X 16:9 screenshots or Ultra HDR / 10-bit HEIC TV shots (auto SDR sRGB tone-mapped • Search bar hidden for 1-thumb reach).",
                        style = MaterialTheme.typography.labelSmall,
                        color = HudMutedText
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BigThumbButton(
                        text = "Pick Screenshots (Up to 4)",
                        subLabel = "Photos & Collections",
                        onClick = onLaunchSystemMultiPhotoPicker,
                        modifier = Modifier.weight(1.2f),
                        containerColor = MaddenElectricBlue,
                        contentColor = Color.Black
                    )
                    BigThumbButton(
                        text = "5× Camera Tile",
                        subLabel = "Live Telephoto",
                        onClick = onSwitchTo5xCameraViewfinder,
                        modifier = Modifier.weight(0.9f),
                        containerColor = TacticalAmber,
                        contentColor = Color.Black
                    )
                }
                Text(
                    text = "✓ Auto-purges cacheDir/tv_ocr/ scratch crops older than 60s [W008.7]",
                    style = MaterialTheme.typography.labelSmall,
                    color = CfbEmerald
                )
            }
        }
    }
}
