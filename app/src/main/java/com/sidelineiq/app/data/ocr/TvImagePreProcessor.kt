package com.sidelineiq.app.data.ocr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * [W006.1] & [W006.2] Couch-to-TV Optical Pre-Processor for Pixel 10 Pro XL 5× Periscope Telephoto:
 *
 * 1. [W006.2] Specular Lamp Glare Hotspot Detector:
 *    Evaluates a strided Rec.709 luminance histogram (`0..255`) across the central 16:9 TV ROI.
 *    When clipped highlight pixels (`luma >= 246`) exceed `6.5%` of the TV ROI, emits an actionable
 *    warning advising the coach to tilt the Pixel 10 Pro XL `~5°` before or re-snapping.
 * 2. [W006.1] 4-Corner Perspective Homography De-Skewing (`Matrix.setPolyToPoly`):
 *    Estimates off-axis horizontal/vertical luminance centroid skew from angled couch positions and
 *    rectifies the quadrilateral into an orthogonal 16:9 frame.
 * 3. [W006.1] Separable 3-Tap `[1, 2, 1]` Gaussian Anti-Moiré Pre-Filter:
 *    Suppresses high-frequency OLED/QLED TV pixel-grid moiré interference at `5.0×` optical zoom
 *    without blurring character strokes, and immediately recycles transient intermediate bitmaps.
 */
object TvImagePreProcessor {

    const val GLARE_LUMA_CLIP_THRESHOLD: Int = 246
    const val GLARE_HOTSPOT_WARN_PCT: Double = 6.5

    data class GlareDiagnostics(
        val meanLuma: Int,
        val clippedHotspotPct: Double,
        val estimatedHorizontalSkewRatio: Float,
        val estimatedVerticalKeystoneRatio: Float,
        val glareWarning: String?
    )

    data class PreProcessedTvResult(
        val cleanedBitmap: Bitmap,
        val diagnostics: GlareDiagnostics,
        val transientBytesRecycled: Long
    )

    /**
     * Pure JVM-testable luminance histogram & glare hotspot analyzer on ARGB pixel arrays!
     */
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
        // Evaluate central 80% x 80% TV ROI where scoreboard/table text lives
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
                    // Fast integer Rec.709 luma: (54*R + 183*G + 19*B) >> 8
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

        // Bounded keystone estimates (-0.045f .. +0.045f) so de-skewing rectifies angled couch shots safely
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
     * Pure JVM-testable 4-corner perspective homography coordinate solver (`srcQuad` -> `dstRect`).
     * Returns an 8-float `[tlX, tlY, trX, trY, brX, brY, blX, blY]` source quad for `Matrix.setPolyToPoly`.
     */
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
            0f + dx.coerceAtLeast(0f), 0f + dy.coerceAtLeast(0f),           // Top-Left
            w + dx.coerceAtMost(0f), 0f - dy.coerceAtMost(0f),              // Top-Right
            w - dx.coerceAtLeast(0f), h - dy.coerceAtLeast(0f),             // Bottom-Right
            0f - dx.coerceAtMost(0f), h + dy.coerceAtMost(0f)               // Bottom-Left
        )
    }

    /**
     * Pure JVM-testable separable 3-tap `[1, 2, 1] / 4` Gaussian anti-moiré smoothing kernel on ARGB pixels.
     * Dampens high-frequency subpixel moiré stripes from 5× telephoto TV captures.
     */
    fun applySeparableGaussianAntiMoire(
        pixels: IntArray,
        width: Int,
        height: Int
    ): IntArray {
        if (width < 3 || height < 3 || pixels.size < width * height) return pixels
        val temp = IntArray(width * height)
        val out = IntArray(width * height)

        // Horizontal [1, 2, 1] / 4 pass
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

        // Vertical [1, 2, 1] / 4 pass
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

    /**
     * Runs glare histogram analysis, 4-corner perspective homography de-skewing, and separable
     * Gaussian anti-moiré filtering on a bounded OCR bitmap, recycling any intermediate warp bitmap.
     */
    fun preProcessTvBitmap(
        source: Bitmap,
        enableDeskew: Boolean = true,
        enableAntiMoire: Boolean = true
    ): PreProcessedTvResult {
        val w = source.width
        val h = source.height
        if (w < 8 || h < 8) {
            return PreProcessedTvResult(source, GlareDiagnostics(128, 0.0, 0f, 0f, null), 0L)
        }

        val rawPixels = IntArray(w * h)
        source.getPixels(rawPixels, 0, w, 0, 0, w, h)
        val diagnostics = analyzeArgbPixels(rawPixels, w, h, sampleStride = 3)

        var workingBitmap = source
        var recycledIntermediateBytes = 0L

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
                canvas.drawBitmap(source, matrix, paint)
                workingBitmap = warped
            }
        }

        if (!enableAntiMoire) {
            return PreProcessedTvResult(workingBitmap, diagnostics, recycledIntermediateBytes)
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
            transientBytesRecycled = recycledIntermediateBytes
        )
    }
}
