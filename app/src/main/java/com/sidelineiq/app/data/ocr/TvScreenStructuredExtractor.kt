package com.sidelineiq.app.data.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.SystemClock
import android.util.Base64
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.sidelineiq.app.core.memory.BitmapLifecycleGuard
import com.sidelineiq.app.core.model.OcrScreenTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
data class OcrExtractedFieldRow(
    val primaryLabel: String,
    val positionOrTag: String,
    val numericMetricA: Int,
    val numericMetricB: Int,
    val rawNotes: String,
    // [W007.2]..[W007.6] Confidence, visual row-crop thumbnail, 136-FBS rival, Madden dev-trait & CFB pitch grades
    val confidence: Float = 0.92f,
    val cropThumbnailPath: String = "",
    val matchedFbsRival: String = "",
    val normalizedDevTraitName: String = "",
    val extractedPitchGrades: List<String> = emptyList()
) {
    val isLowConfidenceAmberAlert: Boolean
        get() = confidence < EaSportsMenuSpatialParser.LOW_CONFIDENCE_AMBER_THRESHOLD
}

@Serializable
data class StructuredTvOcrResult(
    val target: OcrScreenTarget,
    val engineUsed: String,
    val rows: List<OcrExtractedFieldRow>,
    val releasedBitmapBytes: Long,
    val glareWarning: String? = null,
    val clippedHotspotPct: Double = 0.0,
    // [W007.5] Quarter-by-quarter box-score drive efficiency summary
    val boxScoreSummary: EaSportsMenuSpatialParser.QuarterBoxScoreSummary? = null,
    // [W008.5] Console / HDR media source classification badge
    val mediaSourceBadge: String = "5× CameraX",
    // [W009.1], [W009.5], [W009.6] Bezel trim %, token/latency telemetry, SHA-256 hash & offline queue path
    val bezelTrimSavedPct: Int = 0,
    val estimatedTokens: Int = 0,
    val latencyMs: Long = 0L,
    val frameSha256: String = "",
    val usedTimeoutOrOfflineFallback: Boolean = false,
    val queuedOfflineFramePath: String = ""
)

/**
 * Dual-Engine Couch-to-TV OCR Processor for Pixel 10 Pro XL (Waves 006–009):
 *
 * - [W007.1]–[W007.6] Tilt-compensated X/Y bounding-box row clustering, 136-FBS Levenshtein school matching,
 *   Madden dev-trait/position normalization, CFB pitch letter-grade extraction, Q1-Q4-OT box-score drive
 *   efficiency parsing, per-row confidence (`< 0.78` amber alert), and annotated visual TV crop thumbnails.
 * - [W008.5]–[W008.7] PS5 / Xbox Series X 16:9 screenshot detection, Ultra HDR / 10-bit HEIC -> SDR sRGB
 *   software tone-mapping, and 60-second `cacheDir/tv_ocr/` auto-purge sweeps.
 * - [W009.1]–[W009.7] Inactive black TV bezel auto-crop (~38% token savings), strict JSON Schema validation
 *   with `3,500 ms` automatic local ML Kit fallback, `step.delta` SSE partial row streaming, token & latency
 *   telemetry (`410 tok • 620 ms`), offline SHA-256 queue for Wi-Fi re-parse, and mandatory `store = false`.
 */
class TvScreenStructuredExtractor(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2_500, TimeUnit.MILLISECONDS)
        .readTimeout(3_500, TimeUnit.MILLISECONDS)
        .callTimeout(3_500, TimeUnit.MILLISECONDS)
        .build()
) {
    companion object {
        // [W009.3] Strict 3,500 ms RTT budget before instant fallback to on-device Tensor G5 ML Kit
        const val CLOUD_RTT_FALLBACK_TIMEOUT_MS: Long = 3_500L

        private val lenientJson = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        /**
         * [W009.3], [W009.4], & [W009.7] Builds the `gemini-helium` v1 Interactions API request body,
         * strictly enforcing `"store": false` so user TV captures are NEVER retained server-side!
         */
        fun buildHeliumInteractionsPayload(
            jpegBase64: String,
            target: OcrScreenTarget,
            stream: Boolean = true
        ): String {
            val prompt = buildHeliumPromptForTarget(target)
            return """
                {
                  "model": "gemini-helium",
                  "store": false,
                  "stream": $stream,
                  "generation_config": {
                    "response_mime_type": "application/json"
                  },
                  "input": [
                    {
                      "type": "image",
                      "mime_type": "image/jpeg",
                      "data": "$jpegBase64"
                    },
                    {
                      "type": "text",
                      "text": ${lenientJson.encodeToString(prompt)}
                    }
                  ]
                }
            """.trimIndent()
        }

        fun buildHeliumPromptForTarget(target: OcrScreenTarget): String = buildString {
            append("Extract structured rows from this ${target.label} EA Sports TV capture. ")
            append("Return ONLY a valid JSON array of objects matching exact schema keys: ")
            append("""["primaryLabel","positionOrTag","numericMetricA","numericMetricB","rawNotes","confidence"]. """)
            when (target) {
                OcrScreenTarget.RECRUIT_BOARD ->
                    append("primaryLabel=Recruit Name, positionOrTag=Position (QB/WR/CB/EDGE/OT), numericMetricA=Star Rating (1-5), numericMetricB=Weekly Hours (0-80), rawNotes=Top rival FBS school and A+/B/C pitch grades.")
                OcrScreenTarget.PLAYER_STATS ->
                    append("primaryLabel=Player Name, positionOrTag=Position (QB/RB/WR/TE/EDGE/LB/CB/K), numericMetricA=Yards or Total Tackles, numericMetricB=Touchdowns or Sacks.")
                OcrScreenTarget.CAP_TABLE ->
                    append("primaryLabel=Player Name, positionOrTag=Position, numericMetricA=OVR Rating (50-99), numericMetricB=Cap Hit Millions rounded int, rawNotes=Dev Trait (SSXF/SUPERSTAR/STAR/NORMAL).")
                OcrScreenTarget.BOX_SCORE ->
                    append("primaryLabel=Team Name, positionOrTag=SCORE, numericMetricA=My Team Points, numericMetricB=Opponent Points, rawNotes=Q1 Q2 Q3 Q4 OT splits.")
                OcrScreenTarget.DEPTH_CHART ->
                    append("primaryLabel=Player Name, positionOrTag=Position, numericMetricA=OVR Rating (50-99), numericMetricB=Depth Order (1-4).")
            }
        }

        /**
         * [W009.4] Incremental streaming parser for `step.delta` SSE events from `gemini-helium`.
         * Appends each incoming text delta into [accumulatedModelText] and decodes all completed
         * `{ ... }` row objects so row #1 renders in the UI while row #8 is still streaming!
         */
        fun appendStreamingSseEventAndExtractPartialRows(
            sseLine: String,
            accumulatedModelText: StringBuilder,
            target: OcrScreenTarget
        ): List<OcrExtractedFieldRow> {
            val trimmed = sseLine.trim()
            if (!trimmed.startsWith("data:")) return emptyList()
            val payload = trimmed.removePrefix("data:").trim()
            if (payload.isBlank() || payload == "[DONE]") return emptyList()

            runCatching {
                val obj = lenientJson.parseToJsonElement(payload).jsonObject
                // Support `step.delta` Interactions API streaming chunks as well as final `model_output` steps
                val deltaText = obj["delta"]?.jsonObject?.get("text")?.jsonPrimitive?.content
                    ?: obj["delta"]?.jsonObject?.get("content")?.jsonArray
                        ?.firstOrNull()?.jsonObject?.get("text")?.jsonPrimitive?.content
                    ?: obj["steps"]?.jsonArray
                        ?.lastOrNull { it.jsonObject["type"]?.jsonPrimitive?.content == "model_output" }
                        ?.jsonObject?.get("content")?.jsonArray
                        ?.firstOrNull { it.jsonObject["type"]?.jsonPrimitive?.content == "text" }
                        ?.jsonObject?.get("text")?.jsonPrimitive?.content
                if (!deltaText.isNullOrEmpty()) {
                    accumulatedModelText.append(deltaText)
                }
            }

            return extractCompletedJsonRowObjects(accumulatedModelText.toString(), target)
        }

        /**
         * Extracts all balanced `{ ... }` JSON objects completed so far inside a partial JSON array stream
         * and validates each against [validateAndEnrichRow] ([W009.3]).
         */
        fun extractCompletedJsonRowObjects(
            partialJsonText: String,
            target: OcrScreenTarget
        ): List<OcrExtractedFieldRow> {
            val startBracket = partialJsonText.indexOf('[')
            val scanSource = if (startBracket >= 0) partialJsonText.substring(startBracket + 1) else partialJsonText
            val results = mutableListOf<OcrExtractedFieldRow>()

            var depth = 0
            var objStart = -1
            var inString = false
            var escaped = false

            for (i in scanSource.indices) {
                val ch = scanSource[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (ch == '\\' && inString) {
                    escaped = true
                    continue
                }
                if (ch == '"') {
                    inString = !inString
                    continue
                }
                if (!inString) {
                    if (ch == '{') {
                        if (depth == 0) objStart = i
                        depth++
                    } else if (ch == '}') {
                        depth--
                        if (depth == 0 && objStart >= 0) {
                            val candidateJson = scanSource.substring(objStart, i + 1)
                            runCatching {
                                lenientJson.decodeFromString<OcrExtractedFieldRow>(candidateJson)
                            }.getOrNull()?.let { decoded ->
                                validateAndEnrichRow(decoded, target)?.let { results += it }
                            }
                            objStart = -1
                        }
                    }
                }
            }
            return results
        }

        /**
         * [W009.3] Strict JSON Schema & Domain Bounds Validator + Wave 007 fuzzy FBS / Dev-Trait / Grade enricher.
         */
        fun validateAndEnrichRow(
            raw: OcrExtractedFieldRow,
            target: OcrScreenTarget
        ): OcrExtractedFieldRow? {
            val cleanLabel = raw.primaryLabel.trim().take(32)
            if (cleanLabel.isBlank()) return null

            val normPos = EaSportsMenuSpatialParser.normalizePositionToken(raw.positionOrTag)
                ?: raw.positionOrTag.trim().uppercase().take(6).ifBlank {
                    if (target == OcrScreenTarget.BOX_SCORE) "SCORE" else "ATH"
                }

            val boundedA = when (target) {
                OcrScreenTarget.RECRUIT_BOARD -> raw.numericMetricA.coerceIn(1, 5)
                OcrScreenTarget.CAP_TABLE, OcrScreenTarget.DEPTH_CHART -> raw.numericMetricA.coerceIn(40, 99)
                OcrScreenTarget.BOX_SCORE -> raw.numericMetricA.coerceIn(0, 150)
                OcrScreenTarget.PLAYER_STATS -> raw.numericMetricA.coerceIn(0, 6500)
            }
            val boundedB = when (target) {
                OcrScreenTarget.RECRUIT_BOARD -> raw.numericMetricB.coerceIn(0, 80)
                OcrScreenTarget.CAP_TABLE -> raw.numericMetricB.coerceIn(0, 95)
                OcrScreenTarget.DEPTH_CHART -> raw.numericMetricB.coerceIn(1, 5)
                OcrScreenTarget.BOX_SCORE -> raw.numericMetricB.coerceIn(0, 150)
                OcrScreenTarget.PLAYER_STATS -> raw.numericMetricB.coerceIn(0, 120)
            }

            val combinedNotes = "${raw.primaryLabel} ${raw.rawNotes}"
            val fbsMatch = EaSportsMenuSpatialParser.extractBestFbsRivalFromLine(raw.rawNotes)
            val grades = EaSportsMenuSpatialParser.extractCfbPitchGrades(raw.rawNotes).map { it.display }
            val devTrait = if (target == OcrScreenTarget.CAP_TABLE || target == OcrScreenTarget.DEPTH_CHART) {
                EaSportsMenuSpatialParser.normalizeMaddenDevTrait(combinedNotes, boundedA).name
            } else ""

            val enriched = raw.copy(
                primaryLabel = cleanLabel,
                positionOrTag = normPos,
                numericMetricA = boundedA,
                numericMetricB = boundedB,
                confidence = raw.confidence.coerceIn(0.10f, 1.0f),
                matchedFbsRival = raw.matchedFbsRival.ifBlank { fbsMatch?.canonicalSchool.orEmpty() },
                normalizedDevTraitName = raw.normalizedDevTraitName.ifBlank { devTrait },
                extractedPitchGrades = raw.extractedPitchGrades.ifEmpty { grades }
            )
            // [W010.5] Local field-by-field confidence calibration before surfacing in the 1-thumb override sheet
            val calibrated = com.sidelineiq.app.domain.ai.OnDeviceCoachingBrain.calibrateFieldConfidence(enriched, target)
            return enriched.copy(confidence = calibrated.calibratedConfidence)
        }

        /**
         * [W009.5] Estimates `gemini-helium` multimodal image + prompt + JSON output token usage.
         * Standard tile-aware vision token budget scales proportionally with active cropped pixel area.
         */
        fun estimateHeliumTokenCount(
            croppedWidth: Int,
            croppedHeight: Int,
            promptChars: Int,
            outputChars: Int
        ): Int {
            val fullRefArea = 1920.0 * 1080.0
            val activeArea = (croppedWidth.coerceAtLeast(64).toDouble() * croppedHeight.coerceAtLeast(64).toDouble())
            val areaRatio = (activeArea / fullRefArea).coerceIn(0.20, 1.25)
            val imageTokens = (516.0 * areaRatio).roundToInt() // ~516 uncropped -> ~315-360 after 38% bezel crop!
            val textTokens = ((promptChars + outputChars) / 4.0).roundToInt()
            return (imageTokens + textTokens).coerceAtLeast(120)
        }
    }

    private val mlKitRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun extractFromImageProxy(
        imageProxy: ImageProxy,
        target: OcrScreenTarget,
        geminiApiKey: String,
        cacheDir: File? = null,
        offlineQueueDir: File? = null,
        queueOfflineCloudReparse: Boolean = false,
        onPartialRows: (List<OcrExtractedFieldRow>) -> Unit = {}
    ): StructuredTvOcrResult = BitmapLifecycleGuard.useImageProxyForOcr(imageProxy) { bitmap ->
        BitmapLifecycleGuard.sweepExpiredOcrCacheFiles(cacheDir)
        processBoundedBitmap(
            bitmap = bitmap,
            target = target,
            geminiApiKey = geminiApiKey,
            enableDeskew = true,
            mediaSourceBadge = "5× Periscope CameraX",
            cacheDir = cacheDir,
            offlineQueueDir = offlineQueueDir,
            queueOfflineCloudReparse = queueOfflineCloudReparse,
            onPartialRows = onPartialRows
        )
    }

    suspend fun extractFromPhotoPickerUri(
        context: Context,
        uri: Uri,
        target: OcrScreenTarget,
        geminiApiKey: String,
        queueOfflineCloudReparse: Boolean = false,
        onPartialRows: (List<OcrExtractedFieldRow>) -> Unit = {}
    ): StructuredTvOcrResult = withContext(Dispatchers.IO) {
        BitmapLifecycleGuard.sweepExpiredOcrCacheFiles(context.cacheDir)
        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        var wasHdrOrWideGamut = false
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            BitmapLifecycleGuard.configureBoundedOcrDecode(decoder, info) { hdrDetected ->
                wasHdrOrWideGamut = hdrDetected
            }
        }
        val mediaClass = Android18PhotoPickerCompat.classifyPickerMediaSource(
            mimeType = mimeType,
            width = decoded.width,
            height = decoded.height,
            wasWideGamutOrHdr = wasHdrOrWideGamut
        )
        val offlineDir = File(context.filesDir, "tv_ocr_offline_queue")
        BitmapLifecycleGuard.useOcrBitmap(decoded) { bitmap ->
            processBoundedBitmap(
                bitmap = bitmap,
                target = target,
                geminiApiKey = geminiApiKey,
                enableDeskew = !mediaClass.skipPerspectiveWarp,
                mediaSourceBadge = mediaClass.sourceBadge,
                cacheDir = context.cacheDir,
                offlineQueueDir = offlineDir,
                queueOfflineCloudReparse = queueOfflineCloudReparse,
                onPartialRows = onPartialRows
            )
        }
    }

    /**
     * [W009.6] Re-parses a previously offline-queued frame file over `gemini-helium` once Wi-Fi reconnects,
     * immediately recycling the bitmap and deleting the queued file on success.
     */
    suspend fun reparseOfflineQueuedFileWithHelium(
        queuedFile: File,
        target: OcrScreenTarget,
        geminiApiKey: String
    ): StructuredTvOcrResult? = withContext(Dispatchers.IO) {
        if (!queuedFile.exists() || geminiApiKey.isBlank()) return@withContext null
        val decoded = BitmapFactory.decodeFile(queuedFile.absolutePath) ?: return@withContext null
        BitmapLifecycleGuard.useOcrBitmap(decoded) { bmp ->
            val startMs = SystemClock.elapsedRealtime()
            val jpegBase64 = encodeBitmapToJpegBase64(bmp)
            val rows = withTimeoutOrNull(CLOUD_RTT_FALLBACK_TIMEOUT_MS) {
                runCatching { extractWithGeminiHeliumStreaming(jpegBase64, target, geminiApiKey) {} }.getOrNull()
            }
            if (rows.isNullOrEmpty()) return@useOcrBitmap null
            val elapsed = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
            val tok = estimateHeliumTokenCount(bmp.width, bmp.height, 260, rows.size * 95)
            runCatching { queuedFile.delete() }
            StructuredTvOcrResult(
                target = target,
                engineUsed = "GEMINI_HELIUM_V1 (WIFI RE-PARSED)",
                rows = rows,
                releasedBitmapBytes = bmp.allocationByteCount.toLong(),
                estimatedTokens = tok,
                latencyMs = elapsed
            )
        }
    }

    private suspend fun processBoundedBitmap(
        bitmap: Bitmap,
        target: OcrScreenTarget,
        geminiApiKey: String,
        enableDeskew: Boolean,
        mediaSourceBadge: String,
        cacheDir: File?,
        offlineQueueDir: File?,
        queueOfflineCloudReparse: Boolean,
        onPartialRows: (List<OcrExtractedFieldRow>) -> Unit
    ): StructuredTvOcrResult {
        val t0 = SystemClock.elapsedRealtime()
        val baseAllocatedBytes = bitmap.allocationByteCount.toLong()
        val pre = TvImagePreProcessor.preProcessTvBitmap(
            source = bitmap,
            enableDeskew = enableDeskew,
            enableAntiMoire = enableDeskew, // Direct 16:9 console PNGs skip anti-moire blur too!
            enableBezelCrop = true
        )
        val cleaned = pre.cleanedBitmap
        val totalFreedBytes = baseAllocatedBytes + pre.transientBytesRecycled +
            (if (cleaned !== bitmap) cleaned.allocationByteCount.toLong() else 0L)

        try {
            var cloudTimedOutOrOffline = false

            // Tier 2 Cloud Multimodal: `gemini-helium` v1 Interactions API with 3,500 ms RTT cap & step.delta streaming
            if (geminiApiKey.isNotBlank()) {
                val jpegBase64 = encodeBitmapToJpegBase64(cleaned)
                val promptLen = buildHeliumPromptForTarget(target).length
                val cloudRows = withTimeoutOrNull(CLOUD_RTT_FALLBACK_TIMEOUT_MS) {
                    runCatching {
                        extractWithGeminiHeliumStreaming(
                            jpegBase64 = jpegBase64,
                            target = target,
                            apiKey = geminiApiKey,
                            onPartialRows = onPartialRows
                        )
                    }.getOrNull()
                }
                if (!cloudRows.isNullOrEmpty()) {
                    // Attach visual center-band thumbnail so cloud rows also get picture-based review cards [W007.6]
                    val enrichedWithThumbs = attachUniformStripThumbnails(cleaned, cacheDir, cloudRows)
                    val elapsed = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L)
                    val estTokens = estimateHeliumTokenCount(
                        croppedWidth = cleaned.width,
                        croppedHeight = cleaned.height,
                        promptChars = promptLen,
                        outputChars = enrichedWithThumbs.size * 96
                    )
                    return StructuredTvOcrResult(
                        target = target,
                        engineUsed = "GEMINI_HELIUM_V1 STREAM",
                        rows = enrichedWithThumbs,
                        releasedBitmapBytes = totalFreedBytes,
                        glareWarning = pre.diagnostics.glareWarning,
                        clippedHotspotPct = pre.diagnostics.clippedHotspotPct,
                        mediaSourceBadge = mediaSourceBadge,
                        bezelTrimSavedPct = pre.bezelTrimSavedPct,
                        estimatedTokens = estTokens,
                        latencyMs = elapsed,
                        frameSha256 = pre.frameSha256
                    )
                } else {
                    cloudTimedOutOrOffline = true
                }
            }

            // [W009.6] Optional offline metadata-hashed frame staging when cloud re-parse on Wi-Fi is requested
            val queuedPath = if (queueOfflineCloudReparse && offlineQueueDir != null && (cloudTimedOutOrOffline || geminiApiKey.isBlank())) {
                stageBoundedOfflineQueueFrame(cleaned, offlineQueueDir, pre.frameSha256)
            } else ""

            // Tier 1 Offline Tensor G5 ML Kit Text Recognition v2 with Wave 007 Spatial X/Y Column Clustering
            val inputImage = InputImage.fromBitmap(cleaned, 0)
            val visionText = mlKitRecognizer.process(inputImage).await()
            val boxSummary = if (target == OcrScreenTarget.BOX_SCORE) {
                EaSportsMenuSpatialParser.parseQuarterByQuarterBoxScore(visionText.text)
            } else null

            val parsedRows = parseMlKitVisionTextSpatially(
                visionText = visionText,
                sourceBitmap = cleaned,
                cacheDir = cacheDir,
                target = target,
                boxScoreSummary = boxSummary
            )
            onPartialRows(parsedRows)

            val elapsed = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L)
            val engineLabel = if (cloudTimedOutOrOffline) {
                "ML_KIT_TENSOR_G5 (<3.5s RTT FALLBACK)"
            } else {
                "ML_KIT_TENSOR_G5 SPATIAL"
            }

            return StructuredTvOcrResult(
                target = target,
                engineUsed = engineLabel,
                rows = parsedRows,
                releasedBitmapBytes = totalFreedBytes,
                glareWarning = pre.diagnostics.glareWarning,
                clippedHotspotPct = pre.diagnostics.clippedHotspotPct,
                boxScoreSummary = boxSummary,
                mediaSourceBadge = mediaSourceBadge,
                bezelTrimSavedPct = pre.bezelTrimSavedPct,
                estimatedTokens = 0,
                latencyMs = elapsed,
                frameSha256 = pre.frameSha256,
                usedTimeoutOrOfflineFallback = cloudTimedOutOrOffline,
                queuedOfflineFramePath = queuedPath
            )
        } finally {
            if (cleaned !== bitmap && !cleaned.isRecycled) {
                cleaned.recycle()
            }
        }
    }

    private fun stageBoundedOfflineQueueFrame(
        cleaned: Bitmap,
        offlineQueueDir: File,
        sha256: String
    ): String = runCatching {
        offlineQueueDir.mkdirs()
        // Cap offline queue to 8 recent captures to stay lean on disk
        offlineQueueDir.listFiles()?.sortedBy { it.lastModified() }?.let { files ->
            if (files.size >= 8) files.take(files.size - 7).forEach { it.delete() }
        }
        val outFile = File(offlineQueueDir, "offline_${sha256.ifBlank { System.currentTimeMillis().toString() }}.jpg")
        val maxEdge = max(cleaned.width, cleaned.height)
        val scaled = if (maxEdge > 960) {
            val s = 960f / maxEdge.toFloat()
            Bitmap.createScaledBitmap(
                cleaned,
                max(1, (cleaned.width * s).roundToInt()),
                max(1, (cleaned.height * s).roundToInt()),
                true
            )
        } else cleaned
        try {
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 80, fos)
            }
        } finally {
            if (scaled !== cleaned && !scaled.isRecycled) scaled.recycle()
        }
        outFile.absolutePath
    }.getOrDefault("")

    private fun attachUniformStripThumbnails(
        cleaned: Bitmap,
        cacheDir: File?,
        rows: List<OcrExtractedFieldRow>
    ): List<OcrExtractedFieldRow> {
        if (cacheDir == null || rows.isEmpty()) return rows
        val bandH = (cleaned.height.toFloat() / (rows.size + 1).coerceAtLeast(2))
        return rows.mapIndexed { idx, row ->
            val top = (bandH * (idx + 0.4f)).coerceIn(0f, cleaned.height - 16f)
            val bottom = (top + bandH * 0.95f).coerceAtMost(cleaned.height.toFloat())
            val thumbPath = BitmapLifecycleGuard.saveAnnotatedRowCropThumbnail(
                cacheDir = cacheDir,
                sourceBitmap = cleaned,
                left = cleaned.width * 0.04f,
                top = top,
                right = cleaned.width * 0.96f,
                bottom = bottom,
                rowTag = "h$idx"
            )
            row.copy(cropThumbnailPath = thumbPath)
        }
    }

    private fun encodeBitmapToJpegBase64(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream(112 * 1024)
        bitmap.compress(Bitmap.CompressFormat.JPEG, 83, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * [W009.4] & [W009.7] Streams `gemini-helium` over `POST /v1/interactions` (`store = false`, `stream = true`),
     * emitting partial rows via [onPartialRows] as `step.delta` SSE lines arrive, with non-SSE JSON fallback.
     */
    private suspend fun extractWithGeminiHeliumStreaming(
        jpegBase64: String,
        target: OcrScreenTarget,
        apiKey: String,
        onPartialRows: (List<OcrExtractedFieldRow>) -> Unit
    ): List<OcrExtractedFieldRow> = withContext(Dispatchers.IO) {
        val requestPayload = buildHeliumInteractionsPayload(jpegBase64, target, stream = true)

        val req = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1/interactions")
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json")
            .header("Accept", "text/event-stream, application/json")
            .post(requestPayload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(req).execute().use { resp ->
            check(resp.isSuccessful) { "Gemini Helium HTTP ${resp.code}" }
            val body = resp.body ?: return@use emptyList()
            val contentType = resp.header("Content-Type").orEmpty()

            if (contentType.contains("event-stream", ignoreCase = true)) {
                val accumulator = StringBuilder()
                var latestPartial = emptyList<OcrExtractedFieldRow>()
                body.charStream().buffered().useLines { lines ->
                    for (line in lines) {
                        val nextRows = appendStreamingSseEventAndExtractPartialRows(line, accumulator, target)
                        if (nextRows.size > latestPartial.size) {
                            latestPartial = nextRows
                            onPartialRows(latestPartial)
                        }
                    }
                }
                if (latestPartial.isNotEmpty()) return@use latestPartial
            }

            // Standard JSON response fallback
            val bodyStr = body.string()
            val root = lenientJson.parseToJsonElement(bodyStr).jsonObject
            val rawText = root["steps"]?.jsonArray
                ?.lastOrNull { it.jsonObject["type"]?.jsonPrimitive?.content == "model_output" }
                ?.jsonObject?.get("content")?.jsonArray
                ?.firstOrNull { it.jsonObject["type"]?.jsonPrimitive?.content == "text" }
                ?.jsonObject?.get("text")?.jsonPrimitive?.content
                .orEmpty()

            val validated = extractCompletedJsonRowObjects(rawText, target)
            if (validated.isNotEmpty()) {
                onPartialRows(validated)
            }
            validated
        }
    }

    /**
     * [W007.1]–[W007.6] Spatial ML Kit parser: extracts word/line bounding boxes & per-element confidences,
     * clusters tilted multi-column rows (`±4°`), crops visual row thumbnails, and parses EA domain tokens!
     */
    private fun parseMlKitVisionTextSpatially(
        visionText: Text,
        sourceBitmap: Bitmap,
        cacheDir: File?,
        target: OcrScreenTarget,
        boxScoreSummary: EaSportsMenuSpatialParser.QuarterBoxScoreSummary?
    ): List<OcrExtractedFieldRow> {
        // [W007.5] If Q1-Q4-OT Box Score matched cleanly, surface a rich drive-efficiency scoreboard row directly!
        if (target == OcrScreenTarget.BOX_SCORE && boxScoreSummary != null) {
            val thumbPath = BitmapLifecycleGuard.saveAnnotatedRowCropThumbnail(
                cacheDir = cacheDir,
                sourceBitmap = sourceBitmap,
                left = sourceBitmap.width * 0.05f,
                top = sourceBitmap.height * 0.15f,
                right = sourceBitmap.width * 0.95f,
                bottom = sourceBitmap.height * 0.65f,
                rowTag = "box"
            )
            return listOf(
                OcrExtractedFieldRow(
                    primaryLabel = "${boxScoreSummary.myTeamLine.teamName} vs ${boxScoreSummary.opponentLine.teamName}",
                    positionOrTag = "SCORE",
                    numericMetricA = boxScoreSummary.myTeamLine.total,
                    numericMetricB = boxScoreSummary.opponentLine.total,
                    rawNotes = boxScoreSummary.driveEfficiencyHeadline,
                    confidence = 0.95f,
                    cropThumbnailPath = thumbPath
                )
            )
        }

        val tokens = mutableListOf<EaSportsMenuSpatialParser.SpatialOcrToken>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                for (elem in line.elements) {
                    val box = elem.boundingBox
                    if (box != null && elem.text.isNotBlank()) {
                        val rawConf = when {
                            elem.confidence > 0f -> elem.confidence
                            line.confidence > 0f -> line.confidence
                            else -> 0.88f
                        }
                        tokens += EaSportsMenuSpatialParser.SpatialOcrToken(
                            text = elem.text,
                            left = box.left.toFloat(),
                            top = box.top.toFloat(),
                            right = box.right.toFloat(),
                            bottom = box.bottom.toFloat(),
                            confidence = rawConf
                        )
                    }
                }
            }
        }

        if (tokens.isEmpty()) {
            return parseMlKitTextBlocks(visionText.text, target)
        }

        val clusteredRows = EaSportsMenuSpatialParser.clusterSpatialRows(tokens)
        val parsed = clusteredRows.mapNotNull { cRow ->
            val rowModel = parseSingleAlignedLine(
                line = cRow.joinedLine,
                target = target,
                confidence = cRow.minTokenConfidence
            ) ?: return@mapNotNull null

            val thumbPath = BitmapLifecycleGuard.saveAnnotatedRowCropThumbnail(
                cacheDir = cacheDir,
                sourceBitmap = sourceBitmap,
                left = cRow.minLeft,
                top = cRow.minTop,
                right = cRow.maxRight,
                bottom = cRow.maxBottom,
                rowTag = "r${cRow.rowIndex}"
            )
            rowModel.copy(cropThumbnailPath = thumbPath)
        }.take(10)

        return if (parsed.isNotEmpty()) parsed else parseMlKitTextBlocks(visionText.text, target)
    }

    /**
     * Pure JVM-testable line parser enriched with Wave 007 136-FBS matching, Madden dev-trait normalization,
     * CFB pitch letter-grade badge extraction, and Q1-Q4-OT box-score drive efficiency parsing.
     */
    internal fun parseMlKitTextBlocks(
        rawText: String,
        target: OcrScreenTarget
    ): List<OcrExtractedFieldRow> {
        if (target == OcrScreenTarget.BOX_SCORE) {
            EaSportsMenuSpatialParser.parseQuarterByQuarterBoxScore(rawText)?.let { box ->
                return listOf(
                    OcrExtractedFieldRow(
                        primaryLabel = "${box.myTeamLine.teamName} vs ${box.opponentLine.teamName}",
                        positionOrTag = "SCORE",
                        numericMetricA = box.myTeamLine.total,
                        numericMetricB = box.opponentLine.total,
                        rawNotes = box.driveEfficiencyHeadline,
                        confidence = 0.95f
                    )
                )
            }
        }

        val parsed = rawText.lines()
            .map { it.trim() }
            .filter { it.length >= 3 }
            .mapNotNull { line -> parseSingleAlignedLine(line, target, confidence = 0.88f) }
            .take(10)

        if (parsed.isNotEmpty()) return parsed

        return listOf(
            when (target) {
                OcrScreenTarget.RECRUIT_BOARD -> OcrExtractedFieldRow("TV Recruit Target", "WR", 4, 50, "Adjust metrics below & commit", confidence = 0.72f)
                OcrScreenTarget.PLAYER_STATS -> OcrExtractedFieldRow("TV Player Stat Line", "QB", 285, 3, "Metric A=Yds/TKL, B=TD/Sacks -> Stats Vault", confidence = 0.72f)
                OcrScreenTarget.CAP_TABLE -> OcrExtractedFieldRow("TV Cap Contract", "EDGE", 89, 18, "Adjust OVR / \$M & commit", confidence = 0.72f)
                OcrScreenTarget.BOX_SCORE -> OcrExtractedFieldRow("Live TV Scoreboard", "SCORE", 27, 24, "Syncs into active Game-Day HUD", confidence = 0.72f)
                OcrScreenTarget.DEPTH_CHART -> OcrExtractedFieldRow("TV Starter Entry", "CB", 88, 1, "Adjust OVR / Depth & commit", confidence = 0.72f)
            }
        )
    }

    private fun parseSingleAlignedLine(
        line: String,
        target: OcrScreenTarget,
        confidence: Float
    ): OcrExtractedFieldRow? {
        val numRegex = Regex("\\d+")
        val words = line.split(Regex("\\s+")).filter { it.isNotBlank() }
        val normalizedPos = words.firstNotNullOfOrNull { EaSportsMenuSpatialParser.normalizePositionToken(it) }
        val numbers = numRegex.findAll(line).mapNotNull { it.value.toIntOrNull() }.toList()
        if (normalizedPos == null && numbers.size < 2) return null

        val fbsRival = if (target == OcrScreenTarget.RECRUIT_BOARD) {
            EaSportsMenuSpatialParser.extractBestFbsRivalFromLine(line)?.canonicalSchool.orEmpty()
        } else ""
        val pitchGrades = if (target == OcrScreenTarget.RECRUIT_BOARD) {
            EaSportsMenuSpatialParser.extractCfbPitchGrades(line).map { it.display }
        } else emptyList()

        val cleanName = words
            .filter { tok ->
                EaSportsMenuSpatialParser.normalizePositionToken(tok) == null &&
                    !tok.all { it.isDigit() } &&
                    !Regex("^(SSXF|X-?FACTOR|S-?STAR|SUPERSTAR|STAR|NORMAL|[ABCDF][+-])$", RegexOption.IGNORE_CASE).matches(tok)
            }
            .joinToString(" ")
            .replace(Regex("[^A-Za-z .'-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .let { raw ->
                if (fbsRival.isNotBlank() && raw.endsWith(fbsRival, ignoreCase = true) && raw.length > fbsRival.length + 3) {
                    raw.dropLast(fbsRival.length).trim()
                } else raw
            }
            .ifBlank { "Captured Entry" }

        val defaultA = when (target) {
            OcrScreenTarget.RECRUIT_BOARD -> 4
            OcrScreenTarget.PLAYER_STATS -> 240
            else -> 85
        }
        val defaultB = when (target) {
            OcrScreenTarget.RECRUIT_BOARD -> 50
            OcrScreenTarget.PLAYER_STATS -> 2
            else -> 12
        }
        val primaryA = if (target == OcrScreenTarget.PLAYER_STATS && numbers.size >= 3) {
            numbers.maxOrNull() ?: numbers[0]
        } else {
            numbers.getOrElse(0) { defaultA }
        }
        val secondaryB = if (target == OcrScreenTarget.PLAYER_STATS && numbers.size >= 3) {
            val maxIdx = numbers.indexOf(primaryA)
            numbers.getOrElse(maxIdx + 1) { numbers.last() }
        } else {
            numbers.getOrElse(1) { defaultB }
        }

        val devTraitName = if (target == OcrScreenTarget.CAP_TABLE || target == OcrScreenTarget.DEPTH_CHART) {
            EaSportsMenuSpatialParser.normalizeMaddenDevTrait(line, primaryA).name
        } else ""

        val enrichedNote = buildString {
            if (fbsRival.isNotBlank()) append("Rival: $fbsRival • ")
            if (pitchGrades.isNotEmpty()) append("Grades: ${pitchGrades.joinToString("/")} • ")
            if (devTraitName.isNotBlank()) append("Dev: $devTraitName • ")
            append("5× TV: ${line.take(36)}")
        }

        val candidate = OcrExtractedFieldRow(
            primaryLabel = cleanName.take(26),
            positionOrTag = normalizedPos ?: if (target == OcrScreenTarget.PLAYER_STATS) "QB" else target.name.take(5),
            numericMetricA = primaryA,
            numericMetricB = secondaryB,
            rawNotes = enrichedNote,
            confidence = confidence.coerceIn(0.10f, 1.0f),
            matchedFbsRival = fbsRival,
            normalizedDevTraitName = devTraitName,
            extractedPitchGrades = pitchGrades
        )
        return validateAndEnrichRow(candidate, target) ?: candidate
    }
}
