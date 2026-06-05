package com.stridesync

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.stridesync.ui.theme.StrideSyncTheme
import com.stridesync.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalPermissionsApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settingsVm: SettingsViewModel = viewModel()
            val prefs by settingsVm.userPrefs.collectAsStateWithLifecycle()
            var darkTheme by remember { mutableStateOf(prefs.isDarkMode) }

            LaunchedEffect(prefs.isDarkMode) { darkTheme = prefs.isDarkMode }

            StrideSyncTheme(darkTheme = darkTheme) {
                // Request required permissions before showing app
                val permissions = buildList {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        add(Manifest.permission.ACTIVITY_RECOGNITION)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                val permState = rememberMultiplePermissionsState(permissions)

                LaunchedEffect(Unit) {
                    if (!permState.allPermissionsGranted) {
                        permState.launchMultiplePermissionRequest()
                    }
                }

                StrideSyncNav(
                    darkTheme       = darkTheme,
                    onDarkThemeChange = { darkTheme = it }
                )
            }
        }
    }
}
