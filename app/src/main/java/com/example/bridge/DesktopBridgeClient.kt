package com.example.bridge

import com.example.core.model.BridgeConnectionState
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import java.net.URI
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class BridgeHealthResponse(
    val status: String = "ok",
    val serverName: String = "ROXY Desktop",
    val version: String = "0.1.0",
)

@JsonClass(generateAdapter = true)
data class BridgeChatRequest(
    val message: String,
    val model: String,
    val historyCount: Int,
    val authorizedCapabilities: List<String>,
)

@JsonClass(generateAdapter = true)
data class BridgeChatResponse(
    val reply: String,
    val modelUsed: String = "desktop-companion",
)

/**
 * REST contract for pairing this Android companion with a local ROXY desktop server.
 * Desktop implementations expose GET /health and POST /api/v1/assistant/message.
 */
interface RoxyDesktopApi {
    @GET("health")
    suspend fun checkHealth(
        @Header("Authorization") authorization: String? = null,
    ): BridgeHealthResponse

    @POST("api/v1/assistant/message")
    suspend fun sendMessage(
        @Body request: BridgeChatRequest,
        @Header("Authorization") authorization: String? = null,
    ): BridgeChatResponse
}

/**
 * Companion backend bridge client using Retrofit + OkHttp.
 * Security decision: the optional bearer pairing token stays strictly in memory for the
 * active session and is never persisted to Firestore or logged.
 */
class DesktopBridgeClient {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                // Never log Authorization headers or request bodies containing user prompts.
                level = HttpLoggingInterceptor.Level.BASIC
                redactHeader("Authorization")
            },
        )
        .build()

    private var activeWebSocket: WebSocket? = null

    private fun normalizeBaseUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a companion backend URL first."))
        }
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase()
            if (scheme != "https" && scheme != "http") {
                return Result.failure(IllegalArgumentException("URL must start with https:// or http://"))
            }
            if (uri.host.isNullOrBlank()) {
                return Result.failure(IllegalArgumentException("URL is missing a valid hostname."))
            }
            val normalized = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
            Result.success(normalized)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid backend URL format."))
        }
    }

    private fun buildApi(baseUrl: String): RoxyDesktopApi =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RoxyDesktopApi::class.java)

    private fun bearerHeader(token: String): String? =
        token.trim().takeIf { it.isNotEmpty() }?.let { "Bearer $it" }

    suspend fun testConnection(
        baseUrl: String,
        pairingToken: String,
    ): BridgeConnectionState = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl).getOrElse { err ->
            return@withContext BridgeConnectionState.Error(err.message ?: "Invalid URL")
        }
        try {
            val start = System.currentTimeMillis()
            val health = buildApi(normalized).checkHealth(bearerHeader(pairingToken))
            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            BridgeConnectionState.Connected(
                latencyMs = latency,
                serverName = health.serverName.ifBlank { "ROXY Desktop" },
                version = health.version.ifBlank { "0.1" },
            )
        } catch (e: Exception) {
            BridgeConnectionState.Error(
                e.localizedMessage ?: "Unable to reach companion server. Verify URL and network.",
            )
        }
    }

    suspend fun sendCompanionMessage(
        baseUrl: String,
        pairingToken: String,
        message: String,
        model: String,
        historyCount: Int,
        authorizedCapabilities: List<String>,
    ): Result<BridgeChatResponse> = withContext(Dispatchers.IO) {
        val normalized = normalizeBaseUrl(baseUrl).getOrElse { err ->
            return@withContext Result.failure(err)
        }
        try {
            val response = buildApi(normalized).sendMessage(
                request = BridgeChatRequest(
                    message = message,
                    model = model,
                    historyCount = historyCount,
                    authorizedCapabilities = authorizedCapabilities,
                ),
                authorization = bearerHeader(pairingToken),
            )
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Optional real-time WebSocket channel hook for future streaming telemetry from desktop.
     */
    fun connectEventSocket(
        baseUrl: String,
        pairingToken: String,
        onEvent: (String) -> Unit,
        onClosed: (String) -> Unit,
    ): Result<Unit> {
        val normalized = normalizeBaseUrl(baseUrl).getOrElse { return Result.failure(it) }
        val wsUrl = normalized
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://") + "ws/events"

        disconnectEventSocket()
        val requestBuilder = Request.Builder().url(wsUrl)
        bearerHeader(pairingToken)?.let { requestBuilder.addHeader("Authorization", it) }

        activeWebSocket = okHttpClient.newWebSocket(
            requestBuilder.build(),
            object : WebSocketListener() {
                override fun onMessage(webSocket: WebSocket, text: String) {
                    onEvent(text)
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    onClosed(t.localizedMessage ?: "WebSocket disconnected")
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    onClosed(reason.ifBlank { "Connection closed" })
                }
            },
        )
        return Result.success(Unit)
    }

    fun disconnectEventSocket() {
        activeWebSocket?.close(1000, "Client closing")
        activeWebSocket = null
    }
}
