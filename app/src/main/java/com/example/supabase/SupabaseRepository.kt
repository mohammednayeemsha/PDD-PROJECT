package com.example.supabase

import android.graphics.Bitmap
import android.util.Base64
import com.example.ml.LinguisticMlSignalAnalyzer
import com.example.ml.MlLinguisticSignal
import com.example.model.BackendHealthStatus
import com.example.model.ChatMessage
import com.example.model.EvidenceItem
import com.example.model.FeedbackCategory
import com.example.model.NewsAnalysis
import com.example.model.NewsSourceItem
import com.example.model.RegionalReport
import com.example.model.UserFeedback
import com.example.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.concurrent.TimeUnit

data class AnalysisOutcome(
    val analysis: NewsAnalysis,
    val mlSignal: MlLinguisticSignal
)

/**
 * Direct-access repository (zero login/registration required):
 * - Calls Supabase Edge Functions (`analyze-news`, `ai-assistant`, `health-check`) with anon key + x-device-id
 *   so `GEMINI_API_KEY` remains strictly server-side.
 * - Persists profile, analysis history, saved reports, regional reports, and feedback locally in LocalWorkspaceStore.
 */
class SupabaseRepository(
    private val localStore: LocalWorkspaceStore,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun requireBackendConfigured(): Result<Unit> {
        if (!SupabaseConfig.isConfigured) {
            return Result.failure(
                IllegalStateException(
                    "Supabase backend is not configured. Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets (or .env) to run live Gemini verification."
                )
            )
        }
        return Result.success(Unit)
    }

    suspend fun fetchUserProfile(): Result<UserProfile> = runCatching {
        localStore.getProfile()
    }

    suspend fun updateUserProfile(displayName: String, region: String?): Result<UserProfile> = runCatching {
        localStore.updateProfile(displayName, region)
    }

    suspend fun fetchUserAnalyses(): Result<List<NewsAnalysis>> = runCatching {
        localStore.getAnalyses()
    }

    suspend fun fetchEvidenceAndSources(analysisId: String): Result<Pair<List<NewsSourceItem>, List<EvidenceItem>>> =
        runCatching {
            val found = localStore.getAnalysisById(analysisId)
            Pair(found?.sources.orEmpty(), found?.evidenceRecords.orEmpty())
        }

    suspend fun analyzeNewsText(
        text: String,
        region: String?,
        autoSave: Boolean
    ): Result<AnalysisOutcome> = withContext(Dispatchers.IO) {
        val err = InputValidators.validateNewsText(text)
        if (err != null) return@withContext Result.failure(IllegalArgumentException(err))
        requireBackendConfigured().onFailure { return@withContext Result.failure(it) }

        val mlSignal = LinguisticMlSignalAnalyzer.analyze(text)
        val payload = JSONObject().apply {
            put("inputType", "TEXT")
            put("text", text.trim())
            put("region", region ?: JSONObject.NULL)
            put("save", false)
            put("mlSignalScore", mlSignal.score)
            put("mlSignalLabel", mlSignal.label)
        }
        invokeAnalyzeFunction(payload, mlSignal, autoSave)
    }

    suspend fun analyzeNewsUrl(
        rawUrl: String,
        region: String?,
        autoSave: Boolean
    ): Result<AnalysisOutcome> = withContext(Dispatchers.IO) {
        val validUrl = InputValidators.validatePublicHttpUrl(rawUrl)
            .getOrElse { return@withContext Result.failure(it) }
        requireBackendConfigured().onFailure { return@withContext Result.failure(it) }

        val mlSignal = LinguisticMlSignalAnalyzer.analyze(validUrl)
        val payload = JSONObject().apply {
            put("inputType", "URL")
            put("url", validUrl)
            put("region", region ?: JSONObject.NULL)
            put("save", false)
            put("mlSignalScore", mlSignal.score)
            put("mlSignalLabel", mlSignal.label)
        }
        invokeAnalyzeFunction(payload, mlSignal, autoSave)
    }

    suspend fun analyzeNewsImage(
        bitmap: Bitmap,
        contextNote: String,
        region: String?,
        autoSave: Boolean
    ): Result<AnalysisOutcome> = withContext(Dispatchers.IO) {
        requireBackendConfigured().onFailure { return@withContext Result.failure(it) }

        val scaled = scaleBitmapForUpload(bitmap)
        val jpegBytes = ByteArrayOutputStream().use { baos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 84, baos)
            baos.toByteArray()
        }
        if (jpegBytes.size > 3_200_000) {
            return@withContext Result.failure(IllegalArgumentException("Selected image exceeds the 3.2 MB upload limit."))
        }
        val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val mlSignal = LinguisticMlSignalAnalyzer.analyze(contextNote.ifBlank { "Visual news graphic" })

        val payload = JSONObject().apply {
            put("inputType", "IMAGE")
            put("text", contextNote.trim())
            put("imageBase64", base64)
            put("imageMimeType", "image/jpeg")
            put("region", region ?: JSONObject.NULL)
            put("save", false)
            put("mlSignalScore", mlSignal.score)
            put("mlSignalLabel", mlSignal.label)
        }
        invokeAnalyzeFunction(payload, mlSignal, autoSave)
    }

    private suspend fun invokeAnalyzeFunction(
        payload: JSONObject,
        mlSignal: MlLinguisticSignal,
        autoSave: Boolean
    ): Result<AnalysisOutcome> {
        val deviceId = localStore.getDeviceId()
        val req = Request.Builder()
            .url("${SupabaseConfig.url}/functions/v1/analyze-news")
            .header("apikey", SupabaseConfig.anonKey)
            .header("Authorization", "Bearer ${SupabaseConfig.anonKey}")
            .header("x-device-id", deviceId)
            .header("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        return try {
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val serverMsg = parseError(raw, resp.code)
                    val friendly = if (resp.code == 401) {
                        "Edge Function rejected direct access (401). Redeploy analyze-news with --no-verify-jwt."
                    } else {
                        serverMsg
                    }
                    return Result.failure(IllegalStateException(friendly))
                }
                val json = JSONObject(raw)
                val analysisObj = json.optJSONObject("analysis")
                    ?: return Result.failure(IllegalStateException("Malformed analysis response from server."))
                val sourcesArr = json.optJSONArray("sources")
                val parsed = parseAnalysisFromEdge(analysisObj, sourcesArr, deviceId)
                val finalAnalysis = if (autoSave) localStore.upsertAnalysis(parsed) else parsed
                Result.success(AnalysisOutcome(finalAnalysis, mlSignal))
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Network error calling AI verification backend: ${e.localizedMessage}"))
        }
    }

    suspend fun saveAnalysisManually(analysis: NewsAnalysis): Result<String> = runCatching {
        localStore.upsertAnalysis(analysis).id
    }

    suspend fun setBookmark(analysisId: String, saved: Boolean): Result<Unit> = runCatching {
        localStore.setBookmark(analysisId, saved)
    }

    suspend fun deleteAnalysis(analysisId: String): Result<Unit> = runCatching {
        localStore.deleteAnalysis(analysisId)
    }

    suspend fun shareToRegionalMap(analysis: NewsAnalysis, region: String): Result<Unit> = runCatching {
        localStore.markSharedToMap(analysis, region)
    }

    suspend fun fetchRegionalReports(): Result<List<RegionalReport>> = withContext(Dispatchers.IO) {
        val localReports = localStore.getRegionalReports()
        if (!SupabaseConfig.isConfigured) {
            return@withContext Result.success(localReports)
        }
        val remoteReports = try {
            val req = Request.Builder()
                .url("${SupabaseConfig.url}/rest/v1/regional_reports?published=eq.true&select=*&order=created_at.desc&limit=100")
                .header("apikey", SupabaseConfig.anonKey)
                .header("Authorization", "Bearer ${SupabaseConfig.anonKey}")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) emptyList() else parseRegionalReportsJson(JSONArray(raw))
            }
        } catch (_: Exception) {
            emptyList()
        }
        val merged = (localReports + remoteReports)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAt ?: 0L }
        Result.success(merged)
    }

    suspend fun fetchUserFeedback(): Result<List<UserFeedback>> = runCatching {
        localStore.getFeedback()
    }

    suspend fun submitFeedback(
        analysisId: String?,
        rating: Int,
        category: FeedbackCategory,
        comment: String
    ): Result<Unit> = runCatching {
        if (comment.trim().isEmpty()) {
            throw IllegalArgumentException("Please enter feedback details.")
        }
        localStore.addFeedback(analysisId, rating, category, comment)
    }

    suspend fun deleteMyAccountData(): Result<Unit> = runCatching {
        localStore.clearAllUserData()
    }

    suspend fun sendAssistantMessage(history: List<ChatMessage>, message: String): Result<String> =
        withContext(Dispatchers.IO) {
            requireBackendConfigured().onFailure { return@withContext Result.failure(it) }
            val deviceId = localStore.getDeviceId()
            val historyArray = JSONArray().apply {
                history.takeLast(8).forEach { msg ->
                    put(JSONObject().apply {
                        put("isUser", msg.isUser)
                        put("text", msg.text.take(600))
                    })
                }
            }
            val payload = JSONObject().apply {
                put("message", message.trim())
                put("history", historyArray)
            }
            val req = Request.Builder()
                .url("${SupabaseConfig.url}/functions/v1/ai-assistant")
                .header("apikey", SupabaseConfig.anonKey)
                .header("Authorization", "Bearer ${SupabaseConfig.anonKey}")
                .header("x-device-id", deviceId)
                .header("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()
            try {
                httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = if (resp.code == 401) {
                            "Edge Function rejected direct access (401). Redeploy ai-assistant with --no-verify-jwt."
                        } else {
                            parseError(raw, resp.code)
                        }
                        return@withContext Result.failure(IllegalStateException(msg))
                    }
                    val reply = JSONObject(raw).optString("reply").trim()
                    if (reply.isBlank()) {
                        Result.failure(IllegalStateException("Assistant returned an empty response."))
                    } else {
                        Result.success(reply)
                    }
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Assistant network error: ${e.localizedMessage}"))
            }
        }

    suspend fun checkBackendHealth(): Result<BackendHealthStatus> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) {
            return@withContext Result.success(BackendHealthStatus(status = "unconfigured"))
        }
        try {
            val req = Request.Builder()
                .url("${SupabaseConfig.url}/functions/v1/health-check")
                .header("apikey", SupabaseConfig.anonKey)
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException(parseError(raw, resp.code)))
                val json = JSONObject(raw)
                Result.success(
                    BackendHealthStatus(
                        status = json.optString("status", "unknown"),
                        geminiConfigured = json.optBoolean("geminiConfigured", false),
                        mlApiConfigured = json.optBoolean("mlApiConfigured", false),
                        databaseReachable = json.optBoolean("databaseReachable", false)
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseAnalysisFromEdge(
        obj: JSONObject,
        sourcesArr: JSONArray?,
        deviceId: String
    ): NewsAnalysis {
        val sources = buildList {
            if (sourcesArr != null) {
                for (i in 0 until sourcesArr.length()) {
                    val s = sourcesArr.optJSONObject(i) ?: continue
                    val name = s.optString("name", "Referenced Source").trim()
                    if (name.isEmpty()) continue
                    val stance = s.optString("stance", "NEUTRAL").uppercase()
                    val url = s.optString("url", "").takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
                    val publishedAt = s.optString("publishedAt", "").takeIf { it.isNotBlank() && it != "null" }
                    add(
                        NewsSourceItem(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            url = url,
                            stance = stance,
                            publishedAt = publishedAt
                        )
                    )
                }
            }
        }
        val evidence = sources.map { src ->
            EvidenceItem(
                id = UUID.randomUUID().toString(),
                evidenceType = if (src.stance == "CONTRADICTING") "CONTRADICTING" else "SUPPORTING",
                summary = src.name,
                sourceName = src.name,
                sourceUrl = src.url,
                publishedAt = src.publishedAt
            )
        }
        val createdAt = InputValidators.parseIsoTimestampMillis(obj.optString("created_at")) ?: System.currentTimeMillis()
        return NewsAnalysis(
            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
            userId = obj.optString("user_id").ifBlank { deviceId },
            inputType = obj.optString("input_type", "TEXT"),
            title = obj.optString("title", "Analyzed News Item"),
            sourceUrl = obj.optString("source_url", "").takeIf { it.isNotBlank() && it != "null" },
            contentSnippet = obj.optString("content_snippet", ""),
            category = obj.optString("category", "UNVERIFIED"),
            credibilityScore = obj.optInt("credibility_score", 50),
            confidenceLevel = obj.optString("confidence_level", "LOW"),
            mlSignalScore = obj.optInt("ml_signal_score", 50),
            mlSignalLabel = obj.optString("ml_signal_label", "Linguistic Baseline"),
            evidenceSummary = obj.optString("evidence_summary", ""),
            reasoning = obj.optString("reasoning", ""),
            uncertaintyExplanation = obj.optString("uncertainty_explanation", ""),
            extractedClaims = jsonStringList(obj.optJSONArray("extracted_claims")),
            suspiciousPhrases = jsonStringList(obj.optJSONArray("suspicious_phrases")),
            missingContext = jsonStringList(obj.optJSONArray("missing_context")),
            supportingSources = sources.filter { it.stance != "CONTRADICTING" }.map { it.name },
            contradictingSources = sources.filter { it.stance == "CONTRADICTING" }.map { it.name },
            sources = sources,
            evidenceRecords = evidence,
            region = obj.optString("region", "").takeIf { it.isNotBlank() && it != "null" },
            saved = false,
            sharedToMap = obj.optBoolean("shared_to_map", false),
            moderationStatus = obj.optString("moderation_status", "ACTIVE"),
            createdAt = createdAt,
            updatedAt = createdAt
        )
    }

    private fun parseRegionalReportsJson(arr: JSONArray): List<RegionalReport> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            add(
                RegionalReport(
                    id = obj.optString("id"),
                    userId = obj.optString("user_id"),
                    analysisId = obj.optString("analysis_id"),
                    region = obj.optString("region", "North America"),
                    category = obj.optString("category", "UNVERIFIED"),
                    credibilityScore = obj.optInt("credibility_score", 50),
                    headline = obj.optString("headline"),
                    published = obj.optBoolean("published", true),
                    createdAt = InputValidators.parseIsoTimestampMillis(obj.optString("created_at")),
                    updatedAt = InputValidators.parseIsoTimestampMillis(obj.optString("updated_at"))
                )
            )
        }
    }

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun scaleBitmapForUpload(bitmap: Bitmap): Bitmap {
        val maxDim = 1280
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    private fun parseError(raw: String, code: Int): String {
        return try {
            val json = JSONObject(raw)
            json.optString("error").ifBlank {
                json.optString("message").ifBlank { "Request failed (HTTP $code)." }
            }
        } catch (_: Exception) {
            "Request failed (HTTP $code)."
        }
    }
}
