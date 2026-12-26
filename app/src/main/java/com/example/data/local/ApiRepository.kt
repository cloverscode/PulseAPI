package com.example.data.local

import com.example.data.local.EntityMappers.toModel
import com.example.data.model.ApiRequestDraft
import com.example.data.model.HistoryEntry
import com.example.data.model.SavedRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ApiRepository(
    private val savedRequestDao: SavedRequestDao,
    private val historyDao: HistoryDao,
) {
    val savedRequests: Flow<List<SavedRequest>> = savedRequestDao.observeAll()
        .map { list -> list.map { it.toModel() } }

    val historyEntries: Flow<List<HistoryEntry>> = historyDao.observeRecent()
        .map { list -> list.map { it.toModel() } }

    suspend fun saveRequest(
        name: String,
        collection: String,
        draft: ApiRequestDraft,
        overwriteExistingId: Long? = null,
    ): Long {
        val entity = SavedRequestEntity(
            id = overwriteExistingId ?: 0L,
            name = name.trim().ifBlank { "${draft.method.label} ${draft.url.take(28)}" },
            collection = collection.trim().ifBlank { "General" },
            method = draft.method.label,
            url = draft.url.trim(),
            queryParamsJson = EntityMappers.encodeRows(draft.queryParams),
            headersJson = EntityMappers.encodeRows(draft.headers),
            bodyMode = draft.bodyMode.name,
            rawBody = draft.rawBody,
            formFieldsJson = EntityMappers.encodeRows(draft.formFields),
            authJson = EntityMappers.encodeAuth(draft.auth),
            updatedAtMs = System.currentTimeMillis(),
        )
        return savedRequestDao.upsert(entity)
    }

    suspend fun deleteSavedRequest(id: Long) {
        savedRequestDao.deleteById(id)
    }

    suspend fun recordHistory(
        draft: ApiRequestDraft,
        statusCode: Int?,
        durationMs: Long,
        sizeBytes: Long,
        errorMessage: String?,
    ) {
        val entity = HistoryEntryEntity(
            method = draft.method.label,
            url = draft.url.trim(),
            statusCode = statusCode,
            durationMs = durationMs,
            sizeBytes = sizeBytes,
            errorMessage = errorMessage,
            queryParamsJson = EntityMappers.encodeRows(draft.queryParams),
            headersJson = EntityMappers.encodeRows(draft.headers),
            bodyMode = draft.bodyMode.name,
            rawBody = draft.rawBody,
            formFieldsJson = EntityMappers.encodeRows(draft.formFields),
            authJson = EntityMappers.encodeAuth(draft.auth),
            timestampMs = System.currentTimeMillis(),
        )
        historyDao.insert(entity)
    }

    suspend fun deleteHistoryItem(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
    }
}
