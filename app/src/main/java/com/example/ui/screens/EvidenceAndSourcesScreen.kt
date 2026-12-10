package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.NewsAnalysis
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TechCard
import com.example.ui.theme.VerdictLikelyFalse
import com.example.ui.theme.VerdictVerified

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvidenceAndSourcesScreen(
    analysis: NewsAnalysis?,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Evidence & Sources") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("evidence_back_button")) {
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
                EmptyStateCard(
                    icon = Icons.Default.Link,
                    title = "No Analysis Selected",
                    subtitle = "Select an analysis from History or run a new check to inspect evidence and sources.",
                    actionLabel = "Go Back",
                    onAction = onBack,
                    modifier = Modifier.padding(16.dp)
                )
                return@Box
            }

            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                TechCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(analysis.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Only verified or explicitly referenced sources are listed. Fake News Detector never fabricates citations or URLs.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Normalized Sources from Supabase news_sources
                Text("Referenced Sources (${analysis.sources.size})", style = MaterialTheme.typography.titleMedium)
                if (analysis.sources.isEmpty() && analysis.supportingSources.isEmpty() && analysis.contradictingSources.isEmpty()) {
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No independent external source URLs were verified for this item. Consult primary reporting before sharing.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    analysis.sources.forEach { src ->
                        TechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (src.stance == "CONTRADICTING") Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                                        contentDescription = src.stance,
                                        tint = if (src.stance == "CONTRADICTING") VerdictLikelyFalse else VerdictVerified
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(src.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = buildString {
                                                append(src.stance)
                                                if (!src.publishedAt.isNullOrBlank()) append(" • Published: ${src.publishedAt}")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!src.url.isNullOrBlank() && (src.url.startsWith("https://") || src.url.startsWith("http://"))) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url)))
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null)
                                        Spacer(Modifier.height(0.dp))
                                        Text("Open Source URL")
                                    }
                                }
                            }
                        }
                    }
                }

                // Evidence Records from Supabase evidence_records
                if (analysis.evidenceRecords.isNotEmpty()) {
                    Text("Evidence Records (${analysis.evidenceRecords.size})", style = MaterialTheme.typography.titleMedium)
                    analysis.evidenceRecords.forEach { ev ->
                        TechCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = ev.evidenceType,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(ev.summary, style = MaterialTheme.typography.bodyMedium)
                                if (!ev.publishedAt.isNullOrBlank()) {
                                    Text(
                                        text = "Date: ${ev.publishedAt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Extracted Claims
                if (analysis.extractedClaims.isNotEmpty()) {
                    Text("Extracted Factual Claims", style = MaterialTheme.typography.titleMedium)
                    TechCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            analysis.extractedClaims.forEachIndexed { idx, claim ->
                                Text("${idx + 1}. $claim", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
