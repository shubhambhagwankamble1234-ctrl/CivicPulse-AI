package com.mitaoe.civicpulse.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mitaoe.civicpulse.ui.screens.AdminDashboardScreen
import com.mitaoe.civicpulse.ui.screens.AdminReportDetailScreen
import com.mitaoe.civicpulse.ui.screens.CitizenHomeScreen
import com.mitaoe.civicpulse.ui.screens.LoginScreen
import com.mitaoe.civicpulse.ui.screens.MyReportsScreen
import com.mitaoe.civicpulse.ui.screens.NewReportScreen
import com.mitaoe.civicpulse.ui.screens.OnboardingScreen
import com.mitaoe.civicpulse.ui.screens.ProfileScreen
import com.mitaoe.civicpulse.ui.screens.RegisterScreen
import com.mitaoe.civicpulse.ui.screens.ReportConfirmationScreen
import com.mitaoe.civicpulse.ui.screens.ReportDetailScreen
import com.mitaoe.civicpulse.ui.screens.SplashScreen
import com.mitaoe.civicpulse.ui.viewmodel.AdminViewModel
import com.mitaoe.civicpulse.ui.viewmodel.AuthViewModel
import com.mitaoe.civicpulse.ui.viewmodel.ReportViewModel

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val REGISTER = "register"
    const val LOGIN = "login"
    const val CITIZEN_HOME = "citizen_home"
    const val MY_REPORTS = "my_reports"
    const val NEW_REPORT = "new_report"
    const val PROFILE = "profile"
    const val CONFIRMATION = "confirmation"
    const val REPORT_DETAIL = "report_detail/{reportId}"
    const val ADMIN_DASHBOARD = "admin_dashboard"
    const val ADMIN_DETAIL = "admin_detail/{reportId}"
}

@Composable
fun CivicPulseNavGraph(
    authViewModel: AuthViewModel,
    reportViewModel: ReportViewModel,
    adminViewModel: AdminViewModel
) {
    val navController = rememberNavController()
    val authState by authViewModel.uiState.collectAsState()
    val reportState by reportViewModel.uiState.collectAsState()
    val adminState by adminViewModel.uiState.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val citizenBottomRoutes = setOf(
        Routes.CITIZEN_HOME,
        Routes.MY_REPORTS,
        Routes.NEW_REPORT,
        Routes.PROFILE
    )

    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(authState.user) {
        val user = authState.user
        if (user != null && currentRoute in setOf(Routes.LOGIN, Routes.REGISTER, Routes.ONBOARDING)) {
            val dest = if (user.role == "admin") Routes.ADMIN_DASHBOARD else Routes.CITIZEN_HOME
            navController.navigate(dest) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (currentRoute in citizenBottomRoutes && authState.user?.role != "admin") {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Routes.CITIZEN_HOME,
                        onClick = { navController.navigate(Routes.CITIZEN_HOME) },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.MY_REPORTS,
                        onClick = { navController.navigate(Routes.MY_REPORTS) },
                        icon = { Icon(Icons.Rounded.Assignment, contentDescription = "My Reports") },
                        label = { Text("My Reports") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.NEW_REPORT,
                        onClick = { navController.navigate(Routes.NEW_REPORT) },
                        icon = { Icon(Icons.Rounded.AddCircleOutline, contentDescription = "New Report") },
                        label = { Text("New Report") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.PROFILE,
                        onClick = { navController.navigate(Routes.PROFILE) },
                        icon = { Icon(Icons.Rounded.Person, contentDescription = "Profile") },
                        label = { Text("Profile") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        authViewModel.checkSession()
                        val user = authState.user
                        val target = when {
                            user?.role == "admin" -> Routes.ADMIN_DASHBOARD
                            user != null -> Routes.CITIZEN_HOME
                            authViewModel.hasSeenOnboarding() -> Routes.LOGIN
                            else -> Routes.ONBOARDING
                        }
                        navController.navigate(target) {
                            popUpTo(Routes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onGetStarted = {
                        authViewModel.markOnboardingSeen()
                        navController.navigate(Routes.REGISTER)
                    },
                    onLogin = {
                        authViewModel.markOnboardingSeen()
                        navController.navigate(Routes.LOGIN)
                    }
                )
            }

            composable(Routes.REGISTER) {
                RegisterScreen(
                    uiState = authState,
                    onRegister = authViewModel::register,
                    onNavigateToLogin = {
                        authViewModel.clearError()
                        navController.navigate(Routes.LOGIN)
                    }
                )
            }

            composable(Routes.LOGIN) {
                LoginScreen(
                    uiState = authState,
                    onLogin = authViewModel::login,
                    onNavigateToRegister = {
                        authViewModel.clearError()
                        navController.navigate(Routes.REGISTER)
                    }
                )
            }

            composable(Routes.CITIZEN_HOME) {
                val user = authState.user
                if (user != null) {
                    CitizenHomeScreen(
                        user = user,
                        uiState = reportState,
                        onRefresh = { reportViewModel.loadMyReports("all") },
                        onNewReportWithCategory = { navController.navigate(Routes.NEW_REPORT) },
                        onOpenMyReports = { navController.navigate(Routes.MY_REPORTS) },
                        onOpenReportDetail = { id -> navController.navigate("report_detail/$id") }
                    )
                }
            }

            composable(Routes.NEW_REPORT) {
                NewReportScreen(
                    initialCategory = null,
                    uiState = reportState,
                    onAnalyzeImage = { uri -> reportViewModel.analyzeImage(context.contentResolver, uri) },
                    onClearAnalysis = reportViewModel::clearAnalysis,
                    onSubmitReport = { uri, cat, aiCat, desc, loc, lat, lng, onSuccess ->
                        reportViewModel.submitReport(
                            contentResolver = context.contentResolver,
                            uri = uri,
                            category = cat,
                            aiSuggestedCategory = aiCat,
                            description = desc,
                            location = loc,
                            latitude = lat,
                            longitude = lng,
                            onSuccess = onSuccess
                        )
                    },
                    onReportCreated = {
                        navController.navigate(Routes.CONFIRMATION)
                    }
                )
            }

            composable(Routes.CONFIRMATION) {
                reportState.submittedReport?.let { created ->
                    ReportConfirmationScreen(
                        report = created,
                        onViewReport = { id ->
                            navController.navigate("report_detail/$id") {
                                popUpTo(Routes.CITIZEN_HOME)
                            }
                        },
                        onBackHome = {
                            navController.navigate(Routes.CITIZEN_HOME) {
                                popUpTo(Routes.CITIZEN_HOME) { inclusive = true }
                            }
                        }
                    )
                }
            }

            composable(Routes.MY_REPORTS) {
                MyReportsScreen(
                    uiState = reportState,
                    onSelectFilter = { filter -> reportViewModel.loadMyReports(filter) },
                    onOpenReport = { id -> navController.navigate("report_detail/$id") }
                )
            }

            composable(
                route = Routes.REPORT_DETAIL,
                arguments = listOf(navArgument("reportId") { type = NavType.StringType })
            ) { entry ->
                val reportId = entry.arguments?.getString("reportId") ?: return@composable
                ReportDetailScreen(
                    reportId = reportId,
                    uiState = reportState,
                    onLoadDetail = reportViewModel::loadReportDetail,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.PROFILE) {
                authState.user?.let { user ->
                    ProfileScreen(
                        user = user,
                        onLogout = {
                            authViewModel.logout()
                            navController.navigate(Routes.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
            }

            composable(Routes.ADMIN_DASHBOARD) {
                AdminDashboardScreen(
                    uiState = adminState,
                    onLoadReports = adminViewModel::loadAdminReports,
                    onOpenReport = { id -> navController.navigate("admin_detail/$id") },
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate(Routes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            composable(
                route = Routes.ADMIN_DETAIL,
                arguments = listOf(navArgument("reportId") { type = NavType.StringType })
            ) { entry ->
                val reportId = entry.arguments?.getString("reportId") ?: return@composable
                AdminReportDetailScreen(
                    reportId = reportId,
                    uiState = adminState,
                    onLoadReport = adminViewModel::selectReport,
                    onUpdateStatus = adminViewModel::updateStatus,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
