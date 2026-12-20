package com.mitaoe.civicpulse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mitaoe.civicpulse.data.model.ReportDto
import com.mitaoe.civicpulse.data.model.UserDto
import com.mitaoe.civicpulse.ui.theme.BackgroundSlate
import com.mitaoe.civicpulse.ui.theme.BorderSubtle
import com.mitaoe.civicpulse.ui.theme.DarkNavy
import com.mitaoe.civicpulse.ui.theme.PrimaryBlue
import com.mitaoe.civicpulse.ui.theme.SuccessGreen
import com.mitaoe.civicpulse.ui.theme.SurfaceWhite
import com.mitaoe.civicpulse.ui.theme.TextSecondary
import com.mitaoe.civicpulse.ui.theme.WarningAmber
import com.mitaoe.civicpulse.ui.viewmodel.ReportUiState

@Composable
fun CitizenHomeScreen(
    user: UserDto,
    uiState: ReportUiState,
    onRefresh: () -> Unit,
    onNewReportWithCategory: (String?) -> Unit,
    onOpenMyReports: () -> Unit,
    onOpenReportDetail: (String) -> Unit
) {
    LaunchedEffect(Unit) {
        onRefresh()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundSlate)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PrimaryBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "CivicPulse AI",
                        style = MaterialTheme.typography.labelLarge,
                        color = SurfaceWhite.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Welcome, ${user.name}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SurfaceWhite
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Snap a photo to let AI detect potholes, road damage, or garbage.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SurfaceWhite.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onNewReportWithCategory(null) },
                        colors = ButtonDefaults.buttonColors(containerColor = SurfaceWhite),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = PrimaryBlue)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text("Report a New Issue", color = PrimaryBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatBox("Total", uiState.summary.total.toString(), DarkNavy, Modifier.weight(1f))
                SummaryStatBox("Pending", uiState.summary.pending.toString(), WarningAmber, Modifier.weight(1f))
                SummaryStatBox("Resolved", uiState.summary.resolved.toString(), SuccessGreen, Modifier.weight(1f))
            }
        }

        item {
            Text("Quick Category Shortcuts", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CategoryShortcutCard("Pothole", Icons.Rounded.WarningAmber, Modifier.weight(1f)) {
                    onNewReportWithCategory("Pothole")
                }
                CategoryShortcutCard("Road Damage", Icons.Rounded.Construction, Modifier.weight(1f)) {
                    onNewReportWithCategory("Road Damage")
                }
                CategoryShortcutCard("Garbage", Icons.Rounded.DeleteOutline, Modifier.weight(1f)) {
                    onNewReportWithCategory("Garbage")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Reports", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = onOpenMyReports) {
                    Text("View All")
                }
            }
        }

        if (uiState.isLoadingReports) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = PrimaryBlue)
                }
            }
        } else if (uiState.reports.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No reports submitted yet. Tap 'Report a New Issue' above to file your first civic complaint.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(uiState.reports.take(5), key = { it.id }) { report ->
                CompactReportRow(report = report, onClick = { onOpenReportDetail(report.id) })
            }
        }
    }
}

@Composable
fun SummaryStatBox(label: String, value: String, accent: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun CategoryShortcutCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = PrimaryBlue)
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun CompactReportRow(report: ReportDto, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(report.category, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = report.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelLarge,
                    color = when (report.status) {
                        "resolved" -> SuccessGreen
                        "in_progress" -> PrimaryBlue
                        else -> WarningAmber
                    }
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(report.description, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${report.location} · ${report.createdAt?.take(10) ?: ""}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
