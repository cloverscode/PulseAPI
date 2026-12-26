package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ApiDatabase
import com.example.data.local.ApiRepository
import com.example.data.model.ApiKeyLocation
import com.example.data.model.ApiRequestDraft
import com.example.data.model.AuthConfig
import com.example.data.model.AuthType
import com.example.data.model.BodyMode
import com.example.data.model.HistoryEntry
import com.example.data.model.HttpMethod
import com.example.data.model.KeyValueRow
import com.example.data.model.RequestSettings
import com.example.data.model.ResponseState
import com.example.data.model.SavedRequest
import com.example.data.network.RestClient
import com.example.data.network.RestExecutionResult
import com.example.data.util.CurlBuilder
import com.example.data.util.JsonCheckResult
import com.example.data.util.JsonTool
import com.example.data.util.UrlTool
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PrimaryDestination {
    COMPOSER, RESPONSE, LIBRARY
}

enum class ComposerTab(val label: String) {
    PARAMS("Params"),
    HEADERS("Headers"),
    BODY("Body"),
    AUTH("Auth"),
}

enum class ResponseTab(val label: String) {
    BODY("Body"),
    HEADERS("Headers"),
    RAW("Raw"),
    INFO("Info"),
}

enum class LibraryTab(val label: String) {
    HISTORY("History"),
    SAVED("Saved"),
    STARTERS("Starters"),
}

data class ApiUiState(
    val draft: ApiRequestDraft = ApiRequestDraft(),
    val responseState: ResponseState = ResponseState.Idle,
    val settings: RequestSettings = RequestSettings(),
    val destination: PrimaryDestination = PrimaryDestination.COMPOSER,
    val composerTab: ComposerTab = ComposerTab.HEADERS,
    val responseTab: ResponseTab = ResponseTab.BODY,
    val libraryTab: LibraryTab = LibraryTab.HISTORY,
    val isDarkTheme: Boolean = true,
    val jsonStatus: JsonCheckResult = JsonCheckResult.Empty,
    val prettyPrintResponse: Boolean = true,
    val wrapResponseLines: Boolean = false,
    val responseSearchQuery: String = "",
    val librarySearchQuery: String = "",
    val libraryMethodFilter: HttpMethod? = null,
    val showMethodSheet: Boolean = false,
    val showSaveDialog: Boolean = false,
    val showCurlSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val curlPreview: String = "",
    val hasUnreadResponse: Boolean = false,
)

class ApiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ApiDatabase.getInstance(application)
    private val repository = ApiRepository(db.savedRequestDao(), db.historyDao())
    private val restClient = RestClient()
    private var inFlightJob: Job? = null

    private val _uiState = MutableStateFlow(ApiUiState())
    val uiState: StateFlow<ApiUiState> = _uiState.asStateFlow()

    val savedRequests: StateFlow<List<SavedRequest>> = repository.savedRequests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyEntries: StateFlow<List<HistoryEntry>> = repository.historyEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    fun setDestination(destination: PrimaryDestination) {
        _uiState.update {
            it.copy(
                destination = destination,
                hasUnreadResponse = if (destination == PrimaryDestination.RESPONSE) false else it.hasUnreadResponse,
            )
        }
    }

    fun setComposerTab(tab: ComposerTab) = _uiState.update { it.copy(composerTab = tab) }
    fun setResponseTab(tab: ResponseTab) = _uiState.update { it.copy(responseTab = tab) }
    fun setLibraryTab(tab: LibraryTab) = _uiState.update { it.copy(libraryTab = tab) }
    fun toggleTheme() = _uiState.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    fun togglePrettyPrint() = _uiState.update { it.copy(prettyPrintResponse = !it.prettyPrintResponse) }
    fun toggleWrapLines() = _uiState.update { it.copy(wrapResponseLines = !it.wrapResponseLines) }
    fun setResponseSearchQuery(q: String) = _uiState.update { it.copy(responseSearchQuery = q) }
    fun setLibrarySearchQuery(q: String) = _uiState.update { it.copy(librarySearchQuery = q) }
    fun setLibraryMethodFilter(method: HttpMethod?) = _uiState.update {
        it.copy(libraryMethodFilter = if (it.libraryMethodFilter == method) null else method)
    }

    fun setShowMethodSheet(show: Boolean) = _uiState.update { it.copy(showMethodSheet = show) }
    fun setShowSaveDialog(show: Boolean) = _uiState.update { it.copy(showSaveDialog = show) }
    fun setShowSettingsSheet(show: Boolean) = _uiState.update { it.copy(showSettingsSheet = show) }

    fun openCurlSheet() {
        val curl = CurlBuilder.build(_uiState.value.draft)
        _uiState.update { it.copy(curlPreview = curl, showCurlSheet = true) }
    }

    fun closeCurlSheet() = _uiState.update { it.copy(showCurlSheet = false) }

    fun updateSettings(timeoutSeconds: Int, followRedirects: Boolean) {
        _uiState.update {
            it.copy(
                settings = RequestSettings(
                    timeoutSeconds = timeoutSeconds.coerceIn(5, 120),
                    followRedirects = followRedirects,
                )
            )
        }
        emitMessage("Settings updated")
    }

    fun selectMethod(method: HttpMethod) {
        _uiState.update { state ->
            val nextBodyMode = if (method.supportsBody && state.draft.bodyMode == BodyMode.NONE && method != HttpMethod.DELETE) {
                BodyMode.JSON
            } else {
                state.draft.bodyMode
            }
            state.copy(
                draft = state.draft.copy(method = method, bodyMode = nextBodyMode),
                showMethodSheet = false,
            )
        }
    }

    fun updateUrl(url: String) = _uiState.update { it.copy(draft = it.draft.copy(url = url)) }

    // Query params operations
    fun addParamRow(key: String = "", value: String = "") {
        _uiState.update { state ->
            val next = state.draft.queryParams + KeyValueRow(key = key, value = value, enabled = true)
            state.copy(draft = state.draft.copy(queryParams = next))
        }
    }

    fun updateParamRow(id: String, key: String, value: String, enabled: Boolean) {
        _uiState.update { state ->
            val next = state.draft.queryParams.map {
                if (it.id == id) it.copy(key = key, value = value, enabled = enabled) else it
            }
            state.copy(draft = state.draft.copy(queryParams = next))
        }
    }

    fun removeParamRow(id: String) {
        _uiState.update { state ->
            val filtered = state.draft.queryParams.filterNot { it.id == id }
            state.copy(draft = state.draft.copy(queryParams = filtered.ifEmpty { listOf(KeyValueRow()) }))
        }
    }

    // Headers operations
    fun addHeaderRow(key: String = "", value: String = "") {
        _uiState.update { state ->
            val existingBlank = state.draft.headers.indexOfFirst { it.key.isBlank() && it.value.isBlank() }
            val next = if (key.isNotBlank() && existingBlank >= 0) {
                state.draft.headers.toMutableList().apply {
                    this[existingBlank] = KeyValueRow(key = key, value = value, enabled = true)
                }
            } else if (key.isNotBlank()) {
                val existingSame = state.draft.headers.indexOfFirst { it.key.equals(key, ignoreCase = true) }
                if (existingSame >= 0) {
                    state.draft.headers.toMutableList().apply {
                        this[existingSame] = this[existingSame].copy(value = value, enabled = true)
                    }
                } else {
                    state.draft.headers + KeyValueRow(key = key, value = value, enabled = true)
                }
            } else {
                state.draft.headers + KeyValueRow()
            }
            state.copy(draft = state.draft.copy(headers = next))
        }
    }

    fun updateHeaderRow(id: String, key: String, value: String, enabled: Boolean) {
        _uiState.update { state ->
            val next = state.draft.headers.map {
                if (it.id == id) it.copy(key = key, value = value, enabled = enabled) else it
            }
            state.copy(draft = state.draft.copy(headers = next))
        }
    }

    fun removeHeaderRow(id: String) {
        _uiState.update { state ->
            val filtered = state.draft.headers.filterNot { it.id == id }
            state.copy(draft = state.draft.copy(headers = filtered.ifEmpty { listOf(KeyValueRow()) }))
        }
    }

    // Form fields operations
    fun addFormRow() {
        _uiState.update { state ->
            state.copy(draft = state.draft.copy(formFields = state.draft.formFields + KeyValueRow()))
        }
    }

    fun updateFormRow(id: String, key: String, value: String, enabled: Boolean) {
        _uiState.update { state ->
            val next = state.draft.formFields.map {
                if (it.id == id) it.copy(key = key, value = value, enabled = enabled) else it
            }
            state.copy(draft = state.draft.copy(formFields = next))
        }
    }

    fun removeFormRow(id: String) {
        _uiState.update { state ->
            val filtered = state.draft.formFields.filterNot { it.id == id }
            state.copy(draft = state.draft.copy(formFields = filtered.ifEmpty { listOf(KeyValueRow()) }))
        }
    }

    // Body operations
    fun selectBodyMode(mode: BodyMode) {
        _uiState.update { state ->
            val check = if (mode == BodyMode.JSON) JsonTool.validateAndFormat(state.draft.rawBody) else JsonCheckResult.Empty
            state.copy(draft = state.draft.copy(bodyMode = mode), jsonStatus = check)
        }
    }

    fun updateRawBody(raw: String) {
        _uiState.update { state ->
            val check = if (state.draft.bodyMode == BodyMode.JSON) JsonTool.validateAndFormat(raw) else JsonCheckResult.Empty
            state.copy(draft = state.draft.copy(rawBody = raw), jsonStatus = check)
        }
    }

    fun formatJsonBody() {
        val current = _uiState.value.draft.rawBody
        when (val result = JsonTool.validateAndFormat(current, indent = 2)) {
            is JsonCheckResult.Valid -> {
                _uiState.update {
                    it.copy(
                        draft = it.draft.copy(rawBody = result.formatted),
                        jsonStatus = result,
                    )
                }
                emitMessage("JSON formatted")
            }
            is JsonCheckResult.Invalid -> {
                _uiState.update { it.copy(jsonStatus = result) }
                emitMessage("Invalid JSON: ${result.message}")
            }
            JsonCheckResult.Empty -> emitMessage("Body is empty")
        }
    }

    fun minifyJsonBody() {
        val minified = JsonTool.minify(_uiState.value.draft.rawBody)
        if (minified != null) {
            _uiState.update {
                it.copy(
                    draft = it.draft.copy(rawBody = minified),
                    jsonStatus = if (minified.isEmpty()) JsonCheckResult.Empty else JsonCheckResult.Valid(minified),
                )
            }
            emitMessage("JSON minified")
        } else {
            emitMessage("Cannot minify invalid JSON")
        }
    }

    fun insertJsonSample() {
        val sample = """{
  "title": "Sample Payload",
  "count": 3,
  "enabled": true,
  "items": ["alpha", "beta"]
}"""
        updateRawBody(sample)
    }

    // Auth operations
    fun updateAuthType(type: AuthType) = _uiState.update {
        it.copy(draft = it.draft.copy(auth = it.draft.auth.copy(type = type)))
    }

    fun updateBearerToken(token: String) = _uiState.update {
        it.copy(draft = it.draft.copy(auth = it.draft.auth.copy(bearerToken = token)))
    }

    fun updateBasicAuth(username: String, password: String) = _uiState.update {
        it.copy(
            draft = it.draft.copy(
                auth = it.draft.auth.copy(basicUsername = username, basicPassword = password)
            )
        )
    }

    fun updateApiKeyAuth(name: String, value: String, location: ApiKeyLocation) = _uiState.update {
        it.copy(
            draft = it.draft.copy(
                auth = it.draft.auth.copy(
                    apiKeyName = name,
                    apiKeyValue = value,
                    apiKeyLocation = location,
                )
            )
        )
    }

    fun sendRequest(switchToResponseOnCompact: Boolean = true) {
        val currentDraft = _uiState.value.draft
        if (currentDraft.url.isBlank()) {
            emitMessage("Enter an endpoint URL first")
            return
        }

        val finalUrl = UrlTool.buildFinalUrl(currentDraft)
        inFlightJob?.cancel()
        restClient.cancelActive()

        _uiState.update {
            it.copy(
                responseState = ResponseState.Loading(
                    startedAtMs = System.currentTimeMillis(),
                    method = currentDraft.method,
                    url = finalUrl,
                ),
                responseSearchQuery = "",
                destination = if (switchToResponseOnCompact) PrimaryDestination.RESPONSE else it.destination,
                hasUnreadResponse = !switchToResponseOnCompact,
            )
        }

        inFlightJob = viewModelScope.launch {
            when (val result = restClient.execute(currentDraft, _uiState.value.settings)) {
                is RestExecutionResult.Success -> {
                    _uiState.update {
                        it.copy(
                            responseState = ResponseState.Success(result.data),
                            responseTab = ResponseTab.BODY,
                            hasUnreadResponse = !switchToResponseOnCompact && it.destination != PrimaryDestination.RESPONSE,
                        )
                    }
                    repository.recordHistory(
                        draft = currentDraft,
                        statusCode = result.data.statusCode,
                        durationMs = result.data.durationMs,
                        sizeBytes = result.data.sizeBytes,
                        errorMessage = null,
                    )
                }
                is RestExecutionResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            responseState = ResponseState.Error(
                                message = result.message,
                                detail = result.detail,
                                durationMs = result.durationMs,
                                url = result.finalUrl,
                                method = currentDraft.method,
                            ),
                            hasUnreadResponse = !switchToResponseOnCompact && it.destination != PrimaryDestination.RESPONSE,
                        )
                    }
                    repository.recordHistory(
                        draft = currentDraft,
                        statusCode = null,
                        durationMs = result.durationMs,
                        sizeBytes = 0L,
                        errorMessage = result.message,
                    )
                }
            }
        }
    }

    fun cancelRequest() {
        restClient.cancelActive()
        inFlightJob?.cancel()
        inFlightJob = null
        emitMessage("Request cancelled")
    }

    fun saveCurrentRequest(name: String, collection: String, overwrite: Boolean) {
        viewModelScope.launch {
            val draft = _uiState.value.draft
            val existingId = if (overwrite) draft.savedId else null
            val savedId = repository.saveRequest(name, collection, draft, existingId)
            _uiState.update {
                it.copy(
                    draft = it.draft.copy(
                        savedId = savedId,
                        name = name.trim().ifBlank { "${draft.method.label} ${draft.url.take(28)}" },
                        collection = collection.trim().ifBlank { "General" },
                    ),
                    showSaveDialog = false,
                )
            }
            emitMessage("Saved to ${collection.trim().ifBlank { "General" }}")
        }
    }

    fun loadDraft(draft: ApiRequestDraft, openComposer: Boolean = true) {
        val check = if (draft.bodyMode == BodyMode.JSON) JsonTool.validateAndFormat(draft.rawBody) else JsonCheckResult.Empty
        _uiState.update {
            it.copy(
                draft = draft,
                jsonStatus = check,
                destination = if (openComposer) PrimaryDestination.COMPOSER else it.destination,
            )
        }
        emitMessage("Loaded ${draft.method.label} request")
    }

    fun newBlankRequest() {
        _uiState.update {
            it.copy(
                draft = ApiRequestDraft(
                    url = "",
                    headers = listOf(
                        KeyValueRow(key = "Accept", value = "application/json", enabled = true),
                    ),
                    queryParams = listOf(KeyValueRow()),
                    bodyMode = BodyMode.NONE,
                    rawBody = "",
                    formFields = listOf(KeyValueRow()),
                    auth = AuthConfig(),
                ),
                jsonStatus = JsonCheckResult.Empty,
                responseState = ResponseState.Idle,
                destination = PrimaryDestination.COMPOSER,
            )
        }
    }

    fun deleteSavedRequest(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedRequest(id)
            if (_uiState.value.draft.savedId == id) {
                _uiState.update { it.copy(draft = it.draft.copy(savedId = null)) }
            }
            emitMessage("Removed saved request")
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            emitMessage("History cleared")
        }
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    override fun onCleared() {
        restClient.cancelActive()
        super.onCleared()
    }
}
