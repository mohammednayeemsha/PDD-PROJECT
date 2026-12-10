package com.example

import com.example.ai.UrlArticleFetcher
import com.example.ml.LinguisticMlSignalAnalyzer
import com.example.model.ConfidenceLevel
import com.example.model.FeedbackCategory
import com.example.model.FeedbackStatus
import com.example.model.InputType
import com.example.model.ModerationStatus
import com.example.model.VerdictCategory
import com.example.supabase.InputValidators
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun linguisticAnalyzer_flagsSensationalistLanguageLowerThanMeasuredReporting() {
        val sensational = LinguisticMlSignalAnalyzer.analyze(
            "SHOCKING BOMBSHELL EXPOSED!!! SECRET COVERUP GUARANTEED 100% HOAX! SHARE URGENT NOW!!!"
        )
        val measured = LinguisticMlSignalAnalyzer.analyze(
            "According to a report published by the university research department, officials confirmed new peer-reviewed survey data on regional transit."
        )

        assertTrue(measured.score > sensational.score)
        assertTrue(sensational.detectedSignals.isNotEmpty())
        assertTrue(measured.filteredTokenCount < measured.tokenCount)
        assertTrue(measured.score in 0..100)
        assertTrue(sensational.score in 0..100)
    }

    @Test
    fun linguisticAnalyzer_handlesBlankInputGracefully() {
        val result = LinguisticMlSignalAnalyzer.analyze("   ")
        assertEquals(50, result.score)
        assertEquals(0, result.tokenCount)
    }

    @Test
    fun inputValidators_blockSsrfAndInvalidInputs() {
        assertTrue(InputValidators.validatePublicHttpUrl("https://reuters.com/world/report").isSuccess)
        assertTrue(InputValidators.validatePublicHttpUrl("http://localhost:8080/admin").isFailure)
        assertTrue(InputValidators.validatePublicHttpUrl("http://127.0.0.1/secret").isFailure)
        assertTrue(InputValidators.validatePublicHttpUrl("http://169.254.169.254/latest/meta-data").isFailure)
        assertTrue(InputValidators.validatePublicHttpUrl("http://192.168.1.1/router").isFailure)
        assertTrue(InputValidators.validatePublicHttpUrl("http://10.0.0.5/internal").isFailure)
        assertTrue(InputValidators.validatePublicHttpUrl("ftp://example.org/file").isFailure)
        assertTrue(InputValidators.validatePublicHttpUrl("javascript:alert(1)").isFailure)

        assertNotNull(InputValidators.validateNewsText("too short"))
        assertNull(InputValidators.validateNewsText("Officials published a verified budget summary for 2026."))
    }

    @Test
    fun isoTimestampParser_parsesSupabaseTimestamptz() {
        val parsed = InputValidators.parseIsoTimestampMillis("2026-12-10T12:30:00.123456+00:00")
        assertNotNull(parsed)
        val parsedZ = InputValidators.parseIsoTimestampMillis("2026-12-10T12:30:00Z")
        assertNotNull(parsedZ)
        assertNull(InputValidators.parseIsoTimestampMillis(""))
    }

    @Test
    fun urlArticleFetcher_rejectsNonHttpSchemesAndInvalidHosts() = runBlocking {
        val fetcher = UrlArticleFetcher()
        assertTrue(fetcher.fetchArticle("ftp://example.com/article").isFailure)
        assertTrue(fetcher.fetchArticle("javascript:alert(1)").isFailure)
        assertTrue(fetcher.fetchArticle("https://localhost/news").isFailure)
        assertTrue(fetcher.fetchArticle("   ").isFailure)
    }

    @Test
    fun enumSafeParsers_handleUnknownAndMixedCaseValuesWithoutThrowing() {
        assertEquals(VerdictCategory.UNVERIFIED, VerdictCategory.safeFrom("UNKNOWN_VALUE"))
        assertEquals(VerdictCategory.LIKELY_TRUE, VerdictCategory.safeFrom("likely_true"))
        assertEquals(VerdictCategory.MISLEADING, VerdictCategory.safeFrom("MISLEADING"))
        assertEquals(VerdictCategory.LIKELY_FALSE, VerdictCategory.safeFrom("likely_false"))
        assertEquals(VerdictCategory.VERIFIED, VerdictCategory.safeFrom("VERIFIED"))
        assertEquals(ConfidenceLevel.LOW, ConfidenceLevel.safeFrom(null))
        assertEquals(InputType.URL, InputType.safeFrom("url"))
        assertEquals(FeedbackCategory.OTHER, FeedbackCategory.safeFrom("UNKNOWN"))
        assertEquals(FeedbackStatus.OPEN, FeedbackStatus.safeFrom(null))
        assertEquals(ModerationStatus.ACTIVE, ModerationStatus.safeFrom("UNKNOWN"))
    }
}
