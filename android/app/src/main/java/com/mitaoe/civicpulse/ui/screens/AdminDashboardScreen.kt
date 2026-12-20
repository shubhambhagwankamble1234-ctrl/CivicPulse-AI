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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mitaoe.civicpulse.ui.theme.BackgroundSlate
import com.mitaoe.civicpulse.ui.theme.DarkNavy
import com.mitaoe.civicpulse.ui.theme.ErrorRed
import com.mitaoe.civicpulse.ui.theme.PrimaryBlue
import com.mitaoe.civicpulse.ui.theme.SuccessGreen
import com.mitaoe.civicpulse.ui.theme.WarningAmber
import com.mitaoe.civicpulse.ui.viewmodel.AdminUiState

@Composable
fun AdminDashboardScreen(
    uiState: AdminUiState,
    onLoadReports: (search: String, status: String, category: String) -> Unit,
    onOpenReport: (String) -> Unit,
    onLogout: () -> Unit
) {
    LaunchedEffect(Unit) {
        onLoadReports(uiState.searchQuery, uiState.statusFilter, uiState.categoryFilter)
    }

    val statuses = listOf("all" to "All", "pending" to "Pending", "in_progress" to "In Progress", "resolved" to "Resolved")
    val categories = listOf("all" to "All Categories", "Pothole" to "Pothole", "Road Damage" to "Road Damage", "Garbage" to "Garbage")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundSlate)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Admin Command Center", style = MaterialTheme.typography.headlineSmall)
            IconButton(onClick = onLogout) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Logout")
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SummaryStatBox("Total", uiState.summary.total.toString(), DarkNavy, Modifier.weight(1f))
            SummaryStatBox("Pending", uiState.summary.pending.toString(), WarningAmber, Modifier.weight(1f))
            SummaryStatBox("In Prog.", uiState.summary.inProgress.toString(), PrimaryBlue, Modifier.weight(1f))
            SummaryStatBox("Resolved", uiState.summary.resolved.toString(), SuccessGreen, Modifier.weight(1f))
        }

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = { onLoadReports(it, uiState.statusFilter, uiState.categoryFilter) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            placeholder = { Text("Search by ID, location, or description") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            statuses.forEach { (key, label) ->
                FilterChip(
                    selected = uiState.statusFilter == key,
                    onClick = { onLoadReports(uiState.searchQuery, key, uiState.categoryFilter) },
                    label = { Text(label) }
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { (key, label) ->
                FilterChip(
                    selected = uiState.categoryFilter == key,
                    onClick = { onLoadReports(uiState.searchQuery, uiState.statusFilter, key) },
                    label = { Text(label) }
                )
            }
        }

        if (uiState.error != null) {
            Text(uiState.error, color = ErrorRed)
        }

        if (uiState.isLoading) {
            Spacer(modifier = Modifier.height(16.dp))
            CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(uiState.reports, key = { it.id }) { report ->
                    CompactReportRow(report = report, onClick = { onOpenReport(report.id) })
                }
            }
        }
    }
}
