package com.example.supabase

import android.content.Context
import com.example.model.EvidenceItem
import com.example.model.FeedbackCategory
import com.example.model.FeedbackStatus
import com.example.model.ModerationStatus
import com.example.model.NewsAnalysis
import com.example.model.NewsSourceItem
import com.example.model.RegionalReport
import com.example.model.UserFeedback
import com.example.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Persistent on-device workspace store for direct (no-login) Dashboard usage.
 * Stores the analyst profile, analysis history, bookmarks, regional map submissions,
 * and feedback cleanly in app-private storage so every screen works immediately
 * without requiring sign-up or login.
 */
class LocalWorkspaceStore(private val context: Context) {

    private val mutex = Mutex()
    private val storeFile: File
        get() = File(context.filesDir, "fnd_workspace_v1.json")

    private data class WorkspaceSnapshot(
        val deviceId: String,
        val profile: UserProfile,
        val analyses: List<NewsAnalysis>,
        val regionalReports: List<RegionalReport>,
        val feedback: List<UserFeedback>
    )

    suspend fun getDeviceId(): String = withContext(Dispatchers.IO) {
        mutex.withLock { readLocked().deviceId }
    }

    suspend fun getProfile(): UserProfile = withContext(Dispatchers.IO) {
        mutex.withLock {
            val snap = readLocked()
            snap.profile.copy(totalAnalyses = snap.analyses.size)
        }
    }

    suspend fun updateProfile(displayName: String, region: String?): UserProfile = withContext(Dispatchers.IO) {
        mutex.withLock {
            val snap = readLocked()
            val updated = snap.profile.copy(
                displayName = displayName.trim().ifBlank { "Analyst" }.take(80),
                region = region?.trim()?.take(60),
                totalAnalyses = snap.analyses.size,
                updatedAt = System.currentTimeMillis()
            )
            writeLocked(snap.copy(profile = updated))
            updated
        }
    }

    suspend fun getAnalyses(): List<NewsAnalysis> = withContext(Dispatchers.IO) {
        mutex.withLock {
            readLocked().analyses.sortedByDescending { it.createdAt ?: 0L }
        }
    }

    suspend fun getAnalysisById(analysisId: String): NewsAnalysis? = withContext(Dispatchers.IO) {
        mutex.withLock {
            readLocked().analyses.firstOrNull { it.id == analysisId }
        }
    }

    suspend fun upsertAnalysis(analysis: NewsAnalysis): NewsAnalysis = withContext(Dispatchers.IO) {
        mutex.withLock {
            val snap = readLocked()
            val now = System.currentTimeMillis()
            val normalized = analysis.copy(
                id = analysis.id.ifBlank { UUID.randomUUID().toString() },
                userId = analysis.userId.ifBlank { snap.deviceId },
                createdAt = analysis.createdAt ?: now,
                updatedAt = now
            )
            val remaining = snap.analyses.filterNot { it.id == normalized.id }
            val updatedList = listOf(normalized) + remaining
            writeLocked(
                snap.copy(
                    profile = snap.profile.copy(totalAnalyses = updatedList.size),
                    analyses = updatedList
                )
            )
            normalized
        }
    }

    suspend fun setBookmark(analysisId: String, saved: Boolean) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val snap = readLocked()
            val updated = snap.analyses.map { item ->
                if (item.id == analysisId) item.copy(saved = saved, updatedAt = System.currentTimeMillis()) else item
            }
            writeLocked(snap.copy(analyses = updated))
        }
    }

    suspend fun markSharedToMap(analysis: NewsAnalysis, region: String): RegionalReport = withContext(Dispatchers.IO) {
        mutex.withLock {
            val snap = readLocked()
            val now = System.currentTimeMillis()
            val report = RegionalReport(
                id = UUID.randomUUID().toString(),
                userId = snap.deviceId,
                analysisId = analysis.id.ifBlank { UUID.randomUUID().toString() },
                region = region,
                category = analysis.category,
                credibilityScore = analysis.credibilityScore,
                headline = analysis.title.take(180),
                published = true,
                createdAt = now,
                updatedAt = now
            )
            val updatedAnalyses = snap.analyses.map { item ->
                if (item.id == analysis.id) item.copy(sharedToMap = true, region = region, updatedAt = now) else item
            }
            writeLocked(
                snap.copy(
                    analyses = updatedAnalyses,
                    regionalReports = listOf(report) + snap.regionalReports
                )
            )
            report
        }
    }

    suspend fun deleteAnalysis(analysisId: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val snap = readLocked()
            val updatedAnalyses = snap.analyses.filterNot { it.id == analysisId }
            val updatedReports = snap.regionalReports.filterNot { it.analysisId == analysisId }
            writeLocked(
                snap.copy(
                    profile = snap.profile.copy(totalAnalyses = updatedAnalyses.size),
                    analyses = updatedAnalyses,
                    regionalReports = updatedReports
                )
            )
        }
    }

    suspend fun getRegionalReports(): List<RegionalReport> = withContext(Dispatchers.IO) {
        mutex.withLock {
            readLocked().regionalReports.sortedByDescending { it.createdAt ?: 0L }
        }
    }

    suspend fun getFeedback(): List<UserFeedback> = withContext(Dispatchers.IO) {
        mutex.withLock {
            readLocked().feedback.sortedByDescending { it.createdAt ?: 0L }
        }
    }

    suspend fun addFeedback(
        analysisId: String?,
        rating: Int,
        category: FeedbackCategory,
        comment: String
    ): UserFeedback = withContext(Dispatchers.IO) {
        mutex.withLock {
            val snap = readLocked()
            val now = System.currentTimeMillis()
            val item = UserFeedback(
                id = UUID.randomUUID().toString(),
                userId = snap.deviceId,
                analysisId = analysisId?.takeIf { it.isNotBlank() },
                rating = rating.coerceIn(1, 5),
                category = category.name,
                comment = comment.trim().take(1000),
                status = FeedbackStatus.OPEN.name,
                createdAt = now,
                updatedAt = now
            )
            writeLocked(snap.copy(feedback = listOf(item) + snap.feedback))
            item
        }
    }

    suspend fun clearAllUserData() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val snap = readLocked()
            writeLocked(
                snap.copy(
                    profile = snap.profile.copy(totalAnalyses = 0, updatedAt = System.currentTimeMillis()),
                    analyses = emptyList(),
                    regionalReports = emptyList(),
                    feedback = emptyList()
                )
            )
        }
    }

    private fun readLocked(): WorkspaceSnapshot {
        val file = storeFile
        if (!file.exists()) {
            val fresh = defaultSnapshot()
            writeLocked(fresh)
            return fresh
        }
        return try {
            val root = JSONObject(file.readText())
            val deviceId = root.optString("deviceId").ifBlank { UUID.randomUUID().toString() }
            val profile = parseProfile(root.optJSONObject("profile"), deviceId)
            val analyses = parseAnalyses(root.optJSONArray("analyses"))
            val reports = parseRegionalReports(root.optJSONArray("regionalReports"))
            val feedback = parseFeedback(root.optJSONArray("feedback"))
            WorkspaceSnapshot(deviceId, profile, analyses, reports, feedback)
        } catch (_: Exception) {
            val fresh = defaultSnapshot()
            writeLocked(fresh)
            fresh
        }
    }

    private fun writeLocked(snap: WorkspaceSnapshot) {
        val root = JSONObject().apply {
            put("deviceId", snap.deviceId)
            put("profile", serializeProfile(snap.profile))
            put("analyses", JSONArray().apply { snap.analyses.forEach { put(serializeAnalysis(it)) } })
            put("regionalReports", JSONArray().apply { snap.regionalReports.forEach { put(serializeReport(it)) } })
            put("feedback", JSONArray().apply { snap.feedback.forEach { put(serializeFeedback(it)) } })
        }
        val tmp = File(context.filesDir, "fnd_workspace_v1.json.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(storeFile)) {
            storeFile.writeText(root.toString())
            tmp.delete()
        }
    }

    private fun defaultSnapshot(): WorkspaceSnapshot {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        return WorkspaceSnapshot(
            deviceId = id,
            profile = UserProfile(
                id = id,
                userId = id,
                displayName = "Analyst",
                email = "Direct Workspace • No Login Required",
                role = "user",
                region = "North America",
                totalAnalyses = 0,
                createdAt = now,
                updatedAt = now
            ),
            analyses = emptyList(),
            regionalReports = emptyList(),
            feedback = emptyList()
        )
    }

    private fun serializeProfile(p: UserProfile): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("userId", p.userId)
        put("displayName", p.displayName)
        put("email", p.email)
        put("role", p.role)
        put("region", p.region ?: JSONObject.NULL)
        put("totalAnalyses", p.totalAnalyses)
        put("createdAt", p.createdAt ?: JSONObject.NULL)
        put("updatedAt", p.updatedAt ?: JSONObject.NULL)
    }

    private fun parseProfile(obj: JSONObject?, deviceId: String): UserProfile {
        if (obj == null) return defaultSnapshot().profile.copy(id = deviceId, userId = deviceId)
        return UserProfile(
            id = obj.optString("id", deviceId),
            userId = obj.optString("userId", deviceId),
            displayName = obj.optString("displayName", "Analyst").ifBlank { "Analyst" },
            email = obj.optString("email", "Direct Workspace • No Login Required"),
            role = obj.optString("role", "user"),
            region = obj.optString("region", "").takeIf { it.isNotBlank() && it != "null" },
            totalAnalyses = obj.optInt("totalAnalyses", 0),
            createdAt = obj.optLong("createdAt", 0L).takeIf { it > 0L },
            updatedAt = obj.optLong("updatedAt", 0L).takeIf { it > 0L }
        )
    }

    private fun serializeAnalysis(a: NewsAnalysis): JSONObject = JSONObject().apply {
        put("id", a.id)
        put("userId", a.userId)
        put("inputType", a.inputType)
        put("title", a.title)
        put("sourceUrl", a.sourceUrl ?: JSONObject.NULL)
        put("contentSnippet", a.contentSnippet)
        put("category", a.category)
        put("credibilityScore", a.credibilityScore)
        put("confidenceLevel", a.confidenceLevel)
        put("mlSignalScore", a.mlSignalScore)
        put("mlSignalLabel", a.mlSignalLabel)
        put("evidenceSummary", a.evidenceSummary)
        put("reasoning", a.reasoning)
        put("uncertaintyExplanation", a.uncertaintyExplanation)
        put("extractedClaims", JSONArray(a.extractedClaims))
        put("suspiciousPhrases", JSONArray(a.suspiciousPhrases))
        put("missingContext", JSONArray(a.missingContext))
        put("supportingSources", JSONArray(a.supportingSources))
        put("contradictingSources", JSONArray(a.contradictingSources))
        put("sources", JSONArray().apply {
            a.sources.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("url", s.url ?: JSONObject.NULL)
                    put("stance", s.stance)
                    put("publishedAt", s.publishedAt ?: JSONObject.NULL)
                })
            }
        })
        put("evidenceRecords", JSONArray().apply {
            a.evidenceRecords.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("evidenceType", e.evidenceType)
                    put("summary", e.summary)
                    put("sourceName", e.sourceName ?: JSONObject.NULL)
                    put("sourceUrl", e.sourceUrl ?: JSONObject.NULL)
                    put("publishedAt", e.publishedAt ?: JSONObject.NULL)
                })
            }
        })
        put("region", a.region ?: JSONObject.NULL)
        put("saved", a.saved)
        put("sharedToMap", a.sharedToMap)
        put("moderationStatus", a.moderationStatus)
        put("createdAt", a.createdAt ?: JSONObject.NULL)
        put("updatedAt", a.updatedAt ?: JSONObject.NULL)
    }

    private fun parseAnalyses(arr: JSONArray?): List<NewsAnalysis> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val sourcesArr = obj.optJSONArray("sources")
                val sources = buildList {
                    if (sourcesArr != null) {
                        for (j in 0 until sourcesArr.length()) {
                            val s = sourcesArr.optJSONObject(j) ?: continue
                            add(
                                NewsSourceItem(
                                    id = s.optString("id"),
                                    name = s.optString("name"),
                                    url = s.optString("url", "").takeIf { it.isNotBlank() && it != "null" },
                                    stance = s.optString("stance", "NEUTRAL"),
                                    publishedAt = s.optString("publishedAt", "").takeIf { it.isNotBlank() && it != "null" }
                                )
                            )
                        }
                    }
                }
                val evArr = obj.optJSONArray("evidenceRecords")
                val evidence = buildList {
                    if (evArr != null) {
                        for (j in 0 until evArr.length()) {
                            val e = evArr.optJSONObject(j) ?: continue
                            add(
                                EvidenceItem(
                                    id = e.optString("id"),
                                    evidenceType = e.optString("evidenceType", "SUPPORTING"),
                                    summary = e.optString("summary"),
                                    sourceName = e.optString("sourceName", "").takeIf { it.isNotBlank() && it != "null" },
                                    sourceUrl = e.optString("sourceUrl", "").takeIf { it.isNotBlank() && it != "null" },
                                    publishedAt = e.optString("publishedAt", "").takeIf { it.isNotBlank() && it != "null" }
                                )
                            )
                        }
                    }
                }
                add(
                    NewsAnalysis(
                        id = obj.optString("id"),
                        userId = obj.optString("userId"),
                        inputType = obj.optString("inputType", "TEXT"),
                        title = obj.optString("title", "Analyzed News Item"),
                        sourceUrl = obj.optString("sourceUrl", "").takeIf { it.isNotBlank() && it != "null" },
                        contentSnippet = obj.optString("contentSnippet"),
                        category = obj.optString("category", "UNVERIFIED"),
                        credibilityScore = obj.optInt("credibilityScore", 50),
                        confidenceLevel = obj.optString("confidenceLevel", "LOW"),
                        mlSignalScore = obj.optInt("mlSignalScore", 50),
                        mlSignalLabel = obj.optString("mlSignalLabel", "Linguistic Baseline"),
                        evidenceSummary = obj.optString("evidenceSummary"),
                        reasoning = obj.optString("reasoning"),
                        uncertaintyExplanation = obj.optString("uncertaintyExplanation"),
                        extractedClaims = jsonStringList(obj.optJSONArray("extractedClaims")),
                        suspiciousPhrases = jsonStringList(obj.optJSONArray("suspiciousPhrases")),
                        missingContext = jsonStringList(obj.optJSONArray("missingContext")),
                        supportingSources = jsonStringList(obj.optJSONArray("supportingSources")),
                        contradictingSources = jsonStringList(obj.optJSONArray("contradictingSources")),
                        sources = sources,
                        evidenceRecords = evidence,
                        region = obj.optString("region", "").takeIf { it.isNotBlank() && it != "null" },
                        saved = obj.optBoolean("saved", false),
                        sharedToMap = obj.optBoolean("sharedToMap", false),
                        moderationStatus = obj.optString("moderationStatus", ModerationStatus.ACTIVE.name),
                        createdAt = obj.optLong("createdAt", 0L).takeIf { it > 0L },
                        updatedAt = obj.optLong("updatedAt", 0L).takeIf { it > 0L }
                    )
                )
            }
        }
    }

    private fun serializeReport(r: RegionalReport): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("userId", r.userId)
        put("analysisId", r.analysisId)
        put("region", r.region)
        put("category", r.category)
        put("credibilityScore", r.credibilityScore)
        put("headline", r.headline)
        put("published", r.published)
        put("createdAt", r.createdAt ?: JSONObject.NULL)
        put("updatedAt", r.updatedAt ?: JSONObject.NULL)
    }

    private fun parseRegionalReports(arr: JSONArray?): List<RegionalReport> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    RegionalReport(
                        id = obj.optString("id"),
                        userId = obj.optString("userId"),
                        analysisId = obj.optString("analysisId"),
                        region = obj.optString("region", "North America"),
                        category = obj.optString("category", "UNVERIFIED"),
                        credibilityScore = obj.optInt("credibilityScore", 50),
                        headline = obj.optString("headline"),
                        published = obj.optBoolean("published", true),
                        createdAt = obj.optLong("createdAt", 0L).takeIf { it > 0L },
                        updatedAt = obj.optLong("updatedAt", 0L).takeIf { it > 0L }
                    )
                )
            }
        }
    }

    private fun serializeFeedback(f: UserFeedback): JSONObject = JSONObject().apply {
        put("id", f.id)
        put("userId", f.userId)
        put("analysisId", f.analysisId ?: JSONObject.NULL)
        put("rating", f.rating)
        put("category", f.category)
        put("comment", f.comment)
        put("status", f.status)
        put("createdAt", f.createdAt ?: JSONObject.NULL)
        put("updatedAt", f.updatedAt ?: JSONObject.NULL)
    }

    private fun parseFeedback(arr: JSONArray?): List<UserFeedback> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    UserFeedback(
                        id = obj.optString("id"),
                        userId = obj.optString("userId"),
                        analysisId = obj.optString("analysisId", "").takeIf { it.isNotBlank() && it != "null" },
                        rating = obj.optInt("rating", 5),
                        category = obj.optString("category", FeedbackCategory.OTHER.name),
                        comment = obj.optString("comment"),
                        status = obj.optString("status", FeedbackStatus.OPEN.name),
                        createdAt = obj.optLong("createdAt", 0L).takeIf { it > 0L },
                        updatedAt = obj.optLong("updatedAt", 0L).takeIf { it > 0L }
                    )
                )
            }
        }
    }

    private fun jsonStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }
}
