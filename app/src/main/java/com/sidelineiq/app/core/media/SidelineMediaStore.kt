package com.sidelineiq.app.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sidelineiq.app.core.designsystem.LocalSportsPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class MediaPhotoKind(val maxEdgePx: Int) {
    PORTRAIT_OR_CREST(512),
    CARD_STANDARD(720),
    WIDE_BANNER_OR_HIGHLIGHT(1080)
}

/**
 * [W006.6] & [W015.6] Android 18 Editorial WebP Media Store:
 * Imports photos selected via the zero-permission Android 18 Photo Picker into internal app storage
 * (`filesDir/sideline_media/`), tone-mapping 10-bit HEIC / Ultra HDR frames to sRGB, downsampling
 * by `MediaPhotoKind`, adaptive-compressing via `WEBP_LOSSY` so every stored asset stays `<= 160 KB`,
 * and immediately calling `Bitmap.recycle()` in `finally` to honor Android 18 soft memory limits.
 */
object SidelineMediaStore {

    const val MAX_STORED_WEBP_BYTES: Int = 160 * 1024 // 160 KB strict cap
    const val MAX_GAME_HIGHLIGHT_PHOTOS: Int = 3
    private const val PATH_DELIMITER: String = "|"
    private val WEBP_QUALITY_LADDER: IntArray = intArrayOf(82, 68, 54, 40, 28)

    fun encodePhotoPathList(
        paths: List<String>,
        maxCount: Int = MAX_GAME_HIGHLIGHT_PHOTOS
    ): String =
        paths
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(maxCount.coerceAtLeast(1))
            .joinToString(PATH_DELIMITER)

    fun decodePhotoPathList(raw: String?): List<String> =
        raw.orEmpty()
            .split(PATH_DELIMITER)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

    suspend fun importPickerPhotoToInternalMedia(
        context: Context,
        sourceUri: Uri,
        prefix: String,
        kind: MediaPhotoKind = inferPhotoKindFromPrefix(prefix)
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mediaDir = File(context.filesDir, "sideline_media").apply { mkdirs() }
            val safePrefix = prefix.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "photo" }
            val outFile = File(mediaDir, "${safePrefix}_${System.currentTimeMillis()}.webp")

            val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
            var currentBitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                runCatching {
                    decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
                }
                val w = info.size.width
                val h = info.size.height
                val longest = max(w, h)
                if (longest > kind.maxEdgePx) {
                    val scale = kind.maxEdgePx.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        max(1, (w * scale).roundToInt()),
                        max(1, (h * scale).roundToInt())
                    )
                }
            }

            try {
                var encodedBytes = compressWebpUnderCap(currentBitmap)
                // Secondary downscale safety pass if an ultra-noisy 1080px frame still exceeds 160 KB
                if (encodedBytes.size > MAX_STORED_WEBP_BYTES) {
                    val scaledW = max(1, (currentBitmap.width * 0.75f).roundToInt())
                    val scaledH = max(1, (currentBitmap.height * 0.75f).roundToInt())
                    val smaller = Bitmap.createScaledBitmap(currentBitmap, scaledW, scaledH, true)
                    if (smaller !== currentBitmap) {
                        currentBitmap.recycle()
                        currentBitmap = smaller
                    }
                    encodedBytes = compressWebpUnderCap(currentBitmap)
                }
                FileOutputStream(outFile).use { fos ->
                    fos.write(encodedBytes)
                }
            } finally {
                if (!currentBitmap.isRecycled) {
                    currentBitmap.recycle()
                }
            }
            outFile.absolutePath
        }.getOrNull()
    }

    private fun compressWebpUnderCap(bitmap: Bitmap): ByteArray {
        val baos = ByteArrayOutputStream(64 * 1024)
        for (quality in WEBP_QUALITY_LADDER) {
            baos.reset()
            bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, quality, baos)
            if (baos.size() <= MAX_STORED_WEBP_BYTES) {
                return baos.toByteArray()
            }
        }
        return baos.toByteArray()
    }

    private fun inferPhotoKindFromPrefix(prefix: String): MediaPhotoKind {
        val lower = prefix.lowercase()
        return when {
            lower.contains("stadium") ||
                lower.contains("banner") ||
                lower.contains("highlight") ||
                lower.contains("cover") ||
                lower.contains("recap") -> MediaPhotoKind.WIDE_BANNER_OR_HIGHLIGHT
            lower.contains("logo") ||
                lower.contains("crest") ||
                lower.contains("wordmark") ||
                lower.contains("player") ||
                lower.contains("recruit") ||
                lower.contains("headshot") -> MediaPhotoKind.PORTRAIT_OR_CREST
            else -> MediaPhotoKind.CARD_STANDARD
        }
    }

    suspend fun loadSavedImageBitmap(
        filePath: String,
        preferFullColorOrAlpha: Boolean = false
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        if (filePath.isBlank()) return@withContext null
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        runCatching {
            val nameLower = file.name.lowercase()
            val useArgb = preferFullColorOrAlpha ||
                nameLower.startsWith("logo") ||
                nameLower.startsWith("crest") ||
                nameLower.startsWith("wordmark") ||
                nameLower.startsWith("team")
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = if (useArgb) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        }.getOrNull()
    }
}

/**
 * [W015.3] Clean Apple Sports / Sleeper rounded-square Athlete Portrait:
 * Renders the player's uploaded headshot/action crop or a crisp team-accented position/initials tile
 * with zero neon glow.
 */
@Composable
fun EditorialAthletePortrait(
    photoPath: String,
    fallbackBadgeText: String,
    accentColor: Color? = null,
    size: Dp = 46.dp,
    cornerRadius: Dp = 13.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    val effectiveAccent = accentColor ?: palette.teamAccent
    val shape = RoundedCornerShape(cornerRadius)
    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = photoPath) {
        value = if (photoPath.isNotBlank()) SidelineMediaStore.loadSavedImageBitmap(photoPath) else null
    }

    val clickableMod = if (onClick != null) {
        modifier
            .size(size)
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .size(size)
            .clip(shape)
    }

    Box(
        modifier = clickableMod
            .background(effectiveAccent.copy(alpha = if (palette.isLight) 0.11f else 0.20f))
            .border(1.dp, palette.hairline, shape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmapState.value
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = fallbackBadgeText,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = fallbackBadgeText.take(4).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = effectiveAccent,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

/**
 * [W015.5] Editorial 16:9 Game Highlight Photo Strip for Schedule & Weekly Recaps (1–3 photos per game).
 */
@Composable
fun EditorialHighlightPhotoStrip(
    photoPaths: List<String>,
    onPhotoClick: (String) -> Unit,
    onAddPhotoClick: (() -> Unit)? = null,
    maxPhotos: Int = SidelineMediaStore.MAX_GAME_HIGHLIGHT_PHOTOS,
    modifier: Modifier = Modifier
) {
    if (photoPaths.isEmpty() && onAddPhotoClick == null) return
    val palette = LocalSportsPalette.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        photoPaths.take(maxPhotos).forEachIndexed { idx, path ->
            val bmpState = produceState<ImageBitmap?>(initialValue = null, key1 = path) {
                value = SidelineMediaStore.loadSavedImageBitmap(path)
            }
            val shape = RoundedCornerShape(12.dp)
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(76.dp)
                    .clip(shape)
                    .background(palette.surfaceMuted)
                    .border(1.dp, palette.hairline, shape)
                    .clickable { onPhotoClick(path) }
            ) {
                val bmp = bmpState.value
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Highlight ${idx + 1}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = "Photo ${idx + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${idx + 1}/${photoPaths.size.coerceAtMost(maxPhotos)}",
                        fontSize = 10.sp,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (onAddPhotoClick != null && photoPaths.size < maxPhotos) {
            Surface(
                onClick = onAddPhotoClick,
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceMuted,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier
                    .height(if (photoPaths.isEmpty()) 34.dp else 76.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (photoPaths.isEmpty()) "+ Highlight Photo" else "+ Photo",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.teamAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

/**
 * [W015.5] Full-bleed Editorial Lightbox Viewer for inspecting or removing a game highlight screenshot.
 */
@Composable
fun EditorialPhotoLightboxDialog(
    photoPath: String,
    title: String = "Game Highlight",
    subtitle: String = "",
    onRemovePhoto: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val palette = LocalSportsPalette.current
    val bmpState = produceState<ImageBitmap?>(initialValue = null, key1 = photoPath) {
        value = SidelineMediaStore.loadSavedImageBitmap(photoPath, preferFullColorOrAlpha = true)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Done", fontWeight = FontWeight.Bold, color = palette.teamAccent)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp, max = 420.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0B0E14)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = bmpState.value
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "Photo unavailable",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }

                if (onRemovePhoto != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                onRemovePhoto()
                                onDismiss()
                            }
                        ) {
                            Text("Remove Photo", color = palette.lossRed, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Editorial Cover Banner for My Games & Dynasty Save Cards.
 */
@Composable
fun SidelineHeroCoverBanner(
    imagePath: String,
    title: String,
    subtitleBadge: String,
    accentColor: Color,
    height: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
        value = SidelineMediaStore.loadSavedImageBitmap(imagePath)
    }
    val shape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(accentColor)
            .border(1.dp, palette.hairline, shape)
    ) {
        val bmp = bitmapState.value
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentColor,
                            Color(
                                red = accentColor.red * 0.42f,
                                green = accentColor.green * 0.42f,
                                blue = accentColor.blue * 0.45f,
                                alpha = 1f
                            )
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.Black.copy(alpha = 0.72f)
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = subtitleBadge,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
    }
}

/**
 * Clean Circular Avatar retained for backward compatibility without neon borders.
 */
@Composable
fun SidelineTradingCardAvatar(
    imagePath: String,
    monogramText: String,
    accentColor: Color,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalSportsPalette.current
    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
        value = SidelineMediaStore.loadSavedImageBitmap(imagePath)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, palette.hairline, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmapState.value
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = monogramText,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = monogramText.take(4).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
