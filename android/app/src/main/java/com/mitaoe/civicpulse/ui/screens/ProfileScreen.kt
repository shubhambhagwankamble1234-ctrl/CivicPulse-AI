package com.mitaoe.civicpulse.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mitaoe.civicpulse.data.model.UserDto
import com.mitaoe.civicpulse.ui.theme.BackgroundSlate
import com.mitaoe.civicpulse.ui.theme.ErrorRed
import com.mitaoe.civicpulse.ui.theme.SurfaceWhite

@Composable
fun ProfileScreen(
    user: UserDto,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundSlate)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineSmall)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Text("Full Name: ${user.name ?: "Not available"}", style = MaterialTheme.typography.titleMedium)
                Text("Email: ${user.email ?: "Not available"}", style = MaterialTheme.typography.bodyLarge)
                Text("Role: ${user.role?.replaceFirstChar { it.uppercase() } ?: "Not available"}", style = MaterialTheme.typography.bodyMedium)
                Text("Account ID: ${user.id ?: "Not available"}", style = MaterialTheme.typography.bodyMedium)

            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onLogout,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ErrorRed)
        ) {
            Text("Logout")
        }
    }
}
