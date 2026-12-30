package com.morningos.app.data.remote

import com.morningos.app.data.prefs.AiProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

data class DiscoveredModel(
    val id: String,
    val displayName: String,
    val description: String = "",
    val inputTokenLimit: Int = 0,
    val isRecommended: Boolean = false
)

data class CoachReply(
    val text: String,
    val modelUsed: String,
    val usedFallback: Boolean = false
)

data class AiCoachRequest(
    val provider: AiProviderType,
    val baseUrl: String,
    val model: String,
    val fallbackModel: String = "",
    val timeoutSeconds: Int = 25,
    val apiKey: String,
    val systemPrompt: String,
    val conversationHistory: List<Pair<String, String>>,
    val userMessage: String
)

/**
 * Consumer-safe AI REST client featuring:
 * - Live Gemini model discovery via GET /v1beta/models (zero hardcoded fake model lists!)
 * - Single-retry fallback ONLY on HTTP 503 temporary high demand
 * - Secure x-goog-api-key header authentication
 * - Safe key masking & custom model ID validation
 */
object AiCoachClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val modelIdRegex = Regex("^[a-zA-Z0-9][a-zA-Z0-9._:/-]{1,120}$")

    const val OFFICIAL_GEMINI_BASE_URL = "https://generativelanguage.googleapis.com"

    const val COACH_SYSTEM_PROMPT = """
You are the Personal Coach inside Livin, a minimalist personal productivity and digital wellbeing system.
Core philosophy: "Don't help me manage my time. Help me stop wasting it."
Style rules:
- Be honest, practical, concise, context-aware, non-judgmental, and specific.
- Never write generic motivational fluff or long filler paragraphs.
- Give concrete, immediately actionable next steps grounded strictly in the user's supplied data.
- When the user reports procrastination or scrolling, identify the friction gently and suggest a tiny 5-minute entry step.
- Do not invent statistics or assume data that was not provided.
"""

    private fun clientWithTimeout(timeoutSeconds: Int): OkHttpClient {
        val t = timeoutSeconds.coerceIn(10, 90).toLong()
        return OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(t, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(t + 5, TimeUnit.SECONDS)
            .build()
    }

    fun isValidModelId(id: String): Boolean {
        val clean = id.trim().removePrefix("models/")
        return modelIdRegex.matches(clean)
    }

    fun maskApiKey(key: String): String {
        val clean = key.trim()
        if (clean.isEmpty()) return ""
        return if (clean.length <= 8) "••••••••"
        else "${clean.take(7)}••••••••"
    }

    /**
     * Pure JSON parser for Google's /v1beta/models response — strictly filters generateContent models.
     * Kept public and pure for unit testing.
     */
    fun parseGeminiModelsResponse(bodyJson: String): List<DiscoveredModel> {
        val root = JSONObject(bodyJson)
        val arr = root.optJSONArray("models") ?: return emptyList()
        val parsed = mutableListOf<DiscoveredModel>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val methods = o.optJSONArray("supportedGenerationMethods") ?: continue
            var supportsGenerate = false
            for (m in 0 until methods.length()) {
                if (methods.optString(m) == "generateContent") {
                    supportsGenerate = true
                    break
                }
            }
            if (!supportsGenerate) continue

            val rawName = o.optString("name").removePrefix("models/").trim()
            if (rawName.isBlank()) continue
            val display = o.optString("displayName").ifBlank { rawName }
            val desc = o.optString("description").take(140)
            val inputLimit = o.optInt("inputTokenLimit", 0)
            val isRec = rawName.contains("flash", ignoreCase = true) &&
                !rawName.contains("preview-tts", ignoreCase = true) &&
                !rawName.contains("image", ignoreCase = true) &&
                !rawName.contains("thinking-exp", ignoreCase = true)
            parsed.add(
                DiscoveredModel(
                    id = rawName,
                    displayName = display,
                    description = desc,
                    inputTokenLimit = inputLimit,
                    isRecommended = isRec
                )
            )
        }
        return parsed.sortedWith(
            compareByDescending<DiscoveredModel> { it.isRecommended }
                .thenBy { it.displayName.lowercase() }
        )
    }

    /**
     * Live discovery from Google's official endpoint using x-goog-api-key header.
     */
    suspend fun discoverGeminiModels(
        apiKey: String,
        baseUrl: String = OFFICIAL_GEMINI_BASE_URL,
        timeoutSeconds: Int = 20
    ): Result<List<DiscoveredModel>> = withContext(Dispatchers.IO) {
        try {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter an API key to load available models."))
            }
            val effectiveBase = baseUrl.trim().trimEnd('/').ifBlank { OFFICIAL_GEMINI_BASE_URL }
            if (!effectiveBase.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Base URL must start with https://"))
            }

            val req = Request.Builder()
                .url("$effectiveBase/v1beta/models")
                .addHeader("x-goog-api-key", cleanKey)
                .get()
                .build()

            clientWithTimeout(timeoutSeconds).newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val friendly = when (resp.code) {
                        400, 401 -> "Invalid API key. Double-check the key copied from Google AI Studio."
                        403 -> "Access denied for this API key. Ensure Gemini API access is enabled."
                        429 -> "Rate limit reached while loading models. Try again shortly."
                        else -> "Could not fetch models (HTTP ${resp.code})."
                    }
                    return@withContext Result.failure(IllegalStateException(friendly))
                }
                val models = parseGeminiModelsResponse(body)
                if (models.isEmpty()) {
                    return@withContext Result.failure(IllegalStateException("No compatible chat models were returned for this key."))
                }
                Result.success(models)
            }
        } catch (_: SocketTimeoutException) {
            Result.failure(IOException("Timed out loading models. Check your internet connection."))
        } catch (_: UnknownHostException) {
            Result.failure(IOException("Cannot reach the Gemini API. Check your internet connection."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Failed to load models."))
        }
    }

    suspend fun testConnection(
        provider: AiProviderType,
        baseUrl: String,
        model: String,
        apiKey: String,
        timeoutSeconds: Int = 20
    ): Result<Int> {
        val started = System.currentTimeMillis()
        return sendMessage(
            AiCoachRequest(
                provider = provider,
                baseUrl = baseUrl,
                model = model,
                timeoutSeconds = timeoutSeconds,
                apiKey = apiKey,
                systemPrompt = "Reply with only OK.",
                conversationHistory = emptyList(),
                userMessage = "Ping"
            )
        ).map { (System.currentTimeMillis() - started).toInt().coerceAtLeast(1) }
    }

    suspend fun sendMessage(req: AiCoachRequest): Result<CoachReply> = withContext(Dispatchers.IO) {
        try {
            val cleanKey = req.apiKey.trim()
            if (cleanKey.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("Add an API key in Settings > AI Configuration.")
                )
            }
            val effectiveBase = when (req.provider) {
                AiProviderType.GEMINI -> req.baseUrl.trim().trimEnd('/').ifBlank { OFFICIAL_GEMINI_BASE_URL }
                else -> req.baseUrl.trim().trimEnd('/').ifBlank { req.provider.defaultBaseUrl }
            }
            val primaryModel = req.model.trim().removePrefix("models/")
            if (!effectiveBase.startsWith("https://")) {
                return@withContext Result.failure(IllegalArgumentException("Endpoint URL must use HTTPS."))
            }
            if (!isValidModelId(primaryModel)) {
                return@withContext Result.failure(IllegalArgumentException("Please select a valid model first."))
            }

            val client = clientWithTimeout(req.timeoutSeconds)
            when (req.provider) {
                AiProviderType.GEMINI -> {
                    try {
                        val text = callGemini(client, effectiveBase, primaryModel, cleanKey, req)
                        Result.success(CoachReply(text = text, modelUsed = primaryModel, usedFallback = false))
                    } catch (ex: HttpStatusException) {
                        val fb = req.fallbackModel.trim().removePrefix("models/")
                        // Retry ONCE ONLY on temporary HTTP 503 capacity error if a distinct valid fallback is set!
                        if (ex.code == 503 && isValidModelId(fb) && !fb.equals(primaryModel, ignoreCase = true)) {
                            val fbText = callGemini(client, effectiveBase, fb, cleanKey, req)
                            Result.success(CoachReply(text = fbText, modelUsed = fb, usedFallback = true))
                        } else {
                            Result.failure(IllegalStateException(ex.friendlyMessage))
                        }
                    }
                }
                AiProviderType.OPENAI_COMPATIBLE, AiProviderType.CUSTOM -> {
                    val text = callOpenAiCompatible(client, effectiveBase, primaryModel, cleanKey, req)
                    Result.success(CoachReply(text = text, modelUsed = primaryModel, usedFallback = false))
                }
            }
        } catch (_: SocketTimeoutException) {
            Result.failure(IOException("The request timed out. Check your connection or increase timeout in Advanced settings."))
        } catch (_: UnknownHostException) {
            Result.failure(IOException("No connection to AI provider. Check your internet and try again."))
        } catch (e: HttpStatusException) {
            Result.failure(IllegalStateException(e.friendlyMessage))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Could not get a response."))
        }
    }

    private fun callGemini(
        client: OkHttpClient,
        baseUrl: String,
        model: String,
        apiKey: String,
        req: AiCoachRequest
    ): String {
        val url = "$baseUrl/v1beta/models/$model:generateContent"

        val contents = JSONArray()
        req.conversationHistory.takeLast(12).forEach { (role, text) ->
            if (role == "error") return@forEach
            contents.put(JSONObject().apply {
                put("role", if (role == "assistant") "model" else "user")
                put("parts", JSONArray().put(JSONObject().put("text", text)))
            })
        }
        contents.put(JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", req.userMessage)))
        })

        val payload = JSONObject().apply {
            put("system_instruction", JSONObject().apply {
                put("parts", JSONArray().put(JSONObject().put("text", req.systemPrompt)))
            })
            put("contents", contents)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.5)
                put("maxOutputTokens", 800)
            })
        }

        val httpReq = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(httpReq).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val friendly = when (resp.code) {
                    400 -> "Invalid request or API key. Check your key and selected model."
                    401 -> "API key rejected. Paste a valid key in Settings."
                    403 -> "This key does not have access to the selected model."
                    404 -> "Selected model is unavailable. Refresh your model list in Settings."
                    429 -> "Rate limit reached. Wait a moment and try again."
                    503 -> "The selected model is temporarily busy. Please try again shortly."
                    else -> "Provider returned an error (HTTP ${resp.code})."
                }
                throw HttpStatusException(resp.code, friendly)
            }
            val json = JSONObject(bodyStr)
            val parts = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
            val text = buildString {
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val t = parts.optJSONObject(i)?.optString("text").orEmpty()
                        if (t.isNotBlank()) append(t)
                    }
                }
            }.trim()
            if (text.isBlank()) {
                throw IllegalStateException("The AI provider returned an empty reply.")
            }
            return text
        }
    }

    private fun callOpenAiCompatible(
        client: OkHttpClient,
        baseUrl: String,
        model: String,
        apiKey: String,
        req: AiCoachRequest
    ): String {
        val cleanBase = if (baseUrl.endsWith("/v1")) baseUrl else "$baseUrl/v1"
        val url = "$cleanBase/chat/completions"

        val messages = JSONArray()
        messages.put(JSONObject().apply {
            put("role", "system")
            put("content", req.systemPrompt)
        })
        req.conversationHistory.takeLast(12).forEach { (role, text) ->
            if (role == "error") return@forEach
            messages.put(JSONObject().apply {
                put("role", if (role == "assistant") "assistant" else "user")
                put("content", text)
            })
        }
        messages.put(JSONObject().apply {
            put("role", "user")
            put("content", req.userMessage)
        })

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.5)
            put("max_tokens", 800)
        }

        val httpReq = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(httpReq).execute().use { resp ->
            val bodyStr = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val friendly = when (resp.code) {
                    401 -> "API key rejected. Check your provider key in Settings."
                    404 -> "Endpoint or model not found. Check Base URL and model name."
                    429 -> "Rate limit reached. Wait a moment and try again."
                    503 -> "Provider is temporarily unavailable."
                    else -> "Provider returned an error (HTTP ${resp.code})."
                }
                throw HttpStatusException(resp.code, friendly)
            }
            val json = JSONObject(bodyStr)
            val text = json.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
                .trim()
            require(text.isNotBlank()) { "The AI provider returned an empty response." }
            return text
        }
    }

    private class HttpStatusException(val code: Int, val friendlyMessage: String) : Exception(friendlyMessage)
}
