package com.morningos.app.data.remote

import com.morningos.app.data.local.MorningOSDatabase
import com.morningos.app.data.local.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseAuthResult(
    val accessToken: String,
    val userId: String,
    val email: String
)

data class SyncSummary(
    val uploadedCount: Int,
    val downloadedCount: Int,
    val syncedAt: Long
)

/**
 * Lightweight optional Supabase Auth & PostgREST sync client.
 * Uses last-write-wins timestamp comparison (`updatedAt`) so newer local edits
 * are NEVER accidentally overwritten by older cloud rows.
 */
object SupabaseSyncClient {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    suspend fun signIn(
        projectUrl: String,
        anonKey: String,
        email: String,
        password: String
    ): Result<SupabaseAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            val base = projectUrl.trim().trimEnd('/')
            require(base.startsWith("https://")) { "Supabase URL must start with https://" }
            require(anonKey.isNotBlank()) { "Supabase anon key is required." }

            val body = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }.toString().toRequestBody(jsonType)

            val req = Request.Builder()
                .url("$base/auth/v1/token?grant_type=password")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching { JSONObject(raw).optString("error_description").ifBlank { JSONObject(raw).optString("msg") } }.getOrNull().orEmpty()
                    throw IllegalStateException("Sign-in failed (HTTP ${resp.code})${if (msg.isNotBlank()) ": $msg" else "."}")
                }
                val o = JSONObject(raw)
                val userObj = o.optJSONObject("user")
                SupabaseAuthResult(
                    accessToken = o.getString("access_token"),
                    userId = userObj?.optString("id").orEmpty(),
                    email = userObj?.optString("email").orEmpty().ifBlank { email }
                )
            }
        }
    }

    suspend fun signUp(
        projectUrl: String,
        anonKey: String,
        email: String,
        password: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = projectUrl.trim().trimEnd('/')
            require(base.startsWith("https://")) { "Supabase URL must start with https://" }
            require(anonKey.isNotBlank()) { "Supabase anon key is required." }

            val body = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }.toString().toRequestBody(jsonType)

            val req = Request.Builder()
                .url("$base/auth/v1/signup")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Account creation failed (HTTP ${resp.code}).")
                }
                "Account created. Check your email to confirm, then sign in."
            }
        }
    }

    suspend fun syncTasks(
        db: MorningOSDatabase,
        projectUrl: String,
        anonKey: String,
        accessToken: String,
        userId: String
    ): Result<SyncSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val base = projectUrl.trim().trimEnd('/')
            require(base.startsWith("https://") && anonKey.isNotBlank() && accessToken.isNotBlank() && userId.isNotBlank()) {
                "Sign in to Supabase in Settings before syncing."
            }

            // 1. Pull remote tasks
            val getReq = Request.Builder()
                .url("$base/rest/v1/morningos_tasks?user_id=eq.$userId&select=*")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()

            val remoteMap = mutableMapOf<String, JSONObject>()
            httpClient.newCall(getReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Sync download failed (HTTP ${resp.code}). Run supabase/schema.sql in your Supabase project.")
                }
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    remoteMap[obj.getString("id")] = obj
                }
            }

            val localTasks = db.taskDao().getAllTasksSync()
            val localMap = localTasks.associateBy { it.id }

            // 2. Apply strictly newer remote rows locally
            var downloaded = 0
            for ((id, obj) in remoteMap) {
                val remoteUpdated = obj.optLong("updated_at_ms", 0L)
                val local = localMap[id]
                if (local == null || remoteUpdated > local.updatedAt) {
                    val entity = TaskEntity(
                        id = id,
                        title = obj.optString("title"),
                        description = obj.optString("description"),
                        dueEpochDay = obj.optLong("due_epoch_day"),
                        priority = obj.optString("priority", "MEDIUM"),
                        category = obj.optString("category", "General"),
                        estimatedMinutes = obj.optInt("estimated_minutes", 30),
                        isCompleted = obj.optBoolean("is_completed", false),
                        completedAt = if (obj.isNull("completed_at_ms")) null else obj.optLong("completed_at_ms"),
                        isTopThree = obj.optBoolean("is_top_three", false),
                        topThreeOrder = obj.optInt("top_three_order", 0),
                        recurrence = obj.optString("recurrence", "NONE"),
                        isDeleted = obj.optBoolean("is_deleted", false),
                        updatedAt = remoteUpdated,
                        syncedAt = System.currentTimeMillis()
                    )
                    db.taskDao().upsertTask(entity)
                    downloaded++
                }
            }

            // 3. Push strictly newer local rows remotely (never overwrite newer remote)
            val toUpload = JSONArray()
            for (t in localTasks) {
                val remoteUpdated = remoteMap[t.id]?.optLong("updated_at_ms", 0L) ?: -1L
                if (t.updatedAt > remoteUpdated) {
                    toUpload.put(JSONObject().apply {
                        put("id", t.id)
                        put("user_id", userId)
                        put("title", t.title)
                        put("description", t.description)
                        put("due_epoch_day", t.dueEpochDay)
                        put("priority", t.priority)
                        put("category", t.category)
                        put("estimated_minutes", t.estimatedMinutes)
                        put("is_completed", t.isCompleted)
                        put("completed_at_ms", t.completedAt ?: JSONObject.NULL)
                        put("is_top_three", t.isTopThree)
                        put("top_three_order", t.topThreeOrder)
                        put("recurrence", t.recurrence)
                        put("is_deleted", t.isDeleted)
                        put("updated_at_ms", t.updatedAt)
                    })
                }
            }

            var uploaded = 0
            if (toUpload.length() > 0) {
                val postReq = Request.Builder()
                    .url("$base/rest/v1/morningos_tasks")
                    .addHeader("apikey", anonKey)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .addHeader("Prefer", "resolution=merge-duplicates")
                    .post(toUpload.toString().toRequestBody(jsonType))
                    .build()
                httpClient.newCall(postReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Sync upload failed (HTTP ${resp.code}).")
                    }
                    uploaded = toUpload.length()
                }
            }

            SyncSummary(uploaded, downloaded, System.currentTimeMillis())
        }
    }
}
