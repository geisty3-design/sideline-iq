package com.sidelineiq.app.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sidelineiq.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@Serializable
data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String = "",
    val body: String = "",
    @SerialName("html_url") val htmlUrl: String = "",
    @SerialName("published_at") val publishedAt: String = "",
    val assets: List<GitHubAssetDto> = emptyList()
)

@Serializable
data class GitHubAssetDto(
    val name: String = "",
    val size: Long = 0L,
    @SerialName("browser_download_url") val browserDownloadUrl: String = ""
)

data class WaveReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val remoteWaveNumber: Int,
    val remoteRunSeq: Int,
    val remoteVersionCode: Int,
    val isMajorUpgrade: Boolean,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val isNewerThanInstalled: Boolean
)

/**
 * Queries GitHub Releases (`https://api.github.com/repos/<owner>/<repo>/releases/latest`),
 * compares the published Wave & CI run sequence against [BuildConfig.VERSION_CODE], streams
 * newer Wave APKs into scoped internal storage, and triggers an Android 18 API 38 compliant
 * explicit-URI-grant package update (`Intent.FLAG_GRANT_READ_URI_PERMISSION`).
 */
class WaveOtaUpdateManager(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun checkLatestRelease(): Result<WaveReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = BuildConfig.GITHUB_REPO
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repo/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "SidelineIQ-Android18/${BuildConfig.VERSION_NAME}")
                .get()
                .build()

            httpClient.newCall(request).execute().use { resp ->
                check(resp.isSuccessful) { "GitHub Releases HTTP ${resp.code}" }
                val raw = resp.body?.string().orEmpty()
                check(raw.isNotBlank()) { "Empty release metadata" }
                val dto = json.decodeFromString<GitHubReleaseDto>(raw)
                parseReleaseInfo(dto, BuildConfig.VERSION_CODE)
            }
        }
    }

    suspend fun downloadWaveApk(
        release: WaveReleaseInfo,
        onProgressPct: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            check(release.apkDownloadUrl.isNotBlank()) { "Release has no .apk asset attached yet" }

            // Stored under filesDir/exports/updates/ which is mapped in res/xml/file_paths.xml
            val updatesDir = File(context.filesDir, "exports/updates").apply { mkdirs() }
            val tempFile = File(updatesDir, "sideline-iq-downloading.apk.tmp")
            val destFile = File(updatesDir, "sideline-iq-wave-${release.remoteWaveNumber}.apk")

            // Clean old staged wave APKs so storage footprint stays tiny
            updatesDir.listFiles()?.forEach { f ->
                if (f != destFile) f.delete()
            }

            if (destFile.exists() && release.apkSizeBytes > 0L && destFile.length() == release.apkSizeBytes) {
                onProgressPct(100)
                return@runCatching destFile
            }

            val req = Request.Builder()
                .url(release.apkDownloadUrl)
                .header("User-Agent", "SidelineIQ-Android18/${BuildConfig.VERSION_NAME}")
                .get()
                .build()

            httpClient.newCall(req).execute().use { resp ->
                check(resp.isSuccessful) { "APK download HTTP ${resp.code}" }
                val body = checkNotNull(resp.body) { "Empty APK stream" }
                val totalBytes = if (body.contentLength() > 0) body.contentLength() else release.apkSizeBytes

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(32 * 1024)
                        var downloaded = 0L
                        var lastReported = -1
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                if (pct != lastReported) {
                                    lastReported = pct
                                    onProgressPct(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (destFile.exists()) destFile.delete()
            check(tempFile.renameTo(destFile)) { "Failed finalizing staged Wave APK" }
            onProgressPct(100)
            destFile
        }
    }

    fun canInstallPackages(): Boolean =
        context.packageManager.canRequestPackageInstalls()

    fun launchUnknownSourcesSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    /**
     * Triggers Android 18 PackageInstaller with explicit `FLAG_GRANT_READ_URI_PERMISSION`
     * (compliant with Android 18 / API 38 removal of implicit intent URI grants).
     */
    fun launchApkInstaller(apkFile: File) {
        if (!canInstallPackages()) {
            launchUnknownSourcesSettings()
            return
        }
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }

    companion object {
        private val WAVE_TAG_REGEX = Regex("wave-(\\d+).*?-b(\\d+)", RegexOption.IGNORE_CASE)
        private val LEGACY_BUILD_REGEX = Regex("-b(\\d+)$", RegexOption.IGNORE_CASE)

        internal fun parseReleaseInfo(
            dto: GitHubReleaseDto,
            installedVersionCode: Int
        ): WaveReleaseInfo {
            val waveMatch = WAVE_TAG_REGEX.find(dto.tagName)
            val remoteWave = waveMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val remoteRun = waveMatch?.groupValues?.getOrNull(2)?.toIntOrNull()
                ?: LEGACY_BUILD_REGEX.find(dto.tagName)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: 1

            val remoteVersionCode = 10_000 + (remoteWave * 100) + remoteRun.coerceIn(1, 99)
            val apkAsset = dto.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

            return WaveReleaseInfo(
                tagName = dto.tagName,
                title = dto.name.ifBlank { "Wave %03d Release".format(remoteWave) },
                changelog = dto.body.ifBlank { "Includes latest Sideline IQ Wave improvements." },
                remoteWaveNumber = remoteWave,
                remoteRunSeq = remoteRun,
                remoteVersionCode = remoteVersionCode,
                isMajorUpgrade = remoteWave > 0 && remoteWave % 5 == 0,
                apkDownloadUrl = apkAsset?.browserDownloadUrl.orEmpty(),
                apkSizeBytes = apkAsset?.size ?: 0L,
                isNewerThanInstalled = remoteVersionCode > installedVersionCode &&
                    !apkAsset?.browserDownloadUrl.isNullOrBlank()
            )
        }
    }
}
