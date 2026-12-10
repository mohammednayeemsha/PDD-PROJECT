package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ml.LinguisticMlSignalAnalyzer
import com.example.model.NewsAnalysis
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.AnalysisScannerLoader
import com.example.ui.components.AnalysisSummaryCard
import com.example.ui.components.CategoryDistributionChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.RegionSelectorChips
import com.example.ui.components.TechCard
import com.example.viewmodel.AnalysisRunState
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    profileState: UiState<UserProfile?>,
    analysesState: UiState<List<NewsAnalysis>>,
    isAdmin: Boolean,
    onOpenTextAnalyzer: () -> Unit,
    onOpenUrlAnalyzer: () -> Unit,
    onOpenImageAnalyzer: () -> Unit,
    onOpenSavedReports: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSelectAnalysis: (NewsAnalysis) -> Unit,
    onToggleSave: (NewsAnalysis) -> Unit
) {
    val analyses = (analysesState as? UiState.Success)?.data.orEmpty()
    val profile = (profileState as? UiState.Success)?.data
    val avgCredibility = if (analyses.isNotEmpty()) {
        analyses.map { it.credibilityScore }.average().roundToInt()
    } else 0
    val savedCount = analyses.count { it.saved }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Fake News Detector",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = profile?.displayName?.let { "Analyst • $it" } ?: "AI Verification Console",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (isAdmin) {
                        IconButton(
                            onClick = onOpenAdmin,
                            modifier = Modifier.testTag("open_admin_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = "Admin Dashboard",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("open_profile_button")
                    ) {
                        Icon(Icons.Default.Person, contentDescription = "User Profile")
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Banner Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(MaterialTheme.shapes.large)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_dashboard_banner_1796907155161),
                            contentDescription = "AI verification intelligence network banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xF0050D1A),
                                            Color(0xB8071326),
                                            Color(0x33071326)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "GEMINI AI + NLP PIPELINE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Verify Claims With Evidence",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "Paste text, scan article URLs, or inspect news images.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }

                // KPI Telemetry Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            label = "ANALYZED",
                            value = "${analyses.size}",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "AVG SCORE",
                            value = if (analyses.isEmpty()) "--" else "$avgCredibility%",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "SAVED",
                            value = "$savedCount",
                            modifier = Modifier.weight(1f),
                            onClick = onOpenSavedReports
                        )
                    }
                }

                // 3 Primary Analysis Modes
                item {
                    Text(
                        text = "Start Verification",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyzerLaunchTile(
                            icon = Icons.AutoMirrored.Filled.Article,
                            title = "Text",
                            subtitle = "Paste news",
                            testTag = "launch_text_analyzer",
                            onClick = onOpenTextAnalyzer,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyzerLaunchTile(
                            icon = Icons.Default.Link,
                            title = "URL",
                            subtitle = "Scan article",
                            testTag = "launch_url_analyzer",
                            onClick = onOpenUrlAnalyzer,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyzerLaunchTile(
                            icon = Icons.Default.ImageSearch,
                            title = "Image",
                            subtitle = "Visual scan",
                            testTag = "launch_image_analyzer",
                            onClick = onOpenImageAnalyzer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Quick Navigation Pills to Map, Saved Reports, AI Assistant
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickModuleButton(
                            icon = Icons.Default.Bookmark,
                            label = "Saved",
                            onClick = onOpenSavedReports,
                            testTag = "dashboard_saved_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickModuleButton(
                            icon = Icons.Default.Map,
                            label = "Region Map",
                            onClick = onOpenMap,
                            testTag = "dashboard_map_button",
                            modifier = Modifier.weight(1f)
                        )
                        QuickModuleButton(
                            icon = Icons.Default.AutoAwesome,
                            label = "AI Helper",
                            onClick = onOpenAssistant,
                            testTag = "dashboard_assistant_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Category Chart
                item {
                    CategoryDistributionChart(analyses = analyses)
                }

                // Recent Analyses
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recent Verifications",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${analyses.size} total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when (analysesState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    is UiState.Error -> {
                        item { ErrorBannerCard(message = analysesState.message) }
                    }

                    is UiState.Success -> {
                        if (analyses.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Default.Psychology,
                                    title = "No Analyses Yet",
                                    subtitle = "Paste a news claim, enter an article URL, or pick a screenshot to run your first evidence-based credibility check.",
                                    actionLabel = "Analyze News Text",
                                    onAction = onOpenTextAnalyzer
                                )
                            }
                        } else {
                            items(analyses.take(6), key = { it.id }) { item ->
                                AnalysisSummaryCard(
                                    analysis = item,
                                    onClick = { onSelectAnalysis(item) },
                                    onToggleSave = { onToggleSave(item) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    TechCard(modifier = modifier, onClick = onClick) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AnalyzerLaunchTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TechCard(
        modifier = modifier.testTag(testTag),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickModuleButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextAnalyzerScreen(
    defaultRegion: String,
    runState: AnalysisRunState,
    onBack: () -> Unit,
    onResetError: () -> Unit,
    onAnalyze: (text: String, region: String?) -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var selectedRegion by rememberSaveable { mutableStateOf<String?>(defaultRegion) }

    val liveMlPreview = remember(inputText) {
        if (inputText.trim().length >= 15) LinguisticMlSignalAnalyzer.analyze(inputText) else null
    }

    LaunchedEffect(Unit) { onResetError() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("News Text Analyzer") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("text_analyzer_back")) {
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
                Text(
                    text = "Paste a headline, social media claim, or full news article below for structured Gemini evidence verification and NLP linguistic analysis.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it.take(6000) },
                    label = { Text("News text or claim") },
                    placeholder = { Text("Paste news text here...") },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("news_text_input")
                )

                if (liveMlPreview != null) {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "LIVE NLP PRE-SCAN (NOT FACT VERIFICATION)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${liveMlPreview.label} • Signal ${liveMlPreview.score}/100 (${liveMlPreview.tokenCount} tokens)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Optional Broad Region (User-Supplied Only)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    RegionSelectorChips(
                        selectedRegion = selectedRegion,
                        onSelectRegion = { selectedRegion = it }
                    )
                }

                when (runState) {
                    is AnalysisRunState.Running -> AnalysisScannerLoader(stageText = runState.stage)
                    is AnalysisRunState.Error -> ErrorBannerCard(
                        message = runState.message,
                        onRetry = { onAnalyze(inputText, selectedRegion) }
                    )
                    else -> Unit
                }

                Button(
                    onClick = { onAnalyze(inputText, selectedRegion) },
                    enabled = runState !is AnalysisRunState.Running && inputText.trim().length >= 15,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("analyze_text_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Analyze Credibility with Gemini AI")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UrlAnalyzerScreen(
    defaultRegion: String,
    runState: AnalysisRunState,
    onBack: () -> Unit,
    onResetError: () -> Unit,
    onAnalyze: (url: String, region: String?) -> Unit
) {
    var urlInput by rememberSaveable { mutableStateOf("") }
    var selectedRegion by rememberSaveable { mutableStateOf<String?>(defaultRegion) }

    LaunchedEffect(Unit) { onResetError() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("News URL Analyzer") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("url_analyzer_back")) {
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
                Text(
                    text = "Enter a public news article URL. The app will fetch the webpage text, extract key claims, inspect framing signals, and evaluate credibility.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it.take(500) },
                    label = { Text("Article URL (https://...)") },
                    placeholder = { Text("https://example.org/news-article") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("news_url_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Optional Broad Region (User-Supplied Only)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    RegionSelectorChips(
                        selectedRegion = selectedRegion,
                        onSelectRegion = { selectedRegion = it }
                    )
                }

                when (runState) {
                    is AnalysisRunState.Running -> AnalysisScannerLoader(stageText = runState.stage)
                    is AnalysisRunState.Error -> ErrorBannerCard(
                        message = runState.message,
                        onRetry = { onAnalyze(urlInput, selectedRegion) }
                    )
                    else -> Unit
                }

                Button(
                    onClick = { onAnalyze(urlInput, selectedRegion) },
                    enabled = runState !is AnalysisRunState.Running && urlInput.trim().length >= 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("analyze_url_button")
                ) {
                    Icon(Icons.Default.Link, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Fetch & Analyze Article")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageAnalyzerScreen(
    defaultRegion: String,
    runState: AnalysisRunState,
    onBack: () -> Unit,
    onResetError: () -> Unit,
    onAnalyze: (bitmap: Bitmap, contextNote: String, region: String?) -> Unit
) {
    val context = LocalContext.current
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var imageError by remember { mutableStateOf<String?>(null) }
    var contextNote by rememberSaveable { mutableStateOf("") }
    var selectedRegion by rememberSaveable { mutableStateOf<String?>(defaultRegion) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = decodeScaledBitmap(context, uri, maxDimension = 1280)
            if (decoded != null) {
                selectedBitmap = decoded
                imageError = null
            } else {
                imageError = "Unable to decode the selected image. Please choose a JPG or PNG image."
            }
        }
    }

    LaunchedEffect(Unit) { onResetError() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Image-Based News Analysis") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("image_analyzer_back")) {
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
                Text(
                    text = "Select a news screenshot, viral graphic, or social media post using Android Photo Picker. Gemini Vision extracts visible claims and flags misleading framing or missing context.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TechCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_image_card"),
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    if (selectedBitmap != null) {
                        Column {
                            Image(
                                bitmap = selectedBitmap!!.asImageBitmap(),
                                contentDescription = "Selected news image preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Image ready for Gemini Vision", style = MaterialTheme.typography.labelLarge)
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                ) {
                                    Text("Change")
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = "Pick image",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text("Tap to Select News Image", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Uses zero-permission Android Photo Picker",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (imageError != null) {
                    ErrorBannerCard(message = imageError!!)
                }

                OutlinedTextField(
                    value = contextNote,
                    onValueChange = { contextNote = it.take(1000) },
                    label = { Text("Optional context or caption") },
                    placeholder = { Text("Where did you see this image? What claim accompanies it?") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("image_context_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Optional Broad Region (User-Supplied Only)",
                        style = MaterialTheme.typography.titleSmall
                    )
                    RegionSelectorChips(
                        selectedRegion = selectedRegion,
                        onSelectRegion = { selectedRegion = it }
                    )
                }

                when (runState) {
                    is AnalysisRunState.Running -> AnalysisScannerLoader(stageText = runState.stage)
                    is AnalysisRunState.Error -> ErrorBannerCard(
                        message = runState.message,
                        onRetry = {
                            selectedBitmap?.let { onAnalyze(it, contextNote, selectedRegion) }
                        }
                    )
                    else -> Unit
                }

                Button(
                    onClick = {
                        selectedBitmap?.let { onAnalyze(it, contextNote, selectedRegion) }
                    },
                    enabled = runState !is AnalysisRunState.Running && selectedBitmap != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("analyze_image_button")
                ) {
                    Icon(Icons.Default.ImageSearch, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Inspect Image with Gemini Vision")
                }
            }
        }
    }
}

private fun decodeScaledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val largest = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (largest / sampleSize > maxDimension) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    } catch (_: Exception) {
        null
    }
}
