package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ml.LinguisticMlSignalAnalyzer
import com.example.model.EvidenceItem
import com.example.model.NewsAnalysis
import com.example.model.NewsSourceItem
import com.example.model.RegionalReport
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VerdictCategory
import com.example.model.FeedbackCategory
import com.example.supabase.LocalWorkspaceStore
import com.example.ui.components.CredibilityGauge
import com.example.ui.components.VerdictBadge
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AnalysisResultScreen
import com.example.ui.screens.CredibilityExplanationScreen
import com.example.ui.screens.EvidenceAndSourcesScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.NewsMapScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SavedReportsScreen
import com.example.ui.screens.TextAnalyzerScreen
import com.example.ui.screens.UrlAnalyzerScreen
import com.example.ui.theme.FakeNewsDetectorTheme
import com.example.viewmodel.AnalysisRunState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleAnalysis(id: String = "a1", saved: Boolean = false) = NewsAnalysis(
        id = id,
        userId = "u1",
        inputType = "TEXT",
        title = "Municipal Transit Study Published",
        contentSnippet = "Officials published a study reviewing rail ridership.",
        category = "LIKELY_TRUE",
        credibilityScore = 82,
        confidenceLevel = "HIGH",
        mlSignalScore = 76,
        mlSignalLabel = "Measured Reporting Pattern",
        evidenceSummary = "Consistent with published regional transit board reports.",
        reasoning = "Cites verifiable agency figures without manipulative phrasing.",
        uncertaintyExplanation = "Underlying spreadsheet appendix was not attached.",
        extractedClaims = listOf("Ridership increased 12% year over year."),
        suspiciousPhrases = emptyList(),
        missingContext = listOf("Seasonal weather adjustments"),
        supportingSources = listOf("Regional Transit Authority"),
        contradictingSources = emptyList(),
        sources = listOf(
            NewsSourceItem(
                id = "s1",
                name = "Regional Transit Authority",
                url = "https://example.org/transit-2026",
                stance = "SUPPORTING",
                publishedAt = "2026-10-01"
            )
        ),
        evidenceRecords = listOf(
            EvidenceItem(
                id = "e1",
                evidenceType = "SUPPORTING",
                summary = "Official annual ridership bulletin confirms 12% growth.",
                sourceName = "Regional Transit Authority",
                publishedAt = "2026-10-01"
            )
        ),
        region = "North America",
        saved = saved
    )

    @Test
    fun appMetadataIsConfigured() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Fake News Detector", context.getString(R.string.app_name))
    }

    @Test
    fun credibilityGaugeAndVerdictBadgeRenderCorrectly() {
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                VerdictBadge(category = VerdictCategory.LIKELY_TRUE)
                CredibilityGauge(score = 84, category = VerdictCategory.LIKELY_TRUE)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("LIKELY TRUE").assertIsDisplayed()
        composeTestRule.onNodeWithText("84").assertIsDisplayed()
        composeTestRule.onNodeWithText("CREDIBILITY").assertIsDisplayed()
    }

    @Test
    fun localWorkspaceStorePersistsProfileAnalysesBookmarksReportsAndClearsData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalWorkspaceStore(context)
        store.clearAllUserData()

        val updatedProfile = store.updateProfile("Direct Analyst", "Europe")
        assertEquals("Direct Analyst", updatedProfile.displayName)
        assertEquals("Europe", updatedProfile.region)

        val saved = store.upsertAnalysis(sampleAnalysis(id = "a_local_1", saved = false))
        store.setBookmark(saved.id, true)
        store.markSharedToMap(saved, "Europe")
        store.addFeedback(saved.id, 5, FeedbackCategory.ACCURACY, "Helpful verification breakdown.")

        val reloadedAnalyses = store.getAnalyses()
        assertEquals(1, reloadedAnalyses.size)
        assertTrue(reloadedAnalyses.first().saved)
        assertTrue(reloadedAnalyses.first().sharedToMap)
        assertEquals(1, store.getRegionalReports().size)
        assertEquals(1, store.getFeedback().size)

        store.clearAllUserData()
        assertTrue(store.getAnalyses().isEmpty())
        assertTrue(store.getRegionalReports().isEmpty())
        assertTrue(store.getFeedback().isEmpty())
    }

    @Test
    fun homeDashboardHidesAdminButtonForStandardUser() {
        val profile = UserProfile(id = "u1", userId = "u1", displayName = "Analyst Jane", email = "jane@example.com")
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                HomeDashboardScreen(
                    profileState = UiState.Success(profile),
                    analysesState = UiState.Success(listOf(sampleAnalysis())),
                    isAdmin = false,
                    onOpenTextAnalyzer = {},
                    onOpenUrlAnalyzer = {},
                    onOpenImageAnalyzer = {},
                    onOpenSavedReports = {},
                    onOpenMap = {},
                    onOpenAssistant = {},
                    onOpenProfile = {},
                    onOpenSettings = {},
                    onOpenAdmin = {},
                    onSelectAnalysis = {},
                    onToggleSave = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_profile_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_settings_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_admin_button").assertDoesNotExist()
    }

    @Test
    fun textAndUrlAnalyzersValidateInputBeforeEnablingSubmit() {
        var submittedText = ""
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                TextAnalyzerScreen(
                    defaultRegion = "North America",
                    runState = AnalysisRunState.Idle,
                    onBack = {},
                    onResetError = {},
                    onAnalyze = { text, _ -> submittedText = text }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("analyze_text_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("news_text_input")
            .performTextInput("Officials published a new regional transit budget report for 2026.")
        composeTestRule.onNodeWithTag("analyze_text_button").performScrollTo().assertIsEnabled().performClick()
        assertTrue(submittedText.contains("regional transit budget"))
    }

    @Test
    fun urlAnalyzerEnablesSubmitWhenUrlEntered() {
        var submittedUrl = ""
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                UrlAnalyzerScreen(
                    defaultRegion = "Europe",
                    runState = AnalysisRunState.Idle,
                    onBack = {},
                    onResetError = {},
                    onAnalyze = { url, _ -> submittedUrl = url }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("analyze_url_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("news_url_input").performTextInput("https://example.org/news/report")
        composeTestRule.onNodeWithTag("analyze_url_button").performScrollTo().assertIsEnabled().performClick()
        assertEquals("https://example.org/news/report", submittedUrl)
    }

    @Test
    fun analysisResultOpensExplanationAndEvidenceScreens() {
        var explanationOpened = false
        var evidenceOpened = false
        val item = sampleAnalysis()
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                AnalysisResultScreen(
                    analysis = item,
                    showMlBreakdown = true,
                    defaultRegion = "North America",
                    onBack = {},
                    onOpenExplanation = { explanationOpened = true },
                    onOpenEvidenceSources = { evidenceOpened = true },
                    onToggleSave = {},
                    onShareToMap = { _, _ -> },
                    onSubmitFeedback = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("LIKELY TRUE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_explanation_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("open_evidence_sources_button").performScrollTo().performClick()
        assertTrue(explanationOpened)
        assertTrue(evidenceOpened)
    }

    @Test
    fun evidenceAndSourcesScreenDisplaysNormalizedSourcesAndRecords() {
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                EvidenceAndSourcesScreen(analysis = sampleAnalysis(), onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Evidence & Sources").assertIsDisplayed()
        composeTestRule.onNodeWithText("Regional Transit Authority").assertIsDisplayed()
    }

    @Test
    fun credibilityExplanationRendersSignalBreakdown() {
        val item = sampleAnalysis()
        val signal = LinguisticMlSignalAnalyzer.analyze(item.contentSnippet)
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                CredibilityExplanationScreen(analysis = item, mlSignal = signal, onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Credibility Explanation").assertIsDisplayed()
    }

    @Test
    fun historyAndSavedReportsFilterEntriesCorrectly() {
        val items = listOf(
            sampleAnalysis(id = "a1", saved = true),
            sampleAnalysis(id = "a2", saved = false).copy(title = "Solar Grid Expansion Update")
        )
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                SavedReportsScreen(
                    analysesState = UiState.Success(items),
                    onBack = {},
                    onSelectAnalysis = {},
                    onToggleSave = {},
                    onOpenTextAnalyzer = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Municipal Transit Study Published").assertIsDisplayed()
        composeTestRule.onNodeWithText("Solar Grid Expansion Update").assertDoesNotExist()
    }

    @Test
    fun historyScreenFiltersBySearchQuery() {
        val items = listOf(
            sampleAnalysis(id = "a1", saved = true),
            sampleAnalysis(id = "a2", saved = false).copy(title = "Solar Grid Expansion Update")
        )
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                HistoryScreen(
                    analysesState = UiState.Success(items),
                    onSelectAnalysis = {},
                    onToggleSave = {},
                    onDeleteAnalysis = {},
                    onOpenTextAnalyzer = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("history_search_input").performTextInput("Solar")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Solar Grid Expansion Update").assertIsDisplayed()
        composeTestRule.onNodeWithText("Municipal Transit Study Published").assertDoesNotExist()
    }

    @Test
    fun newsMapDisplaysPrivacyNoticeAndRegionalReports() {
        val report = RegionalReport(
            id = "r1",
            userId = "u1",
            analysisId = "a1",
            region = "Europe",
            category = "MISLEADING",
            credibilityScore = 36,
            headline = "Out-of-context energy chart shared online",
            published = true
        )
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                NewsMapScreen(reportsState = UiState.Success(listOf(report)), onOpenTextAnalyzer = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("News Detection Map").assertIsDisplayed()
        composeTestRule.onNodeWithText("All Regions (1)").assertIsDisplayed()
    }

    @Test
    fun profileDisplaysPrivacyAndDataDeletionControls() {
        val profile = UserProfile(id = "u1", userId = "u1", displayName = "Analyst Jane", email = "jane@example.com")
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                ProfileScreen(
                    profileState = UiState.Success(profile),
                    feedbackState = UiState.Success(emptyList()),
                    isAdmin = false,
                    onBack = {},
                    onUpdateProfile = { _, _ -> },
                    onSubmitFeedback = { _, _, _, _ -> },
                    onOpenAdmin = {},
                    onDeleteAllData = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_privacy_policy_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_my_data_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sign_out_button").assertDoesNotExist()
    }

    @Test
    fun adminDashboardBlocksNonAdminUsers() {
        composeTestRule.setContent {
            FakeNewsDetectorTheme(darkTheme = true) {
                AdminDashboardScreen(
                    isAdmin = false,
                    usersState = UiState.Success(emptyList()),
                    analysesState = UiState.Success(emptyList()),
                    feedbackState = UiState.Success(emptyList()),
                    onBack = {},
                    onUpdateModeration = { _, _ -> },
                    onUpdateFeedbackStatus = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Admin Access Enforced on Server").assertIsDisplayed()
    }
}
