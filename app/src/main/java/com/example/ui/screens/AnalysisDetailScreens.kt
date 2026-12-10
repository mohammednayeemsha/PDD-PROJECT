package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ml.MlLinguisticSignal
import com.example.model.FeedbackCategory
import com.example.model.NewsAnalysis
import com.example.ui.components.CredibilityGauge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeedbackDialog
import com.example.ui.components.ShareToMapDialog
import com.example.ui.components.TechCard
import com.example.ui.components.VerdictBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.VerdictLikelyFalse
import com.example.ui.theme.VerdictMisleading
import com.example.ui.theme.VerdictVerified

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisResultScreen(
    analysis: NewsAnalysis?,
    showMlBreakdown: Boolean,
    defaultRegion: String,
    onBack: () -> Unit,
    onOpenExplanation: () -> Unit,
    onOpenEvidenceSources: () -> Unit = {},
    onToggleSave: (NewsAnalysis) -> Unit,
    onShareToMap: (NewsAnalysis, String) -> Unit,
    onSubmitFeedback: (String?, Int, FeedbackCategory, String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var showShareDialog by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Analysis Results") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("results_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (analysis != null) {
                        IconButton(
                            onClick = { onToggleSave(analysis) },
                            modifier = Modifier.testTag("results_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (analysis.saved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (analysis.saved) "Saved" else "Save report",
                                tint = if (analysis.saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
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
            if (analysis == null) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .padding(16.dp)
                ) {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Filled.FactCheck,
                        title = "No Report Selected",
                        subtitle = "Run an analysis or choose a report from History to inspect its full credibility breakdown.",
                        actionLabel = "Go Back",
                        onAction = onBack
                    )
                }
                return@Box
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Score & Verdict Card
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VerdictBadge(category = analysis.verdictCategory)
                        CredibilityGauge(
                            score = analysis.credibilityScore.toInt(),
                            category = analysis.verdictCategory
                        )
                        Text(
                            text = analysis.title,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = analysis.confidence.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatTimestamp(analysis.createdAt),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!analysis.sourceUrl.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = "Source URL",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = analysis.sourceUrl,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenExplanation,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_explanation_button")
                    ) {
                        Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Explanation")
                    }
                    OutlinedButton(
                        onClick = onOpenEvidenceSources,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_evidence_sources_button")
                    ) {
                        Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Evidence")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showShareDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_to_map_button")
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (analysis.sharedToMap) "Shared to Map" else "Share to Map")
                    }
                    OutlinedButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine("Fake News Detector Report: ${analysis.title}")
                                appendLine("Assessment: ${analysis.verdictCategory.displayName} (${analysis.credibilityScore}/100, ${analysis.confidence.displayName})")
                                appendLine("Summary: ${analysis.evidenceSummary}")
                                appendLine("Limitations: ${analysis.uncertaintyExplanation}")
                            }
                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(android.content.Intent.EXTRA_SUBJECT, analysis.title)
                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(android.content.Intent.createChooser(intent, "Share Verification Report"))
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_report_button")
                    ) {
                        Text("Share Report")
                    }
                }

                // Evidence Summary
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Evidence Summary",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = analysis.evidenceSummary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                // Separate ML Linguistic Signal Card (Distinct from Fact Verification)
                if (showMlBreakdown) {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "ML LINGUISTIC SIGNAL (SEPARATE FROM FACTUAL PROOF)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = analysis.mlSignalLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${analysis.mlSignalScore}/100",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Model predictions evaluate writing patterns only and never prove a claim true or false on their own.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Structured Breakdown Lists
                BulletSectionCard(
                    title = "Extracted Claims",
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                    accent = MaterialTheme.colorScheme.primary,
                    items = analysis.extractedClaims,
                    emptyText = "No discrete factual claims were extracted."
                )

                BulletSectionCard(
                    title = "Suspicious or Loaded Language",
                    icon = Icons.Default.ReportProblem,
                    accent = VerdictMisleading,
                    items = analysis.suspiciousPhrases,
                    emptyText = "No strongly manipulative or sensationalist phrases detected."
                )

                BulletSectionCard(
                    title = "Missing Context",
                    icon = Icons.Default.GppMaybe,
                    accent = VerdictMisleading,
                    items = analysis.missingContext,
                    emptyText = "No major missing context flags noted."
                )

                BulletSectionCard(
                    title = "Supporting Reference Sources",
                    icon = Icons.Default.CheckCircle,
                    accent = VerdictVerified,
                    items = analysis.supportingSources,
                    emptyText = "No independently verified supporting sources listed. Cross-check primary institutions directly."
                )

                BulletSectionCard(
                    title = "Contradicting Reference Sources",
                    icon = Icons.Default.ErrorOutline,
                    accent = VerdictLikelyFalse,
                    items = analysis.contradictingSources,
                    emptyText = "No specific contradicting reference sources listed."
                )

                // Uncertainty Notice
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Explanation of Uncertainty", style = MaterialTheme.typography.titleSmall)
                        }
                        Text(
                            text = analysis.uncertaintyExplanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showFeedbackDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_feedback_dialog_button")
                ) {
                    Icon(Icons.Default.Feedback, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Rate & Submit Feedback on This Analysis")
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }

    if (showShareDialog && analysis != null) {
        ShareToMapDialog(
            initialRegion = analysis.region ?: defaultRegion,
            onDismiss = { showShareDialog = false },
            onConfirm = { region ->
                showShareDialog = false
                onShareToMap(analysis, region)
            }
        )
    }

    if (showFeedbackDialog && analysis != null) {
        FeedbackDialog(
            onDismiss = { showFeedbackDialog = false },
            onSubmit = { rating, cat, comment ->
                showFeedbackDialog = false
                onSubmitFeedback(analysis.id.takeIf { it.isNotBlank() }, rating, cat, comment)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CredibilityExplanationScreen(
    analysis: NewsAnalysis?,
    mlSignal: MlLinguisticSignal?,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Credibility Explanation") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("explanation_back_button")) {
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
            if (analysis == null) {
                Column(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.Psychology,
                        title = "No Explanation Loaded",
                        subtitle = "Select an analysis result first.",
                        actionLabel = "Back",
                        onAction = onBack
                    )
                }
                return@Box
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerdictBadge(category = analysis.verdictCategory)
                            Text(
                                text = "Score ${analysis.credibilityScore}/100",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(analysis.title, style = MaterialTheme.typography.titleMedium)
                    }
                }

                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Step-by-Step Evidence Reasoning",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = analysis.reasoning,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Uncertainty & Epistemic Boundaries",
                            style = MaterialTheme.typography.titleMedium,
                            color = VerdictMisleading
                        )
                        Text(
                            text = analysis.uncertaintyExplanation,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        HorizontalDivider()
                        Text(
                            text = "Policy: Fake News Detector never declares content false solely from an ML or AI score, and never fabricates citations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (mlSignal != null) {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "NLP Preprocessing & Linguistic Telemetry",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = mlSignal.modelStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text("Tokens: ${mlSignal.tokenCount}", style = MaterialTheme.typography.labelMedium)
                                Text("Post-Stopword: ${mlSignal.filteredTokenCount}", style = MaterialTheme.typography.labelMedium)
                                Text("Signal: ${mlSignal.score}/100", style = MaterialTheme.typography.labelMedium)
                            }
                            HorizontalDivider()
                            mlSignal.detectedSignals.forEach { cue ->
                                Text(
                                    text = "• $cue",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Recommended Lateral Reading Checklist", style = MaterialTheme.typography.titleMedium)
                        val steps = listOf(
                            "1. Check if independent primary newsrooms or official agencies report the same core facts.",
                            "2. Verify the original publication date and geographic context to rule out recycled stories.",
                            "3. Inspect primary documents, court filings, or peer-reviewed studies cited in the claim.",
                            "4. Separate emotional headlines from verifiable quantitative statements."
                        )
                        steps.forEach { step ->
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun BulletSectionCard(
    title: String,
    icon: ImageVector,
    accent: Color,
    items: List<String>,
    emptyText: String
) {
    TechCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            if (items.isEmpty()) {
                Text(
                    text = emptyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.forEach { entry ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("•", color = accent, fontWeight = FontWeight.Bold)
                        Text(
                            text = entry,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
