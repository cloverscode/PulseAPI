package com.example.data.model

import java.util.UUID

enum class HttpMethod(val label: String, val supportsBody: Boolean) {
    GET("GET", false),
    POST("POST", true),
    PUT("PUT", true),
    PATCH("PATCH", true),
    DELETE("DELETE", true),
    HEAD("HEAD", false),
    OPTIONS("OPTIONS", false);

    companion object {
        fun fromString(value: String): HttpMethod =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: GET
    }
}

enum class BodyMode(val label: String, val contentType: String?) {
    NONE("None", null),
    JSON("JSON", "application/json"),
    TEXT("Text", "text/plain"),
    XML("XML", "application/xml"),
    FORM_URLENCODED("Form URL", "application/x-www-form-urlencoded"),
    MULTIPART("Multipart", "multipart/form-data");

    companion object {
        fun fromString(value: String): BodyMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}

enum class AuthType(val label: String) {
    NONE("No Auth"),
    BEARER("Bearer Token"),
    BASIC("Basic Auth"),
    API_KEY("API Key");

    companion object {
        fun fromString(value: String): AuthType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}

enum class ApiKeyLocation(val label: String) {
    HEADER("Header"),
    QUERY("Query Param");

    companion object {
        fun fromString(value: String): ApiKeyLocation =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: HEADER
    }
}

data class KeyValueRow(
    val id: String = UUID.randomUUID().toString(),
    val key: String = "",
    val value: String = "",
    val enabled: Boolean = true,
)

data class AuthConfig(
    val type: AuthType = AuthType.NONE,
    val bearerToken: String = "",
    val basicUsername: String = "",
    val basicPassword: String = "",
    val apiKeyName: String = "X-API-Key",
    val apiKeyValue: String = "",
    val apiKeyLocation: ApiKeyLocation = ApiKeyLocation.HEADER,
)

data class RequestSettings(
    val timeoutSeconds: Int = 30,
    val followRedirects: Boolean = true,
)

data class ApiRequestDraft(
    val savedId: Long? = null,
    val name: String = "",
    val collection: String = "General",
    val method: HttpMethod = HttpMethod.GET,
    val url: String = "https://httpbin.org/get",
    val queryParams: List<KeyValueRow> = listOf(KeyValueRow()),
    val headers: List<KeyValueRow> = listOf(
        KeyValueRow(key = "Accept", value = "application/json", enabled = true),
        KeyValueRow(key = "User-Agent", value = "PulseAPI/1.0 (Android)", enabled = true),
    ),
    val bodyMode: BodyMode = BodyMode.NONE,
    val rawBody: String = "",
    val formFields: List<KeyValueRow> = listOf(KeyValueRow()),
    val auth: AuthConfig = AuthConfig(),
)

sealed interface ResponseState {
    data object Idle : ResponseState
    data class Loading(val startedAtMs: Long, val method: HttpMethod, val url: String) : ResponseState
    data class Success(val data: ApiResponseData) : ResponseState
    data class Error(
        val message: String,
        val detail: String,
        val durationMs: Long,
        val url: String,
        val method: HttpMethod,
    ) : ResponseState
}

data class ApiResponseData(
    val statusCode: Int,
    val statusMessage: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val protocol: String,
    val contentType: String,
    val finalUrl: String,
    val redirectCount: Int,
    val tlsInfo: String?,
    val headers: List<Pair<String, String>>,
    val body: String,
    val isJson: Boolean,
    val isTruncated: Boolean,
    val requestMethod: HttpMethod,
    val requestUrl: String,
    val requestHeaders: List<Pair<String, String>>,
    val requestBodyPreview: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

data class SavedRequest(
    val id: Long,
    val name: String,
    val collection: String,
    val draft: ApiRequestDraft,
    val updatedAtMs: Long,
)

data class HistoryEntry(
    val id: Long,
    val method: HttpMethod,
    val url: String,
    val statusCode: Int?,
    val durationMs: Long,
    val sizeBytes: Long,
    val errorMessage: String?,
    val timestampMs: Long,
    val draft: ApiRequestDraft,
)

data class ApiPreset(
    val title: String,
    val description: String,
    val draft: ApiRequestDraft,
)

val QuickHeaderPresets = listOf(
    "Accept" to "application/json",
    "Content-Type" to "application/json",
    "Cache-Control" to "no-cache",
    "Accept-Language" to "en-US,en;q=0.9",
    "X-Request-ID" to "pulse-req-001",
    "Origin" to "https://pulseapi.local",
)

val StarterApiPresets = listOf(
    ApiPreset(
        title = "Inspect GET Request",
        description = "Echoes your headers and query params live",
        draft = ApiRequestDraft(
            name = "Echo GET",
            collection = "Starter",
            method = HttpMethod.GET,
            url = "https://httpbin.org/get",
            queryParams = listOf(
                KeyValueRow(key = "env", value = "android", enabled = true),
                KeyValueRow(key = "page", value = "1", enabled = true),
            ),
            headers = listOf(
                KeyValueRow(key = "Accept", value = "application/json", enabled = true),
                KeyValueRow(key = "X-Client", value = "PulseAPI", enabled = true),
            ),
            bodyMode = BodyMode.NONE,
        ),
    ),
    ApiPreset(
        title = "Send JSON POST",
        description = "Test custom JSON payload & response echo",
        draft = ApiRequestDraft(
            name = "Echo JSON POST",
            collection = "Starter",
            method = HttpMethod.POST,
            url = "https://httpbin.org/post",
            headers = listOf(
                KeyValueRow(key = "Accept", value = "application/json", enabled = true),
                KeyValueRow(key = "Content-Type", value = "application/json", enabled = true),
            ),
            bodyMode = BodyMode.JSON,
            rawBody = """{
  "name": "PulseAPI Client",
  "version": 1.0,
  "active": true,
  "tags": ["kotlin", "compose", "rest"]
}""",
        ),
    ),
    ApiPreset(
        title = "Create Post (Mock API)",
        description = "JSONPlaceholder REST resource creation",
        draft = ApiRequestDraft(
            name = "Create Post",
            collection = "Starter",
            method = HttpMethod.POST,
            url = "https://jsonplaceholder.typicode.com/posts",
            headers = listOf(
                KeyValueRow(key = "Accept", value = "application/json", enabled = true),
                KeyValueRow(key = "Content-Type", value = "application/json; charset=utf-8", enabled = true),
            ),
            bodyMode = BodyMode.JSON,
            rawBody = """{
  "title": "Testing from Android",
  "body": "Sent via PulseAPI with custom headers and JSON payload.",
  "userId": 42
}""",
        ),
    ),
    ApiPreset(
        title = "Bearer Auth Echo",
        description = "Verify Authorization header formatting",
        draft = ApiRequestDraft(
            name = "Bearer Echo",
            collection = "Starter",
            method = HttpMethod.GET,
            url = "https://httpbin.org/headers",
            headers = listOf(
                KeyValueRow(key = "Accept", value = "application/json", enabled = true),
            ),
            auth = AuthConfig(
                type = AuthType.BEARER,
                bearerToken = "demo_token_pulse_2026",
            ),
        ),
    ),
)
