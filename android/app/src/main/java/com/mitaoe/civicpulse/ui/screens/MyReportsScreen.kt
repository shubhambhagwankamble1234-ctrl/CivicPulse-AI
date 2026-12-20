package com.mitaoe.civicpulse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mitaoe.civicpulse.data.model.ReportDto
import com.mitaoe.civicpulse.ui.theme.BackgroundSlate
import com.mitaoe.civicpulse.ui.theme.BorderSubtle
import com.mitaoe.civicpulse.ui.theme.ErrorRed
import com.mitaoe.civicpulse.ui.theme.PrimaryBlue
import com.mitaoe.civicpulse.ui.theme.SuccessGreen
import com.mitaoe.civicpulse.ui.theme.SurfaceWhite
import com.mitaoe.civicpulse.ui.theme.WarningAmber
import com.mitaoe.civicpulse.ui.viewmodel.ReportUiState

@Composable
fun MyReportsScreen(
    uiState: ReportUiState,
    onSelectFilter: (String) -> Unit,
    onOpenReport: (String) -> Unit
) {
    LaunchedEffect(Unit) {
        onSelectFilter(uiState.selectedStatusFilter)
    }

    val filters = listOf(
        "all" to "All",
        "pending" to "Pending",
        "in_progress" to "In Progress",
        "resolved" to "Resolved"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundSlate)
            .padding(16.dp)
    ) {
        Text("My Reports", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (key, label) ->
                FilterChip(
                    selected = uiState.selectedStatusFilter == key,
                    onClick = { onSelectFilter(key) },
                    label = { Text(label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (uiState.error != null) {
            Text(uiState.error, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (uiState.isLoadingReports) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(color = PrimaryBlue)
            }
        } else if (uiState.reports.isEmpty()) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No reports match this status filter.",
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(uiState.reports, key = { it.id }) { report ->
                    CitizenReportCard(report = report, onClick = { onOpenReport(report.id) })
                }
            }
        }
    }
}

@Composable
private fun CitizenReportCard(report: ReportDto, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!report.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = report.imageUrl,
                    contentDescription = report.category,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${report.id} · ${report.category}", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = report.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                    color = when (report.status) {
                        "resolved" -> SuccessGreen
                        "in_progress" -> PrimaryBlue
                        else -> WarningAmber
                    },
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Text(report.description, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            Text(
                text = "${report.location} · ${report.createdAt?.take(10) ?: ""}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
