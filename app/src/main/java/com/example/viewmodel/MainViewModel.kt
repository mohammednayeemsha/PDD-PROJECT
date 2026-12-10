package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppPreferences
import com.example.core.SettingsStore
import com.example.core.ThemeMode
import com.example.ml.LinguisticMlSignalAnalyzer
import com.example.ml.MlLinguisticSignal
import com.example.model.BackendHealthStatus
import com.example.model.ChatMessage
import com.example.model.FeedbackCategory
import com.example.model.FeedbackStatus
import com.example.model.ModerationStatus
import com.example.model.NewsAnalysis
import com.example.model.RegionalReport
import com.example.model.UiState
import com.example.model.UserFeedback
import com.example.model.UserProfile
import com.example.supabase.SupabaseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

sealed interface AnalysisRunState {
    data object Idle : AnalysisRunState
    data class Running(val stage: String) : AnalysisRunState
    data class Completed(val analysis: NewsAnalysis, val mlSignal: MlLinguisticSignal) : AnalysisRunState
    data class Error(val message: String) : AnalysisRunState
}

class MainViewModel(
    private val repository: SupabaseRepository,
    private val settingsStore: SettingsStore
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = settingsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppPreferences())

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _userProfile = MutableStateFlow<UiState<UserProfile?>>(UiState.Loading)
    val userProfile: StateFlow<UiState<UserProfile?>> = _userProfile.asStateFlow()

    private val _analysesState = MutableStateFlow<UiState<List<NewsAnalysis>>>(UiState.Loading)
    val analysesState: StateFlow<UiState<List<NewsAnalysis>>> = _analysesState.asStateFlow()

    private val _regionalReportsState = MutableStateFlow<UiState<List<RegionalReport>>>(UiState.Loading)
    val regionalReportsState: StateFlow<UiState<List<RegionalReport>>> = _regionalReportsState.asStateFlow()

    private val _userFeedbackState = MutableStateFlow<UiState<List<UserFeedback>>>(UiState.Loading)
    val userFeedbackState: StateFlow<UiState<List<UserFeedback>>> = _userFeedbackState.asStateFlow()

    private val _adminUsersState = MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList()))
    val adminUsersState: StateFlow<UiState<List<UserProfile>>> = _adminUsersState.asStateFlow()

    private val _adminAnalysesState = MutableStateFlow<UiState<List<NewsAnalysis>>>(UiState.Success(emptyList()))
    val adminAnalysesState: StateFlow<UiState<List<NewsAnalysis>>> = _adminAnalysesState.asStateFlow()

    private val _adminFeedbackState = MutableStateFlow<UiState<List<UserFeedback>>>(UiState.Success(emptyList()))
    val adminFeedbackState: StateFlow<UiState<List<UserFeedback>>> = _adminFeedbackState.asStateFlow()

    private val _backendHealth = MutableStateFlow<BackendHealthStatus?>(null)
    val backendHealth: StateFlow<BackendHealthStatus?> = _backendHealth.asStateFlow()

    private val _analysisRunState = MutableStateFlow<AnalysisRunState>(AnalysisRunState.Idle)
    val analysisRunState: StateFlow<AnalysisRunState> = _analysisRunState.asStateFlow()

    private val _selectedAnalysis = MutableStateFlow<NewsAnalysis?>(null)
    val selectedAnalysis: StateFlow<NewsAnalysis?> = _selectedAnalysis.asStateFlow()

    private val _selectedMlSignal = MutableStateFlow<MlLinguisticSignal?>(null)
    val selectedMlSignal: StateFlow<MlLinguisticSignal?> = _selectedMlSignal.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Hello! I am your AI Fact-Check Assistant powered by Gemini. Paste a headline, claim, or verification question to break down claims and plan lateral verification steps."
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isChatSending = MutableStateFlow(false)
    val isChatSending: StateFlow<Boolean> = _isChatSending.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    init {
        refreshAllData()
    }

    fun refreshAllData() {
        viewModelScope.launch {
            repository.fetchUserProfile().fold(
                onSuccess = { _userProfile.value = UiState.Success(it) },
                onFailure = { _userProfile.value = UiState.Error(it.localizedMessage ?: "Failed to load profile.") }
            )

            repository.fetchUserAnalyses().fold(
                onSuccess = { _analysesState.value = UiState.Success(it) },
                onFailure = { _analysesState.value = UiState.Error(it.localizedMessage ?: "Failed to load analyses.") }
            )

            repository.fetchRegionalReports().fold(
                onSuccess = { _regionalReportsState.value = UiState.Success(it) },
                onFailure = { _regionalReportsState.value = UiState.Error(it.localizedMessage ?: "Failed to load regional map.") }
            )

            repository.fetchUserFeedback().fold(
                onSuccess = { _userFeedbackState.value = UiState.Success(it) },
                onFailure = { _userFeedbackState.value = UiState.Error(it.localizedMessage ?: "Failed to load feedback.") }
            )

            repository.checkBackendHealth().onSuccess { _backendHealth.value = it }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun resetAnalysisRunState() {
        _analysisRunState.value = AnalysisRunState.Idle
    }

    fun selectAnalysis(analysis: NewsAnalysis) {
        _selectedAnalysis.value = analysis
        _selectedMlSignal.value = LinguisticMlSignalAnalyzer.analyze(analysis.contentSnippet)
        if (analysis.id.isNotBlank() && analysis.sources.isEmpty()) {
            viewModelScope.launch {
                repository.fetchEvidenceAndSources(analysis.id).onSuccess { (sources, evidence) ->
                    val current = _selectedAnalysis.value
                    if (current != null && current.id == analysis.id && sources.isNotEmpty()) {
                        _selectedAnalysis.value = current.copy(
                            sources = sources,
                            evidenceRecords = evidence,
                            supportingSources = sources.filter { it.stance != "CONTRADICTING" }.map { it.name },
                            contradictingSources = sources.filter { it.stance == "CONTRADICTING" }.map { it.name }
                        )
                    }
                }
            }
        }
    }

    fun analyzeText(text: String, region: String?, onComplete: (NewsAnalysis) -> Unit) {
        viewModelScope.launch {
            _analysisRunState.value = AnalysisRunState.Running("Extracting NLP linguistic signals & running Gemini verification...")
            repository.analyzeNewsText(text, region, preferences.value.autoSaveAnalyses).fold(
                onSuccess = { outcome ->
                    _selectedAnalysis.value = outcome.analysis
                    _selectedMlSignal.value = outcome.mlSignal
                    _analysisRunState.value = AnalysisRunState.Completed(outcome.analysis, outcome.mlSignal)
                    refreshAllData()
                    onComplete(outcome.analysis)
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    Log.e(TAG, "Text analysis failed", err)
                    _analysisRunState.value = AnalysisRunState.Error(err.localizedMessage ?: "Text analysis failed.")
                }
            )
        }
    }

    fun analyzeUrl(url: String, region: String?, onComplete: (NewsAnalysis) -> Unit) {
        viewModelScope.launch {
            _analysisRunState.value = AnalysisRunState.Running("Running SSRF-safe server URL fetch & Gemini verification...")
            repository.analyzeNewsUrl(url, region, preferences.value.autoSaveAnalyses).fold(
                onSuccess = { outcome ->
                    _selectedAnalysis.value = outcome.analysis
                    _selectedMlSignal.value = outcome.mlSignal
                    _analysisRunState.value = AnalysisRunState.Completed(outcome.analysis, outcome.mlSignal)
                    refreshAllData()
                    onComplete(outcome.analysis)
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    Log.e(TAG, "URL analysis failed", err)
                    _analysisRunState.value = AnalysisRunState.Error(err.localizedMessage ?: "URL analysis failed.")
                }
            )
        }
    }

    fun analyzeImage(bitmap: Bitmap, contextNote: String, region: String?, onComplete: (NewsAnalysis) -> Unit) {
        viewModelScope.launch {
            _analysisRunState.value = AnalysisRunState.Running("Inspecting news image claims with multimodal Gemini AI...")
            repository.analyzeNewsImage(bitmap, contextNote, region, preferences.value.autoSaveAnalyses).fold(
                onSuccess = { outcome ->
                    _selectedAnalysis.value = outcome.analysis
                    _selectedMlSignal.value = outcome.mlSignal
                    _analysisRunState.value = AnalysisRunState.Completed(outcome.analysis, outcome.mlSignal)
                    refreshAllData()
                    onComplete(outcome.analysis)
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    Log.e(TAG, "Image analysis failed", err)
                    _analysisRunState.value = AnalysisRunState.Error(err.localizedMessage ?: "Image analysis failed.")
                }
            )
        }
    }

    fun toggleBookmark(analysis: NewsAnalysis) {
        viewModelScope.launch {
            val targetId = repository.saveAnalysisManually(analysis).getOrElse {
                _statusBanner.value = it.localizedMessage ?: "Could not save analysis before bookmarking."
                return@launch
            }
            val newSaved = !analysis.saved
            repository.setBookmark(targetId, newSaved).fold(
                onSuccess = {
                    if (_selectedAnalysis.value?.id == analysis.id || _selectedAnalysis.value?.id == targetId) {
                        _selectedAnalysis.value = _selectedAnalysis.value?.copy(id = targetId, saved = newSaved)
                    }
                    _statusBanner.value = if (newSaved) "Saved to Reports" else "Removed from Saved Reports"
                    refreshAllData()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Could not update bookmark." }
            )
        }
    }

    fun shareAnalysisToRegionalMap(analysis: NewsAnalysis, region: String) {
        viewModelScope.launch {
            repository.shareToRegionalMap(analysis, region).fold(
                onSuccess = {
                    if (_selectedAnalysis.value?.id == analysis.id) {
                        _selectedAnalysis.value = _selectedAnalysis.value?.copy(sharedToMap = true, region = region)
                    }
                    _statusBanner.value = "Published broad-region report ($region)"
                    refreshAllData()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Could not publish regional report." }
            )
        }
    }

    fun deleteAnalysis(analysisId: String) {
        viewModelScope.launch {
            repository.deleteAnalysis(analysisId).fold(
                onSuccess = {
                    if (_selectedAnalysis.value?.id == analysisId) _selectedAnalysis.value = null
                    _statusBanner.value = "Analysis deleted"
                    refreshAllData()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Failed to delete analysis." }
            )
        }
    }

    fun submitFeedback(analysisId: String?, rating: Int, category: FeedbackCategory, comment: String) {
        viewModelScope.launch {
            repository.submitFeedback(analysisId, rating, category, comment).fold(
                onSuccess = {
                    _statusBanner.value = "Feedback saved."
                    refreshAllData()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Failed to submit feedback." }
            )
        }
    }

    fun updateProfile(displayName: String, region: String?) {
        viewModelScope.launch {
            repository.updateUserProfile(displayName, region).fold(
                onSuccess = {
                    _statusBanner.value = "Profile updated"
                    refreshAllData()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Failed to update profile." }
            )
        }
    }

    fun deleteAllMyUserData() {
        viewModelScope.launch {
            repository.deleteMyAccountData().fold(
                onSuccess = {
                    _selectedAnalysis.value = null
                    _statusBanner.value = "All analyses, bookmarks, regional reports, and feedback cleared."
                    refreshAllData()
                },
                onFailure = { _statusBanner.value = it.localizedMessage ?: "Data deletion failed." }
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setDefaultRegion(region: String) {
        viewModelScope.launch { settingsStore.setDefaultRegion(region) }
    }

    fun setShowMlBreakdown(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setShowMlSignalBreakdown(enabled) }
    }

    fun setAutoSave(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoSaveAnalyses(enabled) }
    }

    fun updateAdminModeration(analysisId: String, status: ModerationStatus) {
        _statusBanner.value = "Admin moderation requires server-side admin credentials."
    }

    fun updateAdminFeedbackStatus(feedbackId: String, status: FeedbackStatus) {
        _statusBanner.value = "Admin feedback triage requires server-side admin credentials."
    }

    fun sendChatMessage(message: String) {
        val trimmed = message.trim()
        if (trimmed.isEmpty() || _isChatSending.value) return
        val priorHistory = _chatMessages.value.filter { it.id != "welcome" }
        _chatMessages.value = _chatMessages.value + ChatMessage(id = UUID.randomUUID().toString(), isUser = true, text = trimmed)
        _isChatSending.value = true
        _streamingReply.value = "Checking with AI Fact-Check Assistant..."
        _chatError.value = null

        viewModelScope.launch {
            repository.sendAssistantMessage(priorHistory, trimmed).fold(
                onSuccess = { reply ->
                    _chatMessages.value = _chatMessages.value + ChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = reply
                    )
                },
                onFailure = { err ->
                    if (err is CancellationException) throw err
                    _chatError.value = err.localizedMessage ?: "Assistant request failed."
                }
            )
            _streamingReply.value = null
            _isChatSending.value = false
        }
    }

    fun clearChat() {
        _chatError.value = null
        _streamingReply.value = null
        _chatMessages.value = listOf(
            ChatMessage(
                id = "welcome",
                isUser = false,
                text = "Conversation cleared. Ask me to break down a claim, evaluate source reliability, or check framing bias."
            )
        )
    }
}
