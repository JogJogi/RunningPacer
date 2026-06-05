package com.stridesync.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stridesync.data.db.RunSession
import com.stridesync.data.preferences.UserPrefs
import com.stridesync.engine.CadenceCalculator
import com.stridesync.model.BeatMode
import com.stridesync.model.BeatStyle
import com.stridesync.model.formatDistance
import com.stridesync.model.formatDuration
import com.stridesync.model.formatPace
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    prefs: UserPrefs,
    recentSessions: List<RunSession>,
    onStartRun: () -> Unit,
    onNavigateSettings: () -> Unit,
    onBeatModeChange: (BeatMode) -> Unit,
    onBeatStyleChange: (BeatStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewCadence = CadenceCalculator.targetCadence(prefs.targetPaceSecPerKm, prefs.strideLengthM)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("StrideSync", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)) },
                actions = {
                    IconButton(onClick = onNavigateSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(Modifier.height(8.dp)) }

            // Pace display
            item {
                PaceInputCard(prefs = prefs)
            }

            // Preview cadence
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Target cadence", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "%.0f SPM".format(previewCadence),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }

            // Beat mode selector
            item {
                BeatModeSelector(
                    current   = prefs.beatMode,
                    onChange  = onBeatModeChange
                )
            }

            // Beat style selector
            item {
                BeatStyleSelector(
                    current  = prefs.beatStyle,
                    onChange = onBeatStyleChange
                )
            }

            // Start button
            item {
                Button(
                    onClick  = onStartRun,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape    = MaterialTheme.shapes.extraLarge
                ) {
                    Text("START RUN", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                }
            }

            // Recent sessions
            if (recentSessions.isNotEmpty()) {
                item {
                    Text(
                        "Recent Sessions",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                items(recentSessions) { session ->
                    SessionMiniCard(session = session)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PaceInputCard(prefs: UserPrefs) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Target Pace", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f))
            Spacer(Modifier.height(4.dp))
            Text(
                text  = formatPace(prefs.targetPaceSecPerKm),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color      = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
            Text("min/km", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.6f))
            Spacer(Modifier.height(8.dp))
            Text(
                "%.1f km/h".format(3600f / prefs.targetPaceSecPerKm),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(4.dp))
            Text("Adjust in Settings", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.4f))
        }
    }
}

@Composable
private fun BeatModeSelector(current: BeatMode, onChange: (BeatMode) -> Unit) {
    Column {
        Text("Beat Mode", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BeatMode.values().forEach { mode ->
                val selected = mode == current
                FilterChip(
                    selected = selected,
                    onClick  = { onChange(mode) },
                    label    = { Text(mode.name) }
                )
            }
        }
        if (current == BeatMode.ADAPTIVE) {
            Text(
                "Beat speeds up/slows down based on GPS deviation",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun BeatStyleSelector(current: BeatStyle, onChange: (BeatStyle) -> Unit) {
    Column {
        Text("Beat Style", style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BeatStyle.values().forEach { style ->
                FilterChip(
                    selected = style == current,
                    onClick  = { onChange(style) },
                    label    = { Text(style.name.lowercase().replaceFirstChar { it.uppercase() }) }
                )
            }
        }
    }
}

@Composable
private fun SessionMiniCard(session: RunSession) {
    val dateStr = remember(session.startTimestamp) {
        SimpleDateFormat("EEE dd MMM · HH:mm", Locale.getDefault())
            .format(Date(session.startTimestamp))
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(dateStr, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Text(
                    "${formatPace(session.avgPaceSecPerKm)} min/km",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatDistance(session.distanceMeters),
                    style = MaterialTheme.typography.bodyMedium)
                Text(formatDuration(session.durationSeconds),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        }
    }
}
