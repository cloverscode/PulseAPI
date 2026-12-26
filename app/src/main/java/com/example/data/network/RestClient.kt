package com.example.data.network

import android.util.Base64
import com.example.data.model.ApiKeyLocation
import com.example.data.model.ApiRequestDraft
import com.example.data.model.ApiResponseData
import com.example.data.model.AuthType
import com.example.data.model.BodyMode
import com.example.data.model.RequestSettings
import com.example.data.util.Formatters
import com.example.data.util.JsonTool
import com.example.data.util.UrlTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

sealed interface RestExecutionResult {
    data class Success(val data: ApiResponseData) : RestExecutionResult
    data class Failure(val message: String, val detail: String, val durationMs: Long, val finalUrl: String) : RestExecutionResult
}

class RestClient {
    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    @Volatile
    private var activeCall: Call? = null

    fun cancelActive() {
        activeCall?.cancel()
        activeCall = null
    }

    suspend fun execute(
        draft: ApiRequestDraft,
        settings: RequestSettings,
    ): RestExecutionResult = withContext(Dispatchers.IO) {
        val normalizedUrl = UrlTool.buildFinalUrl(draft)
        val parsedUrl = normalizedUrl.toHttpUrlOrNull()
            ?: return@withContext RestExecutionResult.Failure(
                message = "Invalid URL",
                detail = "Please enter a valid HTTP or HTTPS URL (for example: https://httpbin.org/get).",
                durationMs = 0L,
                finalUrl = normalizedUrl,
            )

        val requestBuilder = Request.Builder().url(parsedUrl)
        val sentHeaders = mutableListOf<Pair<String, String>>()
        val headerKeysLower = mutableSetOf<String>()

        // Apply custom headers
        draft.headers
            .filter { it.enabled && it.key.isNotBlank() }
            .forEach { row ->
                val name = row.key.trim()
                val value = row.value
                try {
                    requestBuilder.header(name, value)
                    sentHeaders.removeAll { it.first.equals(name, ignoreCase = true) }
                    sentHeaders.add(name to value)
                    headerKeysLower.add(name.lowercase())
                } catch (e: IllegalArgumentException) {
                    return@withContext RestExecutionResult.Failure(
                        message = "Invalid header \"$name\"",
                        detail = e.message ?: "Header names and values must only contain valid ASCII characters.",
                        durationMs = 0L,
                        finalUrl = normalizedUrl,
                    )
                }
            }

        // Apply auth headers
        when (draft.auth.type) {
            AuthType.BEARER -> if (draft.auth.bearerToken.isNotBlank()) {
                val value = "Bearer ${draft.auth.bearerToken.trim()}"
                requestBuilder.header("Authorization", value)
                sentHeaders.removeAll { it.first.equals("Authorization", ignoreCase = true) }
                sentHeaders.add("Authorization" to value)
                headerKeysLower.add("authorization")
            }
            AuthType.BASIC -> if (draft.auth.basicUsername.isNotBlank() || draft.auth.basicPassword.isNotBlank()) {
                val raw = "${draft.auth.basicUsername}:${draft.auth.basicPassword}".toByteArray(Charsets.UTF_8)
                val encoded = Base64.encodeToString(raw, Base64.NO_WRAP)
                val value = "Basic $encoded"
                requestBuilder.header("Authorization", value)
                sentHeaders.removeAll { it.first.equals("Authorization", ignoreCase = true) }
                sentHeaders.add("Authorization" to value)
                headerKeysLower.add("authorization")
            }
            AuthType.API_KEY -> if (
                draft.auth.apiKeyLocation == ApiKeyLocation.HEADER &&
                draft.auth.apiKeyName.isNotBlank()
            ) {
                val name = draft.auth.apiKeyName.trim()
                val value = draft.auth.apiKeyValue
                requestBuilder.header(name, value)
                sentHeaders.removeAll { it.first.equals(name, ignoreCase = true) }
                sentHeaders.add(name to value)
                headerKeysLower.add(name.lowercase())
            }
            AuthType.NONE -> Unit
        }

        // Build request body
        val explicitContentType = sentHeaders
            .firstOrNull { it.first.equals("Content-Type", ignoreCase = true) }
            ?.second

        var bodyPreview = ""
        val requestBody: RequestBody? = if (draft.method.supportsBody) {
            when (draft.bodyMode) {
                BodyMode.NONE -> {
                    if (draft.method.label in listOf("POST", "PUT", "PATCH")) {
                        "".toRequestBody(null)
                    } else {
                        null
                    }
                }
                BodyMode.JSON, BodyMode.TEXT, BodyMode.XML -> {
                    val mime = explicitContentType ?: draft.bodyMode.contentType ?: "text/plain"
                    bodyPreview = draft.rawBody
                    if (!headerKeysLower.contains("content-type")) {
                        sentHeaders.add("Content-Type" to mime)
                    }
                    draft.rawBody.toRequestBody(mime.toMediaTypeOrNull())
                }
                BodyMode.FORM_URLENCODED -> {
                    val formBuilder = FormBody.Builder()
                    val pairs = mutableListOf<String>()
                    draft.formFields
                        .filter { it.enabled && it.key.isNotBlank() }
                        .forEach { row ->
                            formBuilder.add(row.key.trim(), row.value)
                            pairs.add("${row.key.trim()}=${row.value}")
                        }
                    bodyPreview = pairs.joinToString("&")
                    if (!headerKeysLower.contains("content-type")) {
                        sentHeaders.add("Content-Type" to "application/x-www-form-urlencoded")
                    }
                    formBuilder.build()
                }
                BodyMode.MULTIPART -> {
                    val mpBuilder = MultipartBody.Builder().setType(MultipartBody.FORM)
                    val pairs = mutableListOf<String>()
                    draft.formFields
                        .filter { it.enabled && it.key.isNotBlank() }
                        .forEach { row ->
                            mpBuilder.addFormDataPart(row.key.trim(), row.value)
                            pairs.add("${row.key.trim()}: ${row.value}")
                        }
                    bodyPreview = pairs.joinToString("\n")
                    if (pairs.isEmpty()) {
                        "".toRequestBody(null)
                    } else {
                        mpBuilder.build()
                    }
                }
            }
        } else {
            null
        }

        try {
            requestBuilder.method(draft.method.label, requestBody)
        } catch (e: IllegalArgumentException) {
            return@withContext RestExecutionResult.Failure(
                message = "Unsupported method configuration",
                detail = e.message ?: "Method ${draft.method.label} cannot carry this body.",
                durationMs = 0L,
                finalUrl = normalizedUrl,
            )
        }

        val timeoutSec = settings.timeoutSeconds.coerceIn(5, 120).toLong()
        val client = baseClient.newBuilder()
            .connectTimeout(timeoutSec, TimeUnit.SECONDS)
            .readTimeout(timeoutSec, TimeUnit.SECONDS)
            .writeTimeout(timeoutSec, TimeUnit.SECONDS)
            .followRedirects(settings.followRedirects)
            .followSslRedirects(settings.followRedirects)
            .build()

        val call = client.newCall(requestBuilder.build())
        activeCall = call
        val startNanos = System.nanoTime()

        try {
            val response = call.await()
            val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)

            response.use { res ->
                val headersList = mutableListOf<Pair<String, String>>()
                for (i in 0 until res.headers.size) {
                    headersList.add(res.headers.name(i) to res.headers.value(i))
                }

                val maxPreviewBytes = 1_500_000L // 1.5 MB safety cap for mobile editor performance
                val rawBytes = res.body?.bytes() ?: ByteArray(0)
                val sizeBytes = rawBytes.size.toLong()
                val isTruncated = sizeBytes > maxPreviewBytes
                val sliceBytes = if (isTruncated) rawBytes.copyOf(maxPreviewBytes.toInt()) else rawBytes
                val bodyText = String(sliceBytes, Charsets.UTF_8)

                val contentType = res.header("Content-Type") ?: "unknown"
                val isJson = JsonTool.looksLikeJson(bodyText, contentType)

                var redirects = 0
                var prior = res.priorResponse
                while (prior != null) {
                    redirects++
                    prior = prior.priorResponse
                }

                val tlsInfo = res.handshake?.let { hs ->
                    "${hs.tlsVersion.javaName} • ${hs.cipherSuite.javaName}"
                }

                val data = ApiResponseData(
                    statusCode = res.code,
                    statusMessage = Formatters.reasonPhrase(res.code, res.message),
                    durationMs = elapsedMs,
                    sizeBytes = sizeBytes,
                    protocol = res.protocol.toString().uppercase(),
                    contentType = contentType,
                    finalUrl = res.request.url.toString(),
                    redirectCount = redirects,
                    tlsInfo = tlsInfo,
                    headers = headersList,
                    body = bodyText,
                    isJson = isJson,
                    isTruncated = isTruncated,
                    requestMethod = draft.method,
                    requestUrl = normalizedUrl,
                    requestHeaders = sentHeaders,
                    requestBodyPreview = bodyPreview,
                )
                RestExecutionResult.Success(data)
            }
        } catch (e: IOException) {
            val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
            val isCancelled = call.isCanceled()
            RestExecutionResult.Failure(
                message = if (isCancelled) "Request cancelled" else (e.javaClass.simpleName),
                detail = if (isCancelled) {
                    "You cancelled the request before the server responded."
                } else {
                    e.message ?: "Unable to reach the server. Check your URL and internet connection."
                },
                durationMs = elapsedMs,
                finalUrl = normalizedUrl,
            )
        } finally {
            activeCall = null
        }
    }
}

private suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    cont.invokeOnCancellation {
        cancel()
    }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            if (!cont.isCancelled) cont.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
            cont.resume(response)
        }
    })
}
