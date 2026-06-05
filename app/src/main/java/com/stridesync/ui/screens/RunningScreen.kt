package com.stridesync.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stridesync.model.*
import com.stridesync.ui.components.BeatVisualizer
import com.stridesync.ui.components.CadenceDisplay
import com.stridesync.ui.components.PaceGauge
import com.stridesync.ui.components.StatCard
import com.stridesync.ui.theme.PrimaryGreen
import com.stridesync.ui.theme.PrimaryOrange
import com.stridesync.ui.theme.PrimaryRed

@Composable
fun RunningScreen(
    state: RunSessionState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val zoneColor = when (state.paceZone) {
        PaceZone.ON_TARGET    -> PrimaryGreen
        PaceZone.SLIGHTLY_OFF -> PrimaryOrange
        PaceZone.WAY_OFF      -> PrimaryRed
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: status + timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(
                                if (state.isRunning) zoneColor else Color.Gray,
                                shape = MaterialTheme.shapes.small
                            )
                    )
                    Text(
                        if (state.isRunning) "LIVE" else if (state.isPaused) "PAUSED" else "STOPPED",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (state.isRunning) zoneColor else Color.Gray
                    )
                    // GPS fallback badge
                    if (state.isGpsFallback) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Default.SignalWifiOff,
                                    contentDescription = "GPS lost",
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    "ACC",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
                Text(
                    formatDuration(state.durationSeconds),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            // Calibrated stride info (only shows once calibration has run)
            state.calibratedStrideLength?.let { stride ->
                Text(
                    "Stride %.2f m (live)".format(stride),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                    modifier = Modifier.align(Alignment.End)
                )
            }

            Spacer(Modifier.height(16.dp))

            // Pace gauge
            PaceGauge(
                currentPaceSecPerKm = state.currentPaceSecPerKm,
                targetPaceSecPerKm  = state.targetPaceSecPerKm,
                deviationPct        = state.paceDeviationPct,
                paceZone            = state.paceZone,
                modifier            = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(24.dp))

            // Beat visualizer + BPM
            BeatVisualizer(
                bpm       = state.beatBpm,
                paceZone  = state.paceZone,
                isRunning = state.isRunning,
                size      = 140.dp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "%.0f BPM".format(state.beatBpm),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )

            Spacer(Modifier.weight(1f))

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatCard(
                    label = "Distance",
                    value = formatDistance(state.distanceMeters)
                )
                StatCard(
                    label = "Cadence",
                    value = if (state.currentCadenceSpm > 0f) "%.0f SPM".format(state.currentCadenceSpm) else "--"
                )
                StatCard(
                    label = "Steps",
                    value = state.stepCount.toString()
                )
            }

            Spacer(Modifier.height(24.dp))

            // Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick  = onStop,
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryRed)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = "Stop")
                    Spacer(Modifier.width(6.dp))
                    Text("STOP")
                }
                Button(
                    onClick  = if (state.isRunning) onPause else onResume,
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRunning) MaterialTheme.colorScheme.secondary
                                         else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.isRunning) "Pause" else "Resume"
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isRunning) "PAUSE" else "RESUME")
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}
