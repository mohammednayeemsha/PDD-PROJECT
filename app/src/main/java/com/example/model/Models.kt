package com.example.model

import androidx.annotation.Keep

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class VerdictCategory(val displayName: String) {
    VERIFIED("Verified"),
    LIKELY_TRUE("Likely True"),
    MISLEADING("Misleading"),
    LIKELY_FALSE("Likely False"),
    UNVERIFIED("Unverified");

    companion object {
        fun safeFrom(raw: String?): VerdictCategory =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: UNVERIFIED
    }
}

enum class ConfidenceLevel(val displayName: String) {
    HIGH("High Confidence"),
    MEDIUM("Medium Confidence"),
    LOW("Low Confidence");

    companion object {
        fun safeFrom(raw: String?): ConfidenceLevel =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: LOW
    }
}

enum class InputType(val displayName: String) {
    TEXT("News Text"),
    URL("Article URL"),
    IMAGE("News Image");

    companion object {
        fun safeFrom(raw: String?): InputType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TEXT
    }
}

enum class FeedbackCategory(val displayName: String) {
    ACCURACY("Accuracy"),
    BUG("Bug Report"),
    FEATURE("Feature Idea"),
    OTHER("General");

    companion object {
        fun safeFrom(raw: String?): FeedbackCategory =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: OTHER
    }
}

enum class FeedbackStatus(val displayName: String) {
    OPEN("Open"),
    REVIEWED("Reviewed"),
    RESOLVED("Resolved");

    companion object {
        fun safeFrom(raw: String?): FeedbackStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: OPEN
    }
}

enum class ModerationStatus(val displayName: String) {
    ACTIVE("Active"),
    FLAGGED("Flagged"),
    REVIEWED("Reviewed");

    companion object {
        fun safeFrom(raw: String?): ModerationStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ACTIVE
    }
}

val BROAD_REGIONS = listOf(
    "North America",
    "South America",
    "Europe",
    "Middle East & Africa",
    "South Asia",
    "East Asia",
    "Oceania"
)

@Keep
data class UserProfile(
    val id: String = "",
    val userId: String = "",
    val displayName: String = "Analyst",
    val email: String = "",
    val role: String = "user",
    val region: String? = "North America",
    val totalAnalyses: Int = 0,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
)

@Keep
data class NewsSourceItem(
    val id: String = "",
    val name: String = "",
    val url: String? = null,
    val stance: String = "NEUTRAL",
    val publishedAt: String? = null
)

@Keep
data class EvidenceItem(
    val id: String = "",
    val evidenceType: String = "SUPPORTING",
    val summary: String = "",
    val sourceName: String? = null,
    val sourceUrl: String? = null,
    val publishedAt: String? = null
)

@Keep
data class NewsAnalysis(
    val id: String = "",
    val userId: String = "",
    val inputType: String = InputType.TEXT.name,
    val title: String = "",
    val sourceUrl: String? = null,
    val contentSnippet: String = "",
    val category: String = VerdictCategory.UNVERIFIED.name,
    val credibilityScore: Int = 50,
    val confidenceLevel: String = ConfidenceLevel.LOW.name,
    val mlSignalScore: Int = 50,
    val mlSignalLabel: String = "Neutral Baseline",
    val evidenceSummary: String = "",
    val reasoning: String = "",
    val uncertaintyExplanation: String = "",
    val extractedClaims: List<String> = emptyList(),
    val suspiciousPhrases: List<String> = emptyList(),
    val missingContext: List<String> = emptyList(),
    val supportingSources: List<String> = emptyList(),
    val contradictingSources: List<String> = emptyList(),
    val sources: List<NewsSourceItem> = emptyList(),
    val evidenceRecords: List<EvidenceItem> = emptyList(),
    val region: String? = null,
    val saved: Boolean = false,
    val sharedToMap: Boolean = false,
    val moderationStatus: String = ModerationStatus.ACTIVE.name,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
) {
    val verdictCategory: VerdictCategory get() = VerdictCategory.safeFrom(category)
    val confidence: ConfidenceLevel get() = ConfidenceLevel.safeFrom(confidenceLevel)
    val submissionType: InputType get() = InputType.safeFrom(inputType)
    val moderation: ModerationStatus get() = ModerationStatus.safeFrom(moderationStatus)
}

@Keep
data class RegionalReport(
    val id: String = "",
    val userId: String = "",
    val analysisId: String = "",
    val region: String = "North America",
    val category: String = VerdictCategory.UNVERIFIED.name,
    val credibilityScore: Int = 50,
    val headline: String = "",
    val published: Boolean = true,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
) {
    val verdictCategory: VerdictCategory get() = VerdictCategory.safeFrom(category)
}

@Keep
data class UserFeedback(
    val id: String = "",
    val userId: String = "",
    val analysisId: String? = null,
    val rating: Int = 5,
    val category: String = FeedbackCategory.ACCURACY.name,
    val comment: String = "",
    val status: String = FeedbackStatus.OPEN.name,
    val createdAt: Long? = null,
    val updatedAt: Long? = null
) {
    val feedbackCategory: FeedbackCategory get() = FeedbackCategory.safeFrom(category)
    val feedbackStatus: FeedbackStatus get() = FeedbackStatus.safeFrom(status)
}

@Keep
data class AdminAuditLog(
    val id: String = "",
    val adminUserId: String = "",
    val action: String = "",
    val targetTable: String = "",
    val targetId: String? = null,
    val createdAt: Long? = null
)

@Keep
data class BackendHealthStatus(
    val status: String = "unknown",
    val geminiConfigured: Boolean = false,
    val mlApiConfigured: Boolean = false,
    val databaseReachable: Boolean = false
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis()
)
