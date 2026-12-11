package com.studiodroid.ide.github

import com.studiodroid.ide.util.AppFailure
import com.studiodroid.ide.util.AppResult
import com.studiodroid.ide.util.DispatcherProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.coroutines.coroutineContext

@Serializable
private data class DeviceCodeResponse(
    @SerialName("device_code") val deviceCode: String = "",
    @SerialName("user_code") val userCode: String = "",
    @SerialName("verification_uri") val verificationUri: String = "https://github.com/login/device",
    @SerialName("expires_in") val expiresIn: Int = 900,
    @SerialName("interval") val interval: Int = 5,
    val error: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
)

@Serializable
private data class DeviceTokenResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("token_type") val tokenType: String? = null,
    val scope: String? = null,
    val error: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
    val interval: Int? = null,
)

data class ActiveDeviceFlow(
    val deviceCode: String,
    val uiState: DeviceCodeState,
)

class GitHubAuthService(
    private val httpClient: OkHttpClient,
    private val json: Json,
    private val dispatchers: DispatcherProvider,
) {
    suspend fun requestDeviceCode(clientId: String): AppResult<ActiveDeviceFlow> =
        withContext(dispatchers.io) {
            val cleanId = clientId.trim()
            if (cleanId.isBlank()) {
                return@withContext AppResult.Error(
                    AppFailure.Validation("Enter a GitHub OAuth App Client ID with Device Flow enabled."),
                )
            }

            val body = FormBody.Builder()
                .add("client_id", cleanId)
                .add("scope", "repo workflow")
                .build()

            val request = Request.Builder()
                .url("https://github.com/login/device/code")
                .header("Accept", "application/json")
                .post(body)
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext AppResult.Error(
                            AppFailure.Unknown("GitHub returned HTTP ${response.code}: ${raw.take(200)}"),
                        )
                    }
                    val parsed = json.decodeFromString<DeviceCodeResponse>(raw)
                    if (!parsed.error.isNullOrBlank()) {
                        return@withContext AppResult.Error(
                            AppFailure.Validation(parsed.errorDescription ?: parsed.error),
                        )
                    }
                    if (parsed.deviceCode.isBlank() || parsed.userCode.isBlank()) {
                        return@withContext AppResult.Error(
                            AppFailure.Unknown("Invalid device code response from GitHub."),
                        )
                    }
                    AppResult.Success(
                        ActiveDeviceFlow(
                            deviceCode = parsed.deviceCode,
                            uiState = DeviceCodeState(
                                userCode = parsed.userCode,
                                verificationUri = parsed.verificationUri,
                                expiresInSeconds = parsed.expiresIn,
                                intervalSeconds = parsed.interval.coerceAtLeast(5),
                            ),
                        ),
                    )
                }
            } catch (e: IOException) {
                AppResult.Error(AppFailure.NoInternet("Unable to reach GitHub. Check your internet connection."))
            } catch (e: Exception) {
                AppResult.Error(AppFailure.Unknown(e.message ?: "Failed to start GitHub Device Flow.", e))
            }
        }

    suspend fun pollForAccessToken(
        clientId: String,
        flow: ActiveDeviceFlow,
    ): AppResult<String> = withContext(dispatchers.io) {
        var pollIntervalSec = flow.uiState.intervalSeconds.coerceAtLeast(5)
        val deadlineMs = System.currentTimeMillis() + (flow.uiState.expiresInSeconds * 1_000L)

        while (coroutineContext.isActive && System.currentTimeMillis() < deadlineMs) {
            delay(pollIntervalSec * 1_000L)

            val body = FormBody.Builder()
                .add("client_id", clientId.trim())
                .add("device_code", flow.deviceCode)
                .add("grant_type", "urn:ietf:params:oauth:grant-type:device_code")
                .build()

            val request = Request.Builder()
                .url("https://github.com/login/oauth/access_token")
                .header("Accept", "application/json")
                .post(body)
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        return@withContext AppResult.Error(
                            AppFailure.Unknown("Token polling failed (HTTP ${response.code})."),
                        )
                    }
                    val parsed = json.decodeFromString<DeviceTokenResponse>(raw)
                    if (!parsed.accessToken.isNullOrBlank()) {
                        return@withContext AppResult.Success(parsed.accessToken)
                    }
                    when (parsed.error) {
                        "authorization_pending" -> Unit
                        "slow_down" -> {
                            pollIntervalSec = (parsed.interval ?: (pollIntervalSec + 5)).coerceAtLeast(pollIntervalSec + 5)
                        }
                        "expired_token" -> {
                            return@withContext AppResult.Error(
                                AppFailure.Validation("Device code expired. Request a new code."),
                            )
                        }
                        "access_denied" -> {
                            return@withContext AppResult.Error(
                                AppFailure.Validation("Authorization was cancelled on GitHub."),
                            )
                        }
                        else -> {
                            return@withContext AppResult.Error(
                                AppFailure.Unknown(parsed.errorDescription ?: parsed.error ?: "Unknown OAuth error."),
                            )
                        }
                    }
                }
            } catch (e: IOException) {
                // Keep polling briefly on transient network hiccup
                delay(2_000L)
            } catch (e: Exception) {
                return@withContext AppResult.Error(AppFailure.Unknown(e.message ?: "Polling failed.", e))
            }
        }

        AppResult.Error(AppFailure.Validation("Device code expired before authorization completed."))
    }
}
