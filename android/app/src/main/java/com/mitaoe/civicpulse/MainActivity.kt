package com.mitaoe.civicpulse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mitaoe.civicpulse.data.local.TokenManager
import com.mitaoe.civicpulse.data.remote.RetrofitClient
import com.mitaoe.civicpulse.data.repository.CivicPulseRepository
import com.mitaoe.civicpulse.ui.navigation.CivicPulseNavGraph
import com.mitaoe.civicpulse.ui.theme.CivicPulseTheme
import com.mitaoe.civicpulse.ui.viewmodel.AdminViewModel
import com.mitaoe.civicpulse.ui.viewmodel.AuthViewModel
import com.mitaoe.civicpulse.ui.viewmodel.ReportViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val tokenManager = TokenManager(applicationContext)
        val api = RetrofitClient.create(tokenManager)
        val repository = CivicPulseRepository(api, tokenManager)

        val authViewModel = AuthViewModel(repository, tokenManager)
        val reportViewModel = ReportViewModel(repository)
        val adminViewModel = AdminViewModel(repository)

        setContent {
            CivicPulseTheme {
                CivicPulseNavGraph(
                    authViewModel = authViewModel,
                    reportViewModel = reportViewModel,
                    adminViewModel = adminViewModel
                )
            }
        }
    }
}
