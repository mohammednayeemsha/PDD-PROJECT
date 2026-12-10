package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BROAD_REGIONS
import com.example.model.ChatMessage
import com.example.model.NewsAnalysis
import com.example.model.RegionalReport
import com.example.model.UiState
import com.example.model.VerdictCategory
import com.example.ui.components.AnalysisSummaryCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.TechCard
import com.example.ui.components.VerdictBadge
import com.example.ui.components.accentColor
import com.example.ui.components.formatTimestamp
import java.util.concurrent.TimeUnit

private enum class DateWindow(val label: String, val days: Long?) {
    ALL("All Time", null),
    WEEK("7 Days", 7L),
    MONTH("30 Days", 30L)
}

private data class RegionAnchor(
    val name: String,
    val xFraction: Float,
    val yFraction: Float
)

private val REGION_ANCHORS = listOf(
    RegionAnchor("North America", 0.22f, 0.34f),
    RegionAnchor("South America", 0.31f, 0.72f),
    RegionAnchor("Europe", 0.51f, 0.28f),
    RegionAnchor("Middle East & Africa", 0.56f, 0.58f),
    RegionAnchor("South Asia", 0.69f, 0.50f),
    RegionAnchor("East Asia", 0.80f, 0.38f),
    RegionAnchor("Oceania", 0.84f, 0.76f)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewsMapScreen(
    reportsState: UiState<List<RegionalReport>>,
    onOpenTextAnalyzer: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf<VerdictCategory?>(null) }
    var selectedDateWindow by remember { mutableStateOf(DateWindow.ALL) }
    var selectedRegion by remember { mutableStateOf<String?>(null) }

    val allReports = (reportsState as? UiState.Success)?.data.orEmpty()
    val nowMs = System.currentTimeMillis()
    val filteredReports = remember(allReports, selectedCategory, selectedDateWindow, selectedRegion) {
        allReports.filter { report ->
            val catMatch = selectedCategory == null || report.verdictCategory == selectedCategory
            val regionMatch = selectedRegion == null || report.region.equals(selectedRegion, ignoreCase = true)
            val daysLimit = selectedDateWindow.days
            val dateMatch = daysLimit == null || run {
                val createdMs = report.createdAt ?: nowMs
                (nowMs - createdMs) <= TimeUnit.DAYS.toMillis(daysLimit)
            }
            catMatch && regionMatch && dateMatch
        }
    }

    val countsByRegion = remember(filteredReports) {
        BROAD_REGIONS.associateWith { region ->
            filteredReports.filter { it.region.equals(region, ignoreCase = true) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("News Detection Map") })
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
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Interactive Stylized Regional Map Canvas
                item {
                    RegionalTelemetryMap(
                        countsByRegion = countsByRegion,
                        selectedRegion = selectedRegion,
                        onSelectRegion = { clicked ->
                            selectedRegion = if (selectedRegion == clicked) null else clicked
                        }
                    )
                }

                // Region quick selector chips
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedRegion == null,
                                onClick = { selectedRegion = null },
                                label = { Text("All Regions (${filteredReports.size})") }
                            )
                        }
                        items(BROAD_REGIONS) { region ->
                            val count = countsByRegion[region]?.size ?: 0
                            FilterChip(
                                selected = selectedRegion == region,
                                onClick = { selectedRegion = if (selectedRegion == region) null else region },
                                label = { Text("$region ($count)") }
                            )
                        }
                    }
                }

                // Date & Category Filters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DateWindow.entries.forEach { window ->
                                FilterChip(
                                    selected = selectedDateWindow == window,
                                    onClick = { selectedDateWindow = window },
                                    label = { Text(window.label) }
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text("All Categories") }
                                )
                            }
                            items(VerdictCategory.entries) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                    label = { Text(cat.displayName) }
                                )
                            }
                        }
                    }
                }

                // Legend & Privacy Notice
                item {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Map Legend", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VerdictCategory.entries.forEach { cat ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(cat.accentColor())
                                        )
                                        Text(cat.displayName, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PrivacyTip,
                                    contentDescription = "Privacy protection",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Privacy-First Mapping: Only broad, user-supplied regions are displayed. Precise user coordinates are never collected, stored, or inferred.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Reports List
                when (reportsState) {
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
                    is UiState.Error -> item { ErrorBannerCard(message = reportsState.message) }
                    is UiState.Success -> {
                        if (filteredReports.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Default.Map,
                                    title = "No Regional Reports Match",
                                    subtitle = "Analyze a news item and tap 'Share to Map' to contribute a privacy-safe broad-region report.",
                                    actionLabel = "Analyze News",
                                    onAction = onOpenTextAnalyzer
                                )
                            }
                        } else {
                            items(filteredReports, key = { it.id }) { report ->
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
                                                text = "${report.region} • ${report.credibilityScore}/100",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(report.headline, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = formatTimestamp(report.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun RegionalTelemetryMap(
    countsByRegion: Map<String, List<RegionalReport>>,
    selectedRegion: String?,
    onSelectRegion: (String) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "map_pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0.6f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "marker_pulse"
    )
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val primaryColor = MaterialTheme.colorScheme.primary

    TechCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GLOBAL REGIONAL INTELLIGENCE",
                    style = MaterialTheme.typography.labelMedium,
                    color = primaryColor
                )
                Text(
                    text = selectedRegion ?: "All Regions",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF061224))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { tapOffset ->
                                val nearest = REGION_ANCHORS.minByOrNull { anchor ->
                                    val dx = tapOffset.x - size.width * anchor.xFraction
                                    val dy = tapOffset.y - size.height * anchor.yFraction
                                    dx * dx + dy * dy
                                }
                                if (nearest != null) {
                                    val dx = tapOffset.x - size.width * nearest.xFraction
                                    val dy = tapOffset.y - size.height * nearest.yFraction
                                    if (dx * dx + dy * dy <= 44.dp.toPx() * 44.dp.toPx()) {
                                        onSelectRegion(nearest.name)
                                    }
                                }
                            }
                        }
                ) {
                    // Telemetry grid lines
                    val cols = 8
                    val rows = 5
                    for (c in 1 until cols) {
                        val x = size.width * c / cols
                        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    }
                    for (r in 1 until rows) {
                        val y = size.height * r / rows
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    }

                    // Connecting radar arcs between regions
                    for (i in 0 until REGION_ANCHORS.size - 1) {
                        val a = REGION_ANCHORS[i]
                        val b = REGION_ANCHORS[i + 1]
                        drawLine(
                            color = primaryColor.copy(alpha = 0.14f),
                            start = Offset(size.width * a.xFraction, size.height * a.yFraction),
                            end = Offset(size.width * b.xFraction, size.height * b.yFraction),
                            strokeWidth = 1.5f
                        )
                    }

                    // Regional marker rings
                    REGION_ANCHORS.forEach { anchor ->
                        val items = countsByRegion[anchor.name].orEmpty()
                        val center = Offset(size.width * anchor.xFraction, size.height * anchor.yFraction)
                        val dominantCategory = items
                            .groupingBy { it.verdictCategory }
                            .eachCount()
                            .maxByOrNull { it.value }
                            ?.key
                        val color = dominantCategory?.accentColor() ?: primaryColor.copy(alpha = 0.55f)
                        val isSelected = selectedRegion == anchor.name
                        val baseRadius = (10.dp.toPx() + (items.size.coerceAtMost(8) * 2.dp.toPx()))

                        if (items.isNotEmpty() || isSelected) {
                            drawCircle(
                                color = color.copy(alpha = 0.22f),
                                radius = baseRadius * pulse,
                                center = center
                            )
                        }
                        drawCircle(
                            color = color,
                            radius = if (isSelected) baseRadius * 0.85f else baseRadius * 0.65f,
                            center = center
                        )
                        if (isSelected) {
                            drawCircle(
                                color = Color.White,
                                radius = baseRadius * 1.15f,
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }

                // Tappable region badges overlaid near bottom for exact accessibility & 48dp targets
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tap any glowing marker or filter chip",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF94A8C7)
                    )
                    Text(
                        text = "${countsByRegion.values.sumOf { it.size }} reports",
                        style = MaterialTheme.typography.labelSmall,
                        color = primaryColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    analysesState: UiState<List<NewsAnalysis>>,
    onSelectAnalysis: (NewsAnalysis) -> Unit,
    onToggleSave: (NewsAnalysis) -> Unit,
    onDeleteAnalysis: (String) -> Unit,
    onOpenTextAnalyzer: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<VerdictCategory?>(null) }

    val allAnalyses = (analysesState as? UiState.Success)?.data.orEmpty()
    val filtered = remember(allAnalyses, searchQuery, selectedCategory) {
        allAnalyses.filter { item ->
            val catMatch = selectedCategory == null || item.verdictCategory == selectedCategory
            val q = searchQuery.trim()
            val textMatch = q.isEmpty() ||
                item.title.contains(q, ignoreCase = true) ||
                item.evidenceSummary.contains(q, ignoreCase = true) ||
                item.contentSnippet.contains(q, ignoreCase = true)
            catMatch && textMatch
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Analysis History") }) }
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
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search headlines or claims...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("history_search_input")
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All (${allAnalyses.size})") }
                            )
                        }
                        items(VerdictCategory.entries) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }
                }

                when (analysesState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item { ErrorBannerCard(message = analysesState.message) }
                    is UiState.Success -> {
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Default.History,
                                    title = "No Matching History",
                                    subtitle = "Your analyzed text, URL, and image reports appear here automatically.",
                                    actionLabel = "Run New Analysis",
                                    onAction = onOpenTextAnalyzer
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    AnalysisSummaryCard(
                                        analysis = item,
                                        onClick = { onSelectAnalysis(item) },
                                        onToggleSave = { onToggleSave(item) }
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(
                                            onClick = { onDeleteAnalysis(item.id) },
                                            modifier = Modifier.testTag("delete_analysis_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DeleteOutline,
                                                contentDescription = "Delete report",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedReportsScreen(
    analysesState: UiState<List<NewsAnalysis>>,
    onBack: () -> Unit,
    onSelectAnalysis: (NewsAnalysis) -> Unit,
    onToggleSave: (NewsAnalysis) -> Unit,
    onOpenTextAnalyzer: () -> Unit
) {
    val saved = remember(analysesState) {
        (analysesState as? UiState.Success)?.data?.filter { it.saved }.orEmpty()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved Reports") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("saved_back_button")) {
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
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (analysesState) {
                    is UiState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> item { ErrorBannerCard(message = analysesState.message) }
                    is UiState.Success -> {
                        if (saved.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Default.Bookmark,
                                    title = "No Saved Reports",
                                    subtitle = "Tap the bookmark icon on any verification report to pin it here for fast reference.",
                                    actionLabel = "Analyze News",
                                    onAction = onOpenTextAnalyzer
                                )
                            }
                        } else {
                            items(saved, key = { it.id }) { item ->
                                AnalysisSummaryCard(
                                    analysis = item,
                                    onClick = { onSelectAnalysis(item) },
                                    onToggleSave = { onToggleSave(item) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    messages: List<ChatMessage>,
    streamingReply: String?,
    isSending: Boolean,
    chatError: String?,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit
) {
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    val quickPrompts = listOf(
        "How do I verify a viral screenshot?",
        "What are signs of misleading headlines?",
        "Explain lateral reading steps"
    )

    LaunchedEffect(messages.size, streamingReply) {
        val target = messages.size + (if (streamingReply != null) 1 else 0)
        if (target > 0) {
            listState.animateScrollToItem(target - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("AI Fact-Check Assistant")
                        Text(
                            text = "Powered by Gemini AI • Evidence-Guided",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear conversation")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(message = msg.text, isUser = msg.isUser)
                    }
                    if (streamingReply != null) {
                        item {
                            ChatBubble(
                                message = streamingReply.ifBlank { "Analyzing with Gemini..." },
                                isUser = false,
                                isStreaming = true
                            )
                        }
                    }
                    if (chatError != null) {
                        item { ErrorBannerCard(message = chatError) }
                    }
                }

                // Quick prompts
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(quickPrompts) { prompt ->
                        AssistChip(
                            onClick = { if (!isSending) onSendMessage(prompt) },
                            label = { Text(prompt, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it.take(1500) },
                        placeholder = { Text("Ask about a claim or verification method...") },
                        maxLines = 4,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("assistant_chat_input")
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (input.isNotBlank() && !isSending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .clickable(enabled = input.isNotBlank() && !isSending) {
                                val text = input.trim()
                                input = ""
                                onSendMessage(text)
                            }
                            .testTag("assistant_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = if (input.isNotBlank()) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: String,
    isUser: Boolean,
    isStreaming: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 310.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isUser) {
                    Text(
                        text = if (isStreaming) "GEMINI ASSISTANT • STREAMING" else "GEMINI ASSISTANT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
