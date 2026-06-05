package com.stridesync.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stridesync.data.preferences.UserPrefs
import com.stridesync.model.formatPace
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    onBack: () -> Unit,
    onTargetPaceChange: (Float) -> Unit,
    onStrideLengthChange: (Float) -> Unit,
    onVolumeChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onToleranceChange: (Float) -> Unit,
    onVoiceAlertsChange: (Boolean) -> Unit,
    onGpsRateChange: (Long) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Target Pace ──────────────────────────────────────────────────
            SettingsSection("Target Pace") {
                val paceMin = 240f  // 4:00 min/km
                val paceMax = 600f  // 10:00 min/km
                val sliderPos = (prefs.targetPaceSecPerKm - paceMin) / (paceMax - paceMin)

                Text(
                    "${formatPace(prefs.targetPaceSecPerKm)} min/km  ·  %.1f km/h".format(3600f / prefs.targetPaceSecPerKm),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Slider(
                    value = sliderPos.coerceIn(0f, 1f),
                    onValueChange = { pos ->
                        val pace = (paceMin + pos * (paceMax - paceMin)).roundToInt().toFloat()
                        onTargetPaceChange(pace)
                    }
                )
            }

            // ── Stride length ────────────────────────────────────────────────
            SettingsSection("Stride Length") {
                Text(
                    "%.2f m".format(prefs.strideLengthM),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Slider(
                    value = prefs.strideLengthM,
                    onValueChange = onStrideLengthChange,
                    valueRange = 0.6f..1.4f,
                    steps = 79
                )
                Text("Default: 0.95 m", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }

            // ── Adaptive sensitivity ─────────────────────────────────────────
            SettingsSection("Adaptive Beat Sensitivity") {
                Text(
                    "%.1f".format(prefs.adaptiveSensitivity),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                Slider(
                    value = prefs.adaptiveSensitivity,
                    onValueChange = onSensitivityChange,
                    valueRange = 0.1f..1.0f
                )
                Text("Higher = beat reacts more strongly to pace deviation",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }

            // ── Tolerance zone ───────────────────────────────────────────────
            SettingsSection("Pace Zone Tolerance") {
                val toleranceOptions = listOf(0.03f to "3%", 0.05f to "5%", 0.10f to "10%")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    toleranceOptions.forEach { (value, label) ->
                        FilterChip(
                            selected = prefs.tolerancePct == value,
                            onClick  = { onToleranceChange(value) },
                            label    = { Text(label) }
                        )
                    }
                }
            }

            // ── GPS Update Rate ──────────────────────────────────────────────
            SettingsSection("GPS Update Rate") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1000L to "Normal (1s)", 500L to "Precise (500ms)").forEach { (rateMs, label) ->
                        FilterChip(
                            selected = prefs.gpsUpdateRateMs == rateMs,
                            onClick  = { onGpsRateChange(rateMs) },
                            label    = { Text(label) }
                        )
                    }
                }
            }

            // ── Audio / Haptic toggles ────────────────────────────────────────
            SettingsSection("Feedback") {
                SettingsToggle("Audio Beat", prefs.volumeEnabled, onVolumeChange)
                SettingsToggle("Haptic Vibration", prefs.hapticEnabled, onHapticChange)
                SettingsToggle("Voice Alerts", prefs.voiceAlertsEnabled, onVoiceAlertsChange)
            }

            // ── Appearance ────────────────────────────────────────────────────
            SettingsSection("Appearance") {
                SettingsToggle("Dark Mode", prefs.isDarkMode, onDarkModeChange)
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp), content = content)
        }
    }
}

@Composable
private fun SettingsToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
