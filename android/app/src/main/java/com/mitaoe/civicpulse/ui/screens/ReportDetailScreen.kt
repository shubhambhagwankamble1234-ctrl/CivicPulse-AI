package com.mitaoe.civicpulse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mitaoe.civicpulse.ui.theme.BackgroundSlate
import com.mitaoe.civicpulse.ui.theme.ErrorRed
import com.mitaoe.civicpulse.ui.theme.PrimaryBlue
import com.mitaoe.civicpulse.ui.theme.SuccessGreen
import com.mitaoe.civicpulse.ui.theme.SurfaceWhite
import com.mitaoe.civicpulse.ui.theme.TextSecondary
import com.mitaoe.civicpulse.ui.viewmodel.ReportUiState

@Composable
fun ReportDetailScreen(
    reportId: String,
    uiState: ReportUiState,
    onLoadDetail: (String) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(reportId) {
        onLoadDetail(reportId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundSlate)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text("Report Details", style = MaterialTheme.typography.headlineSmall)
        }

        if (uiState.isLoadingReports) {
            CircularProgressIndicator(color = PrimaryBlue)
        } else if (uiState.error != null) {
            Text(uiState.error, color = ErrorRed)
        } else if (uiState.selectedReport != null) {
            val report = uiState.selectedReport
            if (!report.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = report.imageUrl,
                    contentDescription = report.category,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Report ID: ${report.id}", fontWeight = FontWeight.SemiBold)
                    Text("Confirmed Category: ${report.category}")
                    if (!report.aiSuggestedCategory.isNullOrBlank()) {
                        Text("AI Suggested Category: ${report.aiSuggestedCategory}")
                    }
                    Text("Description: ${report.description}")
                    Text("Location: ${report.location}")
                    if (report.latitude != null && report.longitude != null) {
                        Text("Coordinates: ${report.latitude}, ${report.longitude}")
                    }
                    Text("Submitted: ${report.createdAt?.take(10) ?: ""}")
                }
            }

            StatusProgressionCard(currentStatus = report.status)
        }
    }
}

@Composable
fun StatusProgressionCard(currentStatus: String) {
    val steps = listOf("pending" to "Pending", "in_progress" to "In Progress", "resolved" to "Resolved")
    val activeIdx = steps.indexOfFirst { it.first == currentStatus }.coerceAtLeast(0)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Resolution Progress", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                steps.forEachIndexed { idx, (_, label) ->
                    val reached = idx <= activeIdx
                    Text(
                        text = "${idx + 1}. $label",
                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                        color = if (reached) SuccessGreen else TextSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Status updates are managed exclusively by authorized municipal administrators.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
