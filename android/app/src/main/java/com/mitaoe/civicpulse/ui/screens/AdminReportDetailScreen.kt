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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.mitaoe.civicpulse.ui.theme.WarningAmber
import com.mitaoe.civicpulse.ui.viewmodel.AdminUiState

@Composable
fun AdminReportDetailScreen(
    reportId: String,
    uiState: AdminUiState,
    onLoadReport: (String) -> Unit,
    onUpdateStatus: (reportId: String, newStatus: String) -> Unit,
    onBack: () -> Unit
) {
    LaunchedEffect(reportId) {
        onLoadReport(reportId)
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
            Text("Manage Report", style = MaterialTheme.typography.headlineSmall)
        }

        if (uiState.isLoading) {
            CircularProgressIndicator()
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ID: ${report.id}", fontWeight = FontWeight.SemiBold)
                    Text("Citizen: ${report.reporterName ?: report.userId ?: "Citizen"}")
                    Text("Category: ${report.category}")
                    if (!report.aiSuggestedCategory.isNullOrBlank()) {
                        Text("AI Suggested: ${report.aiSuggestedCategory}")
                    }
                    Text("Description: ${report.description}")
                    Text("Location: ${report.location}")
                    Text("Current Status: ${report.status.replace('_', ' ').uppercase()}")
                }
            }

            Text("Update Status (Admin Only)", style = MaterialTheme.typography.titleMedium)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onUpdateStatus(report.id, "pending") },
                    enabled = !uiState.isUpdating,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
                ) { Text("Pending") }

                Button(
                    onClick = { onUpdateStatus(report.id, "in_progress") },
                    enabled = !uiState.isUpdating,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) { Text("In Progress") }

                Button(
                    onClick = { onUpdateStatus(report.id, "resolved") },
                    enabled = !uiState.isUpdating,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) { Text("Resolved") }
            }

            if (uiState.statusMessage != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(uiState.statusMessage, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
            }
            if (uiState.error != null) {
                Text(uiState.error, color = ErrorRed)
            }
        }
    }
}
