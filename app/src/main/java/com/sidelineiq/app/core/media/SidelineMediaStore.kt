package com.sidelineiq.app.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sidelineiq.app.core.designsystem.OledTrueBlack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * [W006.6] Picture-Based Media Manager for Sideline IQ on Android 18:
 * Imports photos selected via the zero-permission Android 18 Photo Picker into internal app storage
 * (`filesDir/sideline_media/`), downsampling to bounded card thumbnails (<= 720px) and immediately
 * recycling transient decode bitmaps so custom Game/Dynasty Cover Art, Team Crests, and Player
 * Trading-Card Headshots persist across reboots & waves while staying strictly under the <14 MB soft limit.
 */
object SidelineMediaStore {

    private const val MAX_CARD_IMAGE_EDGE_PX: Int = 720

    suspend fun importPickerPhotoToInternalMedia(
        context: Context,
        sourceUri: Uri,
        prefix: String
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val mediaDir = File(context.filesDir, "sideline_media").apply { mkdirs() }
            val outFile = File(mediaDir, "${prefix}_${System.currentTimeMillis()}.jpg")

            val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
            val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
                // [W008.6] Force SDR sRGB tone-mapping on Ultra HDR (JPEG_R) and 10-bit HEIC console/TV photos
                runCatching {
                    decoder.setTargetColorSpace(android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB))
                }
                val w = info.size.width
                val h = info.size.height
                val longest = max(w, h)
                if (longest > MAX_CARD_IMAGE_EDGE_PX) {
                    val scale = MAX_CARD_IMAGE_EDGE_PX.toFloat() / longest.toFloat()
                    decoder.setTargetSize(
                        max(1, (w * scale).roundToInt()),
                        max(1, (h * scale).roundToInt())
                    )
                }
            }
            try {
                FileOutputStream(outFile).use { fos ->
                    decoded.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                }
            } finally {
                if (!decoded.isRecycled) {
                    decoded.recycle()
                }
            }
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun loadSavedImageBitmap(filePath: String): ImageBitmap? = withContext(Dispatchers.IO) {
        if (filePath.isBlank()) return@withContext null
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        runCatching {
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.RGB_565 // Half memory footprint for card thumbnails!
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        }.getOrNull()
    }
}

/**
 * Picture-Based Hero Cover Banner for Gaming & Dynasty Save Cards:
 * Shows the user's custom cover photo/screenshot when set, or a rich procedural stadium floodlight &
 * vector shield crest banner so every save card looks like a modern sports broadcast tile.
 */
@Composable
fun SidelineHeroCoverBanner(
    imagePath: String,
    title: String,
    subtitleBadge: String,
    accentColor: Color,
    height: Dp = 94.dp,
    modifier: Modifier = Modifier
) {
    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
        value = SidelineMediaStore.loadSavedImageBitmap(imagePath)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
            .background(OledTrueBlack)
            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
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
            // Procedural Stadium Turf / Floodlight Graphic Mesh + Vector Shield Emblem
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.40f),
                            Color(0xFF0A1422),
                            Color(0xFF05070B)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )
                // Yard-line diagonal stadium stripes
                val step = size.width / 7f
                for (i in 1..6) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.08f),
                        start = Offset(i * step, 0f),
                        end = Offset(i * step - 28f, size.height),
                        strokeWidth = 2f
                    )
                }
                // Vector Shield Crest on right side
                val cx = size.width - 54f
                val cy = size.height * 0.5f
                val shield = Path().apply {
                    moveTo(cx, cy - 30f)
                    lineTo(cx + 26f, cy - 20f)
                    lineTo(cx + 22f, cy + 12f)
                    lineTo(cx, cy + 32f)
                    lineTo(cx - 22f, cy + 12f)
                    lineTo(cx - 26f, cy - 20f)
                    close()
                }
                drawPath(path = shield, color = accentColor.copy(alpha = 0.25f))
                drawPath(path = shield, color = accentColor, style = Stroke(width = 3f))
            }
        }

        // Bottom dark gradient scrim for crisp title legibility over photos
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = subtitleBadge,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
    }
}

/**
 * Picture-Based Circular Player / Recruit / Team Trading-Card Avatar:
 * Renders custom user photo when set, or a glowing neon-ring jersey/position emblem badge.
 */
@Composable
fun SidelineTradingCardAvatar(
    imagePath: String,
    monogramText: String,
    accentColor: Color,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val bitmapState = produceState<ImageBitmap?>(initialValue = null, key1 = imagePath) {
        value = SidelineMediaStore.loadSavedImageBitmap(imagePath)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.34f), Color(0xFF0A0F18))
                )
            )
            .border(2.dp, accentColor, CircleShape),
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
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
