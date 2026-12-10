package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppPreferences
import com.example.core.ThemeMode
import com.example.model.FeedbackCategory
import com.example.model.FeedbackStatus
import com.example.model.ModerationStatus
import com.example.model.NewsAnalysis
import com.example.model.UiState
import com.example.model.UserFeedback
import com.example.model.UserProfile
import com.example.ui.components.CategoryDistributionChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.FeedbackDialog
import com.example.ui.components.RegionSelectorChips
import com.example.ui.components.TechCard
import com.example.ui.components.VerdictBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.VerdictVerified

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    feedbackState: UiState<List<UserFeedback>>,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onUpdateProfile: (displayName: String, region: String?) -> Unit,
    onSubmitFeedback: (String?, Int, FeedbackCategory, String) -> Unit,
    onOpenAdmin: () -> Unit,
    onDeleteAllData: () -> Unit = {}
) {
    val profile = (profileState as? UiState.Success)?.data
    var displayName by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf<String?>(null) }
    var initialized by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (profile != null && !initialized) {
            displayName = profile.displayName
            selectedRegion = profile.region
            initialized = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("User Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "User avatar",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = profile?.displayName ?: "Analyst",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = profile?.email ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isAdmin) "VERIFIED ADMIN • ${profile?.totalAnalyses ?: 0} analyses"
                                else "ANALYST • ${profile?.totalAnalyses ?: 0} analyses",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Edit Profile", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(80) },
                            label = { Text("Display Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_name_input")
                        )
                        Text("Default Broad Region", style = MaterialTheme.typography.titleSmall)
                        RegionSelectorChips(
                            selectedRegion = selectedRegion,
                            onSelectRegion = { selectedRegion = it }
                        )
                        Button(
                            onClick = { onUpdateProfile(displayName, selectedRegion) },
                            enabled = displayName.trim().isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_profile_button")
                        ) {
                            Text("Save Profile Changes")
                        }
                    }
                }

                if (isAdmin) {
                    Button(
                        onClick = onOpenAdmin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("profile_open_admin_button")
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Admin Dashboard")
                    }
                }

                OutlinedButton(
                    onClick = { showFeedbackDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_submit_feedback_button")
                ) {
                    Icon(Icons.Default.Feedback, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Submit Platform Feedback")
                }

                val myFeedback = (feedbackState as? UiState.Success)?.data.orEmpty()
                if (myFeedback.isNotEmpty()) {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Your Recent Feedback", style = MaterialTheme.typography.titleSmall)
                            myFeedback.take(5).forEach { fb ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${fb.feedbackCategory.displayName} • ${fb.rating}/5",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = fb.feedbackStatus.displayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(fb.comment, style = MaterialTheme.typography.bodySmall)
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_privacy_policy_button")
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Privacy Policy & Terms of Service")
                }

                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_my_data_button")
                ) {
                    Text("Delete All My Analysis Data", color = MaterialTheme.colorScheme.error)
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showFeedbackDialog) {
        FeedbackDialog(
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { rating, cat, comment ->
                showFeedbackDialog = false
                onSubmitFeedback(null, rating, cat, comment)
            }
        )
    }

    if (showDeleteConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Personal Data?") },
            text = {
                Text("This permanently removes your saved reports, analysis history, regional map submissions, and feedback from this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    modifier = Modifier.testTag("confirm_delete_data_button")
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showPrivacyDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy & Terms") },
            text = {
                Text(
                    "Privacy: Fake News Detector works directly without requiring an account or login. It never collects GPS location or broad device storage access. Image analysis uses the zero-permission Android Photo Picker and stores your workspace history locally on-device.\n\n" +
                        "Terms: AI and machine-learning scores are verification decision-support tools and are NOT official fact-checking certifications. Always verify important claims with primary sources."
                )
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDefaultRegionChange: (String) -> Unit,
    onShowMlToggle: (Boolean) -> Unit,
    onAutoSaveToggle: (Boolean) -> Unit,
    onOpenAdmin: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Appearance Theme", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = preferences.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Analysis & Transparency", style = MaterialTheme.typography.titleMedium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Show ML Linguistic Breakdown", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Display separate NLP writing-pattern telemetry on results",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.showMlSignalBreakdown,
                                onCheckedChange = onShowMlToggle,
                                modifier = Modifier.testTag("toggle_ml_breakdown")
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-Save History", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Automatically save completed verifications to your local workspace",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = preferences.autoSaveAnalyses,
                                onCheckedChange = onAutoSaveToggle,
                                modifier = Modifier.testTag("toggle_auto_save")
                            )
                        }
                    }
                }

                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Default Broad Region", style = MaterialTheme.typography.titleMedium)
                        RegionSelectorChips(
                            selectedRegion = preferences.defaultRegion,
                            onSelectRegion = { if (it != null) onDefaultRegionChange(it) },
                            allowNone = false
                        )
                    }
                }

                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Verification Integrity & Privacy", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = "• AI verification runs server-side via Supabase Edge Functions & Gemini — no login required.\n" +
                                "• History, bookmarks, and profile settings stay private in your local device workspace.\n" +
                                "• Model predictions are clearly separated from verified facts; sources are never fabricated.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (isAdmin) {
                    OutlinedButton(
                        onClick = onOpenAdmin,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_open_admin_button")
                    ) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Admin Dashboard")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    usersState: UiState<List<UserProfile>>,
    analysesState: UiState<List<NewsAnalysis>>,
    feedbackState: UiState<List<UserFeedback>>,
    onBack: () -> Unit,
    onUpdateModeration: (String, ModerationStatus) -> Unit,
    onUpdateFeedbackStatus: (String, FeedbackStatus) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!isAdmin) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .padding(16.dp)
                ) {
                    EmptyStateCard(
                        icon = Icons.Default.Lock,
                        title = "Admin Access Enforced on Server",
                        subtitle = "Your current account does not hold verified server-side admin permissions in Firestore Security Rules.",
                        actionLabel = "Return",
                        onAction = onBack
                    )
                }
                return@Box
            }

            val users = (usersState as? UiState.Success)?.data.orEmpty()
            val analyses = (analysesState as? UiState.Success)?.data.orEmpty()
            val feedback = (feedbackState as? UiState.Success)?.data.orEmpty()

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Summary KPIs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdminKpiCard("USERS", "${users.size}", Modifier.weight(1f))
                        AdminKpiCard("ANALYSES", "${analyses.size}", Modifier.weight(1f))
                        AdminKpiCard("FEEDBACK", "${feedback.size}", Modifier.weight(1f))
                    }
                }

                // System Health Card
                item {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = VerdictVerified)
                                Text("System Health & Pipeline Status", style = MaterialTheme.typography.titleMedium)
                            }
                            HealthRow("Supabase PostgreSQL RLS", if (analysesState is UiState.Error) "Check Policy / Config" else "Active & Server-Enforced")
                            HealthRow("AI Verification Edge Function", "Supabase Functions -> Gemini (Server-Side)")
                            HealthRow("Python ML Module (/ml/)", "Pipeline ready • Awaiting licensed dataset training")
                        }
                    }
                }

                // Category Statistics
                item {
                    CategoryDistributionChart(analyses = analyses)
                }

                if (analysesState is UiState.Error) {
                    item { ErrorBannerCard(message = analysesState.message) }
                }

                // Recent Reports Management
                item {
                    Text("Recent Reports & Moderation", style = MaterialTheme.typography.titleMedium)
                }
                if (analysesState is UiState.Loading) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    items(analyses.take(10), key = { it.id }) { report ->
                        TechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VerdictBadge(category = report.verdictCategory)
                                    Text(
                                        text = "${report.credibilityScore}/100 • ${report.moderation.displayName}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                Text(report.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = formatTimestamp(report.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ModerationStatus.entries.forEach { status ->
                                        FilterChip(
                                            selected = report.moderation == status,
                                            onClick = { onUpdateModeration(report.id, status) },
                                            label = { Text(status.displayName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // User Feedback Management
                item {
                    Text("User Feedback Queue", style = MaterialTheme.typography.titleMedium)
                }
                if (feedback.isEmpty()) {
                    item {
                        Text(
                            text = "No user feedback entries yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(feedback.take(10), key = { it.id }) { fb ->
                        TechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${fb.feedbackCategory.displayName} • Rating ${fb.rating}/5",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = fb.feedbackStatus.displayName,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Text(fb.comment, style = MaterialTheme.typography.bodyMedium)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FeedbackStatus.entries.forEach { status ->
                                        FilterChip(
                                            selected = fb.feedbackStatus == status,
                                            onClick = { onUpdateFeedbackStatus(fb.id, status) },
                                            label = { Text(status.displayName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(label: String, value: String, modifier: Modifier = Modifier) {
    TechCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HealthRow(label: String, status: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VerdictVerified, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
    }
}
