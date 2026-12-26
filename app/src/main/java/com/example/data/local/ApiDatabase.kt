package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ApiKeyLocation
import com.example.data.model.ApiRequestDraft
import com.example.data.model.AuthConfig
import com.example.data.model.AuthType
import com.example.data.model.BodyMode
import com.example.data.model.HistoryEntry
import com.example.data.model.HttpMethod
import com.example.data.model.KeyValueRow
import com.example.data.model.SavedRequest
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "saved_requests")
data class SavedRequestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val collection: String,
    val method: String,
    val url: String,
    val queryParamsJson: String,
    val headersJson: String,
    val bodyMode: String,
    val rawBody: String,
    val formFieldsJson: String,
    val authJson: String,
    val updatedAtMs: Long,
)

@Entity(tableName = "history_entries")
data class HistoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val method: String,
    val url: String,
    val statusCode: Int?,
    val durationMs: Long,
    val sizeBytes: Long,
    val errorMessage: String?,
    val queryParamsJson: String,
    val headersJson: String,
    val bodyMode: String,
    val rawBody: String,
    val formFieldsJson: String,
    val authJson: String,
    val timestampMs: Long,
)

@Dao
interface SavedRequestDao {
    @Query("SELECT * FROM saved_requests ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<SavedRequestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedRequestEntity): Long

    @Query("DELETE FROM saved_requests WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_entries ORDER BY timestampMs DESC LIMIT 150")
    fun observeRecent(): Flow<List<HistoryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: HistoryEntryEntity): Long

    @Query("DELETE FROM history_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM history_entries")
    suspend fun clearAll()
}

@Database(
    entities = [SavedRequestEntity::class, HistoryEntryEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class ApiDatabase : RoomDatabase() {
    abstract fun savedRequestDao(): SavedRequestDao
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ApiDatabase? = null

        fun getInstance(context: Context): ApiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ApiDatabase::class.java,
                    "pulseapi_local.db",
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}

object EntityMappers {
    fun encodeRows(rows: List<KeyValueRow>): String {
        val arr = JSONArray()
        rows.forEach { row ->
            if (row.key.isNotBlank() || row.value.isNotBlank()) {
                arr.put(
                    JSONObject()
                        .put("key", row.key)
                        .put("value", row.value)
                        .put("enabled", row.enabled)
                )
            }
        }
        return arr.toString()
    }

    fun decodeRows(json: String): List<KeyValueRow> {
        val out = mutableListOf<KeyValueRow>()
        runCatching {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                out.add(
                    KeyValueRow(
                        key = obj.optString("key", ""),
                        value = obj.optString("value", ""),
                        enabled = obj.optBoolean("enabled", true),
                    )
                )
            }
        }
        if (out.isEmpty()) out.add(KeyValueRow())
        return out
    }

    fun encodeAuth(auth: AuthConfig): String = JSONObject()
        .put("type", auth.type.name)
        .put("bearerToken", auth.bearerToken)
        .put("basicUsername", auth.basicUsername)
        .put("basicPassword", auth.basicPassword)
        .put("apiKeyName", auth.apiKeyName)
        .put("apiKeyValue", auth.apiKeyValue)
        .put("apiKeyLocation", auth.apiKeyLocation.name)
        .toString()

    fun decodeAuth(json: String): AuthConfig = runCatching {
        val obj = JSONObject(json)
        AuthConfig(
            type = AuthType.fromString(obj.optString("type", "NONE")),
            bearerToken = obj.optString("bearerToken", ""),
            basicUsername = obj.optString("basicUsername", ""),
            basicPassword = obj.optString("basicPassword", ""),
            apiKeyName = obj.optString("apiKeyName", "X-API-Key"),
            apiKeyValue = obj.optString("apiKeyValue", ""),
            apiKeyLocation = ApiKeyLocation.fromString(obj.optString("apiKeyLocation", "HEADER")),
        )
    }.getOrDefault(AuthConfig())

    fun SavedRequestEntity.toModel(): SavedRequest = SavedRequest(
        id = id,
        name = name,
        collection = collection,
        updatedAtMs = updatedAtMs,
        draft = ApiRequestDraft(
            savedId = id,
            name = name,
            collection = collection,
            method = HttpMethod.fromString(method),
            url = url,
            queryParams = decodeRows(queryParamsJson),
            headers = decodeRows(headersJson),
            bodyMode = BodyMode.fromString(bodyMode),
            rawBody = rawBody,
            formFields = decodeRows(formFieldsJson),
            auth = decodeAuth(authJson),
        ),
    )

    fun HistoryEntryEntity.toModel(): HistoryEntry = HistoryEntry(
        id = id,
        method = HttpMethod.fromString(method),
        url = url,
        statusCode = statusCode,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        errorMessage = errorMessage,
        timestampMs = timestampMs,
        draft = ApiRequestDraft(
            method = HttpMethod.fromString(method),
            url = url,
            queryParams = decodeRows(queryParamsJson),
            headers = decodeRows(headersJson),
            bodyMode = BodyMode.fromString(bodyMode),
            rawBody = rawBody,
            formFields = decodeRows(formFieldsJson),
            auth = decodeAuth(authJson),
        ),
    )
}
