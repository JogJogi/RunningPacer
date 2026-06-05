package com.stridesync

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.stridesync.data.db.RunSession
import com.stridesync.model.SessionStatus
import com.stridesync.ui.screens.*
import com.stridesync.viewmodel.RunSessionViewModel
import com.stridesync.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

sealed class Screen(val route: String) {
    object Home    : Screen("home")
    object Running : Screen("running")
    object Summary : Screen("summary")
    object Settings: Screen("settings")
}

@Composable
fun StrideSyncNav(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val runVm: RunSessionViewModel = viewModel()
    val settingsVm: SettingsViewModel = viewModel()

    val sessionState  by runVm.sessionState.collectAsState()
    val userPrefs     by runVm.userPrefs.collectAsState()
    val recentSessions by runVm.recentSessions.collectAsState()

    var summarySession by remember { mutableStateOf<RunSession?>(null) }
    val scope = rememberCoroutineScope()

    // Navigate to Running when session starts
    LaunchedEffect(sessionState.status) {
        when (sessionState.status) {
            SessionStatus.RUNNING, SessionStatus.PAUSED -> {
                if (navController.currentDestination?.route != Screen.Running.route) {
                    navController.navigate(Screen.Running.route) {
                        launchSingleTop = true
                    }
                }
            }
            else -> {}
        }
    }

    // Navigate to Summary when session completes
    LaunchedEffect(sessionState.completedSessionId) {
        val id = sessionState.completedSessionId ?: return@LaunchedEffect
        scope.launch {
            summarySession = runVm.getSession(id)
            runVm.clearCompletedSession()
            navController.navigate(Screen.Summary.route) {
                popUpTo(Screen.Running.route) { inclusive = true }
            }
        }
    }

    NavHost(navController = navController, startDestination = Screen.Home.route) {

        composable(Screen.Home.route) {
            HomeScreen(
                prefs          = userPrefs,
                recentSessions = recentSessions,
                onStartRun     = {
                    runVm.startRun(userPrefs)
                },
                onNavigateSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onBeatModeChange = { mode ->
                    settingsVm.setBeatMode(mode)
                },
                onBeatStyleChange = { style ->
                    settingsVm.setBeatStyle(style)
                }
            )
        }

        composable(Screen.Running.route) {
            RunningScreen(
                state    = sessionState,
                onPause  = { runVm.pauseRun() },
                onResume = { runVm.resumeRun() },
                onStop   = { runVm.stopRun() }
            )
        }

        composable(Screen.Summary.route) {
            SessionSummaryScreen(
                session = summarySession,
                onBack  = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Settings.route) {
            val settingsPrefs by settingsVm.userPrefs.collectAsState()
            SettingsScreen(
                prefs               = settingsPrefs,
                onBack              = { navController.popBackStack() },
                onTargetPaceChange  = { settingsVm.setTargetPace(it) },
                onStrideLengthChange= { settingsVm.setStrideLength(it) },
                onVolumeChange      = { settingsVm.setVolumeEnabled(it) },
                onHapticChange      = { settingsVm.setHapticEnabled(it) },
                onSensitivityChange = { settingsVm.setAdaptiveSensitivity(it) },
                onToleranceChange   = { settingsVm.setTolerancePct(it) },
                onVoiceAlertsChange = { settingsVm.setVoiceAlerts(it) },
                onGpsRateChange     = { settingsVm.setGpsUpdateRate(it) },
                onDarkModeChange    = { onDarkThemeChange(it); settingsVm.setDarkMode(it) }
            )
        }
    }
}
