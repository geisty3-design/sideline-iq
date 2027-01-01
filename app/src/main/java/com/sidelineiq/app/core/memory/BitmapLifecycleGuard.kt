package com.sidelineiq.app.core.memory

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.camera.core.ImageProxy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Enforces Android 18 (API 38) per-process background soft memory limits on the Pixel 10 Pro XL.
 *
 * Rules enforced:
 * 1. Never retain full 48 MP / 12 MP CameraX bitmaps in heap across frames or after OCR parsing.
 * 2. Always downsample incoming Photo Picker / CameraX images to <= [MAX_OCR_LONG_EDGE_PX] (1920 px).
 * 3. Guarantee [Bitmap.recycle] and [ImageProxy.close] inside `finally` blocks, using lock-free atomics
 *    (zero `synchronized` locks on value-based classes per API 38 ART verification rules).
 * 4. Respond to [ComponentCallbacks2.TRIM_MEMORY_BACKGROUND] and [ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW]
 *    instead of deprecated `TRIM_MEMORY_UI_HIDDEN` triggers.
 */
object BitmapLifecycleGuard {

    const val MAX_OCR_LONG_EDGE_PX: Int = 1920
    private const val SOFT_LIMIT_TRANSIENT_BUDGET_BYTES: Long = 16L * 1024L * 1024L // 16 MB transient cap

    private val activeBitmapCount = AtomicInteger(0)
    private val activeTransientBytes = AtomicLong(0L)

    data class MemoryHealthSnapshot(
        val activeBitmaps: Int = 0,
        val activeBytes: Long = 0L,
        val lastReleasedBytes: Long = 0L,
        val totalFramesRecycled: Int = 0,
        val trimEventsHandled: Int = 0,
        val softLimitCompliant: Boolean = true
    )

    private val _health = MutableStateFlow(MemoryHealthSnapshot())
    val health: StateFlow<MemoryHealthSnapshot> = _health.asStateFlow()

    /**
     * Configures [ImageDecoder] to decode a bounded software bitmap suitable for CPU/NPU OCR
     * without allocating oversized GPU hardware buffers.
     */
    fun configureBoundedOcrDecode(
        decoder: ImageDecoder,
        info: ImageDecoder.ImageInfo
    ) {
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = false
        val width = info.size.width
        val height = info.size.height
        val longest = max(width, height)
        if (longest > MAX_OCR_LONG_EDGE_PX) {
            val scale = MAX_OCR_LONG_EDGE_PX.toFloat() / longest.toFloat()
            val targetW = max(1, (width * scale).roundToInt())
            val targetH = max(1, (height * scale).roundToInt())
            decoder.setTargetSize(targetW, targetH)
        }
    }

    /**
     * Runs [ocrBlock] against [bitmap] and unconditionally recycles [bitmap] on completion or cancellation.
     */
    suspend fun <T> useOcrBitmap(
        bitmap: Bitmap,
        ocrBlock: suspend (Bitmap) -> T
    ): T {
        val byteCount = bitmap.allocationByteCount.toLong()
        val nowActive = activeBitmapCount.incrementAndGet()
        val nowBytes = activeTransientBytes.addAndGet(byteCount)
        _health.update {
            it.copy(
                activeBitmaps = nowActive,
                activeBytes = nowBytes,
                softLimitCompliant = nowBytes <= SOFT_LIMIT_TRANSIENT_BUDGET_BYTES
            )
        }
        return try {
            ocrBlock(bitmap)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
            val remCount = activeBitmapCount.decrementAndGet().coerceAtLeast(0)
            val remBytes = activeTransientBytes.addAndGet(-byteCount).coerceAtLeast(0L)
            _health.update {
                it.copy(
                    activeBitmaps = remCount,
                    activeBytes = remBytes,
                    lastReleasedBytes = byteCount,
                    totalFramesRecycled = it.totalFramesRecycled + 1,
                    softLimitCompliant = remBytes <= SOFT_LIMIT_TRANSIENT_BUDGET_BYTES
                )
            }
        }
    }

    /**
     * Wraps a CameraX [ImageProxy] capture, downsampling to [MAX_OCR_LONG_EDGE_PX], closing the native
     * camera plane buffer immediately before running cloud/local inference, and recycling the bitmap after OCR.
     */
    suspend fun <T> useImageProxyForOcr(
        imageProxy: ImageProxy,
        ocrBlock: suspend (Bitmap) -> T
    ): T {
        val scaledBitmap: Bitmap = try {
            val raw = imageProxy.toBitmap()
            val longest = max(raw.width, raw.height)
            if (longest > MAX_OCR_LONG_EDGE_PX) {
                val ratio = MAX_OCR_LONG_EDGE_PX.toFloat() / longest.toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    max(1, (raw.width * ratio).roundToInt()),
                    max(1, (raw.height * ratio).roundToInt()),
                    true
                )
                if (scaled !== raw && !raw.isRecycled) {
                    raw.recycle()
                }
                scaled
            } else {
                raw
            }
        } finally {
            // Release Camera2/CameraX hardware surface buffer immediately
            imageProxy.close()
        }
        return useOcrBitmap(scaledBitmap, ocrBlock)
    }

    /**
     * Invoked from `Application.onTrimMemory(level)` on Android 18 soft-limit notifications.
     * Deliberately ignores `TRIM_MEMORY_UI_HIDDEN` (deprecated pattern for memory cleanup in Android 18).
     */
    fun onAndroid18TrimMemory(level: Int, onPurgeCaches: () -> Unit = {}) {
        val shouldTrim = level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level == ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
        if (shouldTrim) {
            onPurgeCaches()
            _health.update {
                it.copy(
                    trimEventsHandled = it.trimEventsHandled + 1,
                    softLimitCompliant = activeTransientBytes.get() <= SOFT_LIMIT_TRANSIENT_BUDGET_BYTES
                )
            }
        }
    }
}
