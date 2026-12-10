package com.example.ml

import kotlin.math.roundToInt

/**
 * Transparent on-device NLP linguistic signal analyzer.
 *
 * IMPORTANT: This module computes deterministic linguistic signals (tokenization, stopword
 * filtering, sensationalist/clickbait cue density, punctuation/casing anomaly ratio, and
 * attribution cue ratio) as a lightweight client-side companion to the Python scikit-learn
 * TF-IDF + Logistic Regression pipeline in `/ml/`.
 *
 * Because no labeled dataset is pre-trained into the APK, this analyzer NEVER fabricates
 * training accuracy or claims factual truth/falsity on its own. All outputs are explicitly
 * labeled as linguistic pattern signals distinct from evidence-based verification.
 */
data class MlLinguisticSignal(
    val score: Int,
    val label: String,
    val modelStatus: String,
    val tokenCount: Int,
    val filteredTokenCount: Int,
    val detectedSignals: List<String>
)

object LinguisticMlSignalAnalyzer {

    private val stopwords = setOf(
        "the", "a", "an", "and", "or", "but", "if", "in", "on", "at", "to", "for", "of",
        "with", "by", "from", "as", "is", "are", "was", "were", "be", "been", "being",
        "it", "this", "that", "these", "those", "he", "she", "they", "we", "you", "i",
        "has", "have", "had", "do", "does", "did", "will", "would", "could", "should",
        "not", "no", "so", "than", "too", "very", "can", "just", "about", "into", "over"
    )

    private val sensationalTerms = setOf(
        "shocking", "exposed", "secret", "bombshell", "miracle", "unbelievable", "coverup",
        "hoax", "conspiracy", "banned", "censored", "urgent", "breaking", "alert",
        "guaranteed", "instantly", "destroyed", "panic", "terrifying", "share", "viral",
        "secretly", "mainstream", "they", "wake", "proof", "100%", "scam", "fraud"
    )

    private val attributionTerms = setOf(
        "according", "report", "study", "published", "university", "officials", "spokesperson",
        "data", "research", "journal", "statement", "confirmed", "reuters", "associated",
        "press", "department", "ministry", "court", "documented", "peer-reviewed", "survey"
    )

    fun analyze(text: String): MlLinguisticSignal {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            return MlLinguisticSignal(
                score = 50,
                label = "Insufficient Text for Linguistic Signal",
                modelStatus = "Heuristic NLP signal (Python TF-IDF/LR model requires labeled dataset training)",
                tokenCount = 0,
                filteredTokenCount = 0,
                detectedSignals = listOf("No text tokens supplied")
            )
        }

        val rawTokens = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        val normalizedTokens = cleaned
            .lowercase()
            .replace(Regex("[^a-z0-9%\\s-]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length > 1 }
        val filteredTokens = normalizedTokens.filter { it !in stopwords }

        val signals = mutableListOf<String>()
        var score = 62.0

        // 1. Sensationalist / emotionally loaded vocabulary ratio
        val sensationalHits = filteredTokens.count { it in sensationalTerms }
        val sensationalRatio = if (filteredTokens.isNotEmpty()) {
            sensationalHits.toDouble() / filteredTokens.size
        } else 0.0
        if (sensationalHits > 0) {
            val penalty = (sensationalHits * 7.5 + sensationalRatio * 45.0).coerceAtMost(36.0)
            score -= penalty
            signals.add("Sensationalist or urgency cues detected ($sensationalHits matches)")
        }

        // 2. Attribution / evidence-framing lexical cues
        val attributionHits = normalizedTokens.count { it in attributionTerms }
        if (attributionHits > 0) {
            val boost = (attributionHits * 5.5).coerceAtMost(24.0)
            score += boost
            signals.add("Attribution or institutional framing terms present ($attributionHits matches)")
        } else if (rawTokens.size >= 12) {
            score -= 8.0
            signals.add("No explicit source attribution vocabulary found")
        }

        // 3. ALL-CAPS emphasis ratio
        val allCapsWords = rawTokens.count { token ->
            val letters = token.filter { it.isLetter() }
            letters.length >= 3 && letters.all { it.isUpperCase() }
        }
        if (allCapsWords >= 2) {
            score -= (allCapsWords * 4.5).coerceAtMost(18.0)
            signals.add("Elevated ALL-CAPS emphasis ($allCapsWords words)")
        }

        // 4. Excessive exclamation / question punctuation
        val exclamations = cleaned.count { it == '!' }
        val multiPunct = Regex("[!?]{2,}").findAll(cleaned).count()
        if (exclamations >= 2 || multiPunct > 0) {
            score -= (exclamations * 3.0 + multiPunct * 6.0).coerceAtMost(18.0)
            signals.add("High emotional punctuation density ($exclamations exclamation marks)")
        }

        // 5. Short uncontextualized claim length check
        if (rawTokens.size < 8) {
            score -= 5.0
            signals.add("Very short text sample; high linguistic uncertainty")
        }

        val boundedScore = score.roundToInt().coerceIn(5, 95)
        val label = when {
            boundedScore >= 72 -> "Measured Reporting Tone (Linguistic Signal)"
            boundedScore >= 48 -> "Mixed / Neutral Linguistic Signal"
            else -> "High Sensationalism Pattern (Linguistic Signal)"
        }

        if (signals.isEmpty()) {
            signals.add("Standard neutral phrasing without strong lexical risk triggers")
        }

        return MlLinguisticSignal(
            score = boundedScore,
            label = label,
            modelStatus = "Heuristic NLP signal active • Train ml/train.py on a licensed dataset for calibrated TF-IDF + Logistic Regression",
            tokenCount = rawTokens.size,
            filteredTokenCount = filteredTokens.size,
            detectedSignals = signals
        )
    }
}
