package com.sidelineiq.app.data.remote

import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.data.local.entity.MaddenPlayerContractEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * DTOs matching the Madden NFL 27 Companion App's Franchise Data Export JSON schema
 * staged via a Firebase Cloud Function Webhook (`GET /latestRosterExport?leagueId=...`).
 */
@Serializable
data class MaddenCompanionRosterPayload(
    val leagueId: String = "DEFAULT_LEAGUE",
    val exportedAtEpochMs: Long = 0L,
    @SerialName("rosterInfoList")
    val rosterInfoList: List<MaddenCompanionPlayerDto> = emptyList()
)

@Serializable
data class MaddenCompanionPlayerDto(
    val rosterId: Long,
    val firstName: String,
    val lastName: String,
    val position: String,
    val age: Int,
    val playerBestOvr: Int,
    /** EA Companion App devTrait codes: 0=Normal, 1=Star, 2=Superstar, 3=X-Factor */
    val devTrait: Int = 0,
    val contractYearsLeft: Int = 1,
    /** EA exports cap amounts in $10,000 units or raw dollars; we normalize both cleanly */
    val contractSalary: Long = 2_000_000L,
    val contractBonus: Long = 500_000L,
    val capReleasePenalty: Long = 500_000L,
    val depthChartOrder: Int = 1
) {
    fun toRoomEntity(maddenProgramId: Long): MaddenPlayerContractEntity {
        val mappedDev = when (devTrait) {
            3 -> MaddenDevTrait.X_FACTOR
            2 -> MaddenDevTrait.SUPERSTAR
            1 -> MaddenDevTrait.STAR
            else -> MaddenDevTrait.NORMAL
        }
        val years = contractYearsLeft.coerceIn(1, 7)
        val totalBaseM = normalizeDollarsToMillions(contractSalary) / years.toDouble()
        val totalBonusM = normalizeDollarsToMillions(contractBonus) / years.toDouble()
        val penaltyM = normalizeDollarsToMillions(capReleasePenalty)

        return MaddenPlayerContractEntity(
            programId = maddenProgramId,
            externalMaddenRosterId = "MAD27_COMP_$rosterId",
            fullName = "$firstName $lastName".trim(),
            position = position.uppercase(),
            depthOrder = depthChartOrder.coerceAtLeast(1),
            age = age.coerceIn(20, 45),
            overallRating = playerBestOvr.coerceIn(40, 99),
            devTrait = mappedDev,
            contractYearsLeft = years,
            baseSalaryMillions = ((totalBaseM * 10.0).toInt()) / 10.0,
            proratedBonusMillions = ((totalBonusM * 10.0).toInt()) / 10.0,
            totalPenaltyDeadCapMillions = ((penaltyM * 10.0).toInt()) / 10.0,
            plannedCapAction = CapActionType.KEEP
        )
    }

    private fun normalizeDollarsToMillions(raw: Long): Double = when {
        raw >= 100_000L -> raw.toDouble() / 1_000_000.0
        else -> (raw.toDouble() * 10_000.0) / 1_000_000.0
    }
}

data class WebhookPullResult(
    val payload: MaddenCompanionRosterPayload,
    val payloadSha256: String
)

class MaddenCompanionWebhookClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchLatestExport(webhookBaseUrl: String, leagueId: String): Result<WebhookPullResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val separator = if (webhookBaseUrl.contains("?")) "&" else "?"
                val url = "${webhookBaseUrl.trimEnd('/')}${separator}leagueId=$leagueId"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    check(response.isSuccessful) { "Webhook HTTP ${response.code}" }
                    val rawBody = response.body?.string().orEmpty()
                    check(rawBody.isNotBlank()) { "Empty webhook payload" }
                    val parsed = json.decodeFromString<MaddenCompanionRosterPayload>(rawBody)
                    WebhookPullResult(
                        payload = parsed,
                        payloadSha256 = sha256Hex(rawBody)
                    )
                }
            }
        }

    fun parseRawJsonExport(rawJson: String): WebhookPullResult {
        val parsed = json.decodeFromString<MaddenCompanionRosterPayload>(rawJson)
        return WebhookPullResult(
            payload = parsed,
            payloadSha256 = sha256Hex(rawJson)
        )
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }
}
