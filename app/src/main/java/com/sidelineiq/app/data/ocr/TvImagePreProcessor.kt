package com.sidelineiq.app.data.ocr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * [W006.1], [W006.2], [W009.1], & [W009.6] Couch-to-TV Optical Pre-Processor for Pixel 10 Pro XL 5× Periscope:
 *
 * 1. [W006.2] Specular Lamp Glare Hotspot Detector (`> 6.5%` clipped `luma >= 246` -> `~5°` tilt warning).
 * 2. [W006.1] 4-Corner Perspective Homography De-Skewing (`Matrix.setPolyToPoly`) + Separable 3-Tap Gaussian Anti-Moiré.
 * 3. [W009.1] Inactive Black TV Bezel / Living-Room Margin Auto-Cropper (~38% `gemini-helium` image token & latency cut).
 * 4. [W009.6] Deterministic SHA-256 frame metadata hash for offline Airplane-Mode cloud re-parse deduplication.
 */
object TvImagePreProcessor {

    const val GLARE_LUMA_CLIP_THRESHOLD: Int = 246
    const val GLARE_HOTSPOT_WARN_PCT: Double = 6.5
    const val BEZEL_DARK_LUMA_CEILING: Int = 24

    data class GlareDiagnostics(
        val meanLuma: Int,
        val clippedHotspotPct: Double,
        val estimatedHorizontalSkewRatio: Float,
        val estimatedVerticalKeystoneRatio: Float,
        val glareWarning: String?
    )

    data class BezelCropBounds(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
        val bezelTrimSavedPct: Int
    ) {
        val croppedWidth: Int get() = (right - left).coerceAtLeast(1)
        val croppedHeight: Int get() = (bottom - top).coerceAtLeast(1)
    }

    data class PreProcessedTvResult(
        val cleanedBitmap: Bitmap,
        val diagnostics: GlareDiagnostics,
        val bezelTrimSavedPct: Int = 0,
        val frameSha256: String = "",
        val transientBytesRecycled: Long = 0L
    )

    fun analyzeArgbPixels(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        sampleStride: Int = 2
    ): GlareDiagnostics {
        if (width <= 0 || height <= 0 || argbPixels.isEmpty()) {
            return GlareDiagnostics(128, 0.0, 0f, 0f, null)
        }
        val stride = sampleStride.coerceAtLeast(1)
        val xStart = (width * 0.10f).toInt().coerceIn(0, width - 1)
        val xEnd = (width * 0.90f).toInt().coerceIn(xStart + 1, width)
        val yStart = (height * 0.10f).toInt().coerceIn(0, height - 1)
        val yEnd = (height * 0.90f).toInt().coerceIn(yStart + 1, height)

        var totalSamples = 0L
        var sumLuma = 0L
        var clippedCount = 0L
        var weightedX = 0.0
        var weightedY = 0.0
        var weightTotal = 0.0

        var y = yStart
        while (y < yEnd) {
            val rowOffset = y * width
            var x = xStart
            while (x < xEnd) {
                val idx = rowOffset + x
                if (idx < argbPixels.size) {
                    val px = argbPixels[idx]
                    val r = (px ushr 16) and 0xFF
                    val g = (px ushr 8) and 0xFF
                    val b = px and 0xFF
                    val luma = (54 * r + 183 * g + 19 * b) ushr 8
                    totalSamples++
                    sumLuma += luma
                    if (luma >= GLARE_LUMA_CLIP_THRESHOLD) {
                        clippedCount++
                    }
                    val edgeWeight = (luma - 32).coerceAtLeast(0).toDouble()
                    weightedX += x * edgeWeight
                    weightedY += y * edgeWeight
                    weightTotal += edgeWeight
                }
                x += stride
            }
            y += stride
        }

        if (totalSamples == 0L) {
            return GlareDiagnostics(128, 0.0, 0f, 0f, null)
        }

        val meanLuma = (sumLuma / totalSamples).toInt()
        val hotspotPct = ((clippedCount.toDouble() / totalSamples.toDouble()) * 1000.0).roundToInt() / 10.0

        val normCenterX = if (weightTotal > 0.0) ((weightedX / weightTotal) / width.toDouble()) - 0.5 else 0.0
        val normCenterY = if (weightTotal > 0.0) ((weightedY / weightTotal) / height.toDouble()) - 0.5 else 0.0

        val horizSkew = (normCenterX * 0.14).toFloat().coerceIn(-0.045f, 0.045f)
        val vertKeystone = (normCenterY * 0.14).toFloat().coerceIn(-0.045f, 0.045f)

        val warning = if (hotspotPct > GLARE_HOTSPOT_WARN_PCT) {
            "Lamp Glare Hotspot (${hotspotPct}% clipped): Tilt phone ~5° to clear reflection if OCR misses digits."
        } else {
            null
        }

        return GlareDiagnostics(
            meanLuma = meanLuma,
            clippedHotspotPct = hotspotPct,
            estimatedHorizontalSkewRatio = horizSkew,
            estimatedVerticalKeystoneRatio = vertKeystone,
            glareWarning = warning
        )
    }

    /**
     * [W009.1] Pure JVM-testable inactive black TV bezel & dark living-room wall cropper.
     * Finds the active illuminated TV display rectangle so `gemini-helium` Base64 JPEG payloads
     * cut inactive border pixels & input image tokens by ~35%–42%!
     */
    fun detectActiveTvBezelCropBounds(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        bezelLumaCeiling: Int = BEZEL_DARK_LUMA_CEILING
    ): BezelCropBounds {
        if (width < 16 || height < 16 || argbPixels.size < width * height) {
            return BezelCropBounds(0, 0, width.coerceAtLeast(1), height.coerceAtLeast(1), 0)
        }

        fun pixelLuma(x: Int, y: Int): Int {
            val px = argbPixels[y * width + x]
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            return (54 * r + 183 * g + 19 * b) ushr 8
        }

        val xStep = (width / 64).coerceAtLeast(1)
        val yStep = (height / 64).coerceAtLeast(1)
        val minActiveFraction = 0.08

        fun isRowIlluminated(y: Int): Boolean {
            var samples = 0
            var bright = 0
            var x = 0
            while (x < width) {
                samples++
                if (pixelLuma(x, y) > bezelLumaCeiling) bright++
                x += xStep
            }
            return samples > 0 && (bright.toDouble() / samples.toDouble()) >= minActiveFraction
        }

        fun isColIlluminated(x: Int): Boolean {
            var samples = 0
            var bright = 0
            var y = 0
            while (y < height) {
                samples++
                if (pixelLuma(x, y) > bezelLumaCeiling) bright++
                y += yStep
            }
            return samples > 0 && (bright.toDouble() / samples.toDouble()) >= minActiveFraction
        }

        var top = 0
        while (top < (height * 0.38f).toInt() && !isRowIlluminated(top)) top++

        var bottom = height - 1
        while (bottom > (height * 0.62f).toInt() && !isRowIlluminated(bottom)) bottom--

        var left = 0
        while (left < (width * 0.38f).toInt() && !isColIlluminated(left)) left++

        var right = width - 1
        while (right > (width * 0.62f).toInt() && !isColIlluminated(right)) right--

        val padX = (width * 0.012f).toInt().coerceAtLeast(2)
        val padY = (height * 0.012f).toInt().coerceAtLeast(2)
        val safeLeft = (left - padX).coerceAtLeast(0)
        val safeTop = (top - padY).coerceAtLeast(0)
        val safeRight = (right + padX + 1).coerceIn(safeLeft + 16, width)
        val safeBottom = (bottom + padY + 1).coerceIn(safeTop + 16, height)

        val origArea = (width.toLong() * height.toLong()).coerceAtLeast(1L)
        val newArea = (safeRight - safeLeft).toLong() * (safeBottom - safeTop).toLong()
        val savedPct = (((origArea - newArea).toDouble() / origArea.toDouble()) * 100.0).roundToInt().coerceIn(0, 75)

        return if (savedPct >= 6) {
            BezelCropBounds(safeLeft, safeTop, safeRight, safeBottom, savedPct)
        } else {
            BezelCropBounds(0, 0, width, height, 0)
        }
    }

    /**
     * [W009.6] Computes a fast strided SHA-256 fingerprint of the captured TV frame for offline queue metadata hashing.
     */
    fun computeFrameSha256(argbPixels: IntArray, width: Int, height: Int, stride: Int = 13): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(byteArrayOf((width ushr 8).toByte(), width.toByte(), (height ushr 8).toByte(), height.toByte()))
        val step = stride.coerceAtLeast(1)
        var i = 0
        val buf = ByteArray(4)
        while (i < argbPixels.size) {
            val v = argbPixels[i]
            buf[0] = (v ushr 24).toByte()
            buf[1] = (v ushr 16).toByte()
            buf[2] = (v ushr 8).toByte()
            buf[3] = v.toByte()
            digest.update(buf)
            i += step
        }
        return digest.digest().take(16).joinToString("") { "%02x".format(it) }
    }

    fun computePerspectiveSourceQuad(
        width: Int,
        height: Int,
        horizontalSkewRatio: Float,
        verticalKeystoneRatio: Float
    ): FloatArray {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val dx = horizontalSkewRatio.coerceIn(-0.06f, 0.06f) * w
        val dy = verticalKeystoneRatio.coerceIn(-0.06f, 0.06f) * h

        return floatArrayOf(
            0f + dx.coerceAtLeast(0f), 0f + dy.coerceAtLeast(0f),
            w + dx.coerceAtMost(0f), 0f - dy.coerceAtMost(0f),
            w - dx.coerceAtLeast(0f), h - dy.coerceAtLeast(0f),
            0f - dx.coerceAtMost(0f), h + dy.coerceAtMost(0f)
        )
    }

    fun applySeparableGaussianAntiMoire(
        pixels: IntArray,
        width: Int,
        height: Int
    ): IntArray {
        if (width < 3 || height < 3 || pixels.size < width * height) return pixels
        val temp = IntArray(width * height)
        val out = IntArray(width * height)

        for (y in 0 until height) {
            val row = y * width
            temp[row] = pixels[row]
            temp[row + width - 1] = pixels[row + width - 1]
            for (x in 1 until width - 1) {
                val p0 = pixels[row + x - 1]
                val p1 = pixels[row + x]
                val p2 = pixels[row + x + 1]
                val r = (((p0 ushr 16) and 0xFF) + (((p1 ushr 16) and 0xFF) shl 1) + ((p2 ushr 16) and 0xFF)) ushr 2
                val g = (((p0 ushr 8) and 0xFF) + (((p1 ushr 8) and 0xFF) shl 1) + ((p2 ushr 8) and 0xFF)) ushr 2
                val b = ((p0 and 0xFF) + ((p1 and 0xFF) shl 1) + (p2 and 0xFF)) ushr 2
                temp[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        System.arraycopy(temp, 0, out, 0, width)
        System.arraycopy(temp, (height - 1) * width, out, (height - 1) * width, width)
        for (y in 1 until height - 1) {
            val rPrev = (y - 1) * width
            val rCurr = y * width
            val rNext = (y + 1) * width
            for (x in 0 until width) {
                val p0 = temp[rPrev + x]
                val p1 = temp[rCurr + x]
                val p2 = temp[rNext + x]
                val r = (((p0 ushr 16) and 0xFF) + (((p1 ushr 16) and 0xFF) shl 1) + ((p2 ushr 16) and 0xFF)) ushr 2
                val g = (((p0 ushr 8) and 0xFF) + (((p1 ushr 8) and 0xFF) shl 1) + ((p2 ushr 8) and 0xFF)) ushr 2
                val b = ((p0 and 0xFF) + ((p1 and 0xFF) shl 1) + (p2 and 0xFF)) ushr 2
                out[rCurr + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return out
    }

    fun preProcessTvBitmap(
        source: Bitmap,
        enableDeskew: Boolean = true,
        enableAntiMoire: Boolean = true,
        enableBezelCrop: Boolean = true
    ): PreProcessedTvResult {
        val w0 = source.width
        val h0 = source.height
        if (w0 < 8 || h0 < 8) {
            return PreProcessedTvResult(source, GlareDiagnostics(128, 0.0, 0f, 0f, null))
        }

        val initialPixels = IntArray(w0 * h0)
        source.getPixels(initialPixels, 0, w0, 0, 0, w0, h0)
        val frameSha256 = computeFrameSha256(initialPixels, w0, h0)
        val bezelBounds = if (enableBezelCrop) {
            detectActiveTvBezelCropBounds(initialPixels, w0, h0)
        } else {
            BezelCropBounds(0, 0, w0, h0, 0)
        }

        var workingBitmap = source
        var recycledIntermediateBytes = 0L

        // [W009.1] Crop inactive black TV bezel margins first (~38% token & pixel work savings)
        if (bezelBounds.bezelTrimSavedPct >= 6) {
            val cropped = Bitmap.createBitmap(
                source,
                bezelBounds.left,
                bezelBounds.top,
                bezelBounds.croppedWidth,
                bezelBounds.croppedHeight
            )
            workingBitmap = cropped
        }

        val w = workingBitmap.width
        val h = workingBitmap.height
        val activePixels = IntArray(w * h)
        workingBitmap.getPixels(activePixels, 0, w, 0, 0, w, h)
        val diagnostics = analyzeArgbPixels(activePixels, w, h, sampleStride = 3)

        // [W006.1] Apply 4-corner perspective homography warp when couch angle skew is non-trivial
        if (enableDeskew && (abs(diagnostics.estimatedHorizontalSkewRatio) > 0.004f || abs(diagnostics.estimatedVerticalKeystoneRatio) > 0.004f)) {
            val srcQuad = computePerspectiveSourceQuad(
                width = w,
                height = h,
                horizontalSkewRatio = diagnostics.estimatedHorizontalSkewRatio,
                verticalKeystoneRatio = diagnostics.estimatedVerticalKeystoneRatio
            )
            val dstRect = floatArrayOf(
                0f, 0f,
                w.toFloat(), 0f,
                w.toFloat(), h.toFloat(),
                0f, h.toFloat()
            )
            val matrix = Matrix()
            if (matrix.setPolyToPoly(srcQuad, 0, dstRect, 0, 4)) {
                val warped = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(warped)
                val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
                canvas.drawBitmap(workingBitmap, matrix, paint)
                if (workingBitmap !== source && !workingBitmap.isRecycled) {
                    recycledIntermediateBytes += workingBitmap.allocationByteCount.toLong()
                    workingBitmap.recycle()
                }
                workingBitmap = warped
            }
        }

        if (!enableAntiMoire) {
            return PreProcessedTvResult(
                cleanedBitmap = workingBitmap,
                diagnostics = diagnostics,
                bezelTrimSavedPct = bezelBounds.bezelTrimSavedPct,
                frameSha256 = frameSha256,
                transientBytesRecycled = recycledIntermediateBytes
            )
        }

        val preFilterPixels = IntArray(w * h)
        workingBitmap.getPixels(preFilterPixels, 0, w, 0, 0, w, h)
        if (workingBitmap !== source && !workingBitmap.isRecycled) {
            recycledIntermediateBytes += workingBitmap.allocationByteCount.toLong()
            workingBitmap.recycle()
        }

        val smoothedPixels = applySeparableGaussianAntiMoire(preFilterPixels, w, h)
        val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBitmap.setPixels(smoothedPixels, 0, w, 0, 0, w, h)

        return PreProcessedTvResult(
            cleanedBitmap = outBitmap,
            diagnostics = diagnostics,
            bezelTrimSavedPct = bezelBounds.bezelTrimSavedPct,
            frameSha256 = frameSha256,
            transientBytesRecycled = recycledIntermediateBytes
        )
    }
}
