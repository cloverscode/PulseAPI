package com.example.data.util

import android.util.Base64
import com.example.data.model.ApiKeyLocation
import com.example.data.model.ApiRequestDraft
import com.example.data.model.AuthType
import com.example.data.model.BodyMode
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

sealed interface JsonCheckResult {
    data object Empty : JsonCheckResult
    data class Valid(val formatted: String) : JsonCheckResult
    data class Invalid(val message: String) : JsonCheckResult
}

object JsonTool {
    fun validateAndFormat(raw: String, indent: Int = 2): JsonCheckResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return JsonCheckResult.Empty
        return try {
            val tokener = JSONTokener(trimmed)
            val parsed = tokener.nextValue()
            // Check for unexpected trailing tokens
            val leftover = trimmed.indexOfFirst { !it.isWhitespace() }
            if (tokener.more() && leftover >= 0) {
                val remainder = trimmed.substringAfterLast('}').trim()
                if (parsed is JSONObject && remainder.isNotEmpty() && !trimmed.endsWith("}")) {
                    return JsonCheckResult.Invalid("Unexpected trailing characters after JSON object")
                }
            }
            val out = when (parsed) {
                is JSONObject -> parsed.toString(indent)
                is JSONArray -> parsed.toString(indent)
                else -> return JsonCheckResult.Invalid("Root value must be a JSON object or array")
            }
            JsonCheckResult.Valid(out)
        } catch (e: Exception) {
            JsonCheckResult.Invalid(e.message?.replace("org.json.JSONException: ", "") ?: "Invalid JSON")
        }
    }

    fun tryPrettyPrint(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return raw
        return when {
            trimmed.startsWith("{") -> runCatching { JSONObject(trimmed).toString(2) }.getOrDefault(raw)
            trimmed.startsWith("[") -> runCatching { JSONArray(trimmed).toString(2) }.getOrDefault(raw)
            else -> raw
        }
    }

    fun minify(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return runCatching {
            when {
                trimmed.startsWith("{") -> JSONObject(trimmed).toString()
                trimmed.startsWith("[") -> JSONArray(trimmed).toString()
                else -> null
            }
        }.getOrNull()
    }

    fun looksLikeJson(raw: String, contentType: String = ""): Boolean {
        if (contentType.contains("json", ignoreCase = true)) return true
        val trimmed = raw.trim()
        return (trimmed.startsWith("{") && trimmed.endsWith("}")) ||
            (trimmed.startsWith("[") && trimmed.endsWith("]"))
    }
}

object UrlTool {
    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    fun buildFinalUrl(draft: ApiRequestDraft): String {
        val normalized = normalizeUrl(draft.url)
        val parsed = normalized.toHttpUrlOrNull() ?: return normalized
        val builder = parsed.newBuilder()

        // Add enabled query rows (avoid blindly duplicating if already identical in base URL)
        val existingNames = parsed.queryParameterNames
        draft.queryParams
            .filter { it.enabled && it.key.isNotBlank() }
            .forEach { row ->
                val key = row.key.trim()
                if (key in existingNames) {
                    builder.setQueryParameter(key, row.value)
                } else {
                    builder.addQueryParameter(key, row.value)
                }
            }

        if (draft.auth.type == AuthType.API_KEY &&
            draft.auth.apiKeyLocation == ApiKeyLocation.QUERY &&
            draft.auth.apiKeyName.isNotBlank()
        ) {
            builder.setQueryParameter(draft.auth.apiKeyName.trim(), draft.auth.apiKeyValue)
        }

        return builder.build().toString()
    }
}

object CurlBuilder {
    fun build(draft: ApiRequestDraft): String {
        val sb = StringBuilder()
        sb.append("curl -X ${draft.method.label}")

        val finalUrl = UrlTool.buildFinalUrl(draft).ifBlank { "https://example.com" }
        sb.append(" \\\n  '${escapeSingleQuotes(finalUrl)}'")

        val headerMap = linkedMapOf<String, String>()
        draft.headers
            .filter { it.enabled && it.key.isNotBlank() }
            .forEach { headerMap[it.key.trim()] = it.value }

        when (draft.auth.type) {
            AuthType.BEARER -> if (draft.auth.bearerToken.isNotBlank()) {
                headerMap["Authorization"] = "Bearer ${draft.auth.bearerToken.trim()}"
            }
            AuthType.BASIC -> if (draft.auth.basicUsername.isNotBlank() || draft.auth.basicPassword.isNotBlank()) {
                val raw = "${draft.auth.basicUsername}:${draft.auth.basicPassword}".toByteArray(Charsets.UTF_8)
                val encoded = Base64.encodeToString(raw, Base64.NO_WRAP)
                headerMap["Authorization"] = "Basic $encoded"
            }
            AuthType.API_KEY -> if (
                draft.auth.apiKeyLocation == ApiKeyLocation.HEADER &&
                draft.auth.apiKeyName.isNotBlank()
            ) {
                headerMap[draft.auth.apiKeyName.trim()] = draft.auth.apiKeyValue
            }
            AuthType.NONE -> Unit
        }

        if (draft.method.supportsBody && draft.bodyMode.contentType != null) {
            val hasContentType = headerMap.keys.any { it.equals("Content-Type", ignoreCase = true) }
            if (!hasContentType && draft.bodyMode != BodyMode.MULTIPART) {
                headerMap["Content-Type"] = draft.bodyMode.contentType
            }
        }

        headerMap.forEach { (k, v) ->
            sb.append(" \\\n  -H '${escapeSingleQuotes("$k: $v")}'")
        }

        if (draft.method.supportsBody) {
            when (draft.bodyMode) {
                BodyMode.JSON, BodyMode.TEXT, BodyMode.XML -> {
                    if (draft.rawBody.isNotBlank()) {
                        sb.append(" \\\n  -d '${escapeSingleQuotes(draft.rawBody)}'")
                    }
                }
                BodyMode.FORM_URLENCODED -> {
                    draft.formFields
                        .filter { it.enabled && it.key.isNotBlank() }
                        .forEach {
                            sb.append(" \\\n  --data-urlencode '${escapeSingleQuotes("${it.key}=${it.value}")}'")
                        }
                }
                BodyMode.MULTIPART -> {
                    draft.formFields
                        .filter { it.enabled && it.key.isNotBlank() }
                        .forEach {
                            sb.append(" \\\n  -F '${escapeSingleQuotes("${it.key}=${it.value}")}'")
                        }
                }
                BodyMode.NONE -> Unit
            }
        }

        return sb.toString()
    }

    private fun escapeSingleQuotes(input: String): String = input.replace("'", "'\"'\"'")
}

object Formatters {
    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "0 B"
        return when {
            bytes < 1024 -> "$bytes B"
            bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> String.format(Locale.US, "%.2f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun formatDuration(ms: Long): String {
        return when {
            ms < 1000 -> "$ms ms"
            else -> String.format(Locale.US, "%.2f s", ms / 1000.0)
        }
    }

    fun formatRelativeTime(timestampMs: Long): String {
        val diff = abs(System.currentTimeMillis() - timestampMs)
        return when {
            diff < 60_000L -> "Just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
            else -> SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(timestampMs))
        }
    }

    fun reasonPhrase(code: Int, rawMessage: String): String {
        if (rawMessage.isNotBlank()) return rawMessage
        return when (code) {
            200 -> "OK"
            201 -> "Created"
            202 -> "Accepted"
            204 -> "No Content"
            301 -> "Moved Permanently"
            302 -> "Found"
            304 -> "Not Modified"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            405 -> "Method Not Allowed"
            408 -> "Request Timeout"
            409 -> "Conflict"
            422 -> "Unprocessable Entity"
            429 -> "Too Many Requests"
            500 -> "Internal Server Error"
            502 -> "Bad Gateway"
            503 -> "Service Unavailable"
            504 -> "Gateway Timeout"
            else -> "HTTP $code"
        }
    }
}
