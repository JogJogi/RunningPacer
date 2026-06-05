package com.stridesync.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stridesync.data.db.RunSession
import com.stridesync.model.formatDistance
import com.stridesync.model.formatDuration
import com.stridesync.model.formatPace
import com.stridesync.ui.theme.PrimaryGreen
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionSummaryScreen(
    session: RunSession?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Run Summary") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (session == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Date / time header
            val dateStr = remember(session.startTimestamp) {
                SimpleDateFormat("EEEE, dd MMMM yyyy · HH:mm", Locale.getDefault())
                    .format(Date(session.startTimestamp))
            }
            Text(dateStr, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))

            // Key stats grid
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        SummaryStatItem("Distance", formatDistance(session.distanceMeters))
                        SummaryStatItem("Duration", formatDuration(session.durationSeconds))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        SummaryStatItem("Avg Pace", "${formatPace(session.avgPaceSecPerKm)} /km")
                        SummaryStatItem("Target", "${formatPace(session.targetPaceSecPerKm)} /km")
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        SummaryStatItem("Avg Cadence", "%.0f SPM".format(session.avgCadenceSpm))
                        SummaryStatItem("Pace Dev.", "%.1f%%".format(session.paceDeviationPct * 100f))
                    }
                }
            }

            // GPS route map (canvas-based)
            val gpsPoints = remember(session.gpsPoints) { parseGpsPoints(session.gpsPoints) }
            if (gpsPoints.size >= 2) {
                Text("Route", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                RouteCanvas(gpsPoints = gpsPoints, modifier = Modifier.fillMaxWidth().height(220.dp))
            }

            // Pace accuracy bar
            val accuracy = (1f - session.paceDeviationPct).coerceIn(0f, 1f)
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(Modifier.padding(16.dp)) {
                    Text("Pace Accuracy", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress   = { accuracy },
                        modifier   = Modifier.fillMaxWidth().height(10.dp),
                        color      = PrimaryGreen,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("%.0f%%".format(accuracy * 100f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = PrimaryGreen)
                }
            }

            Button(
                onClick  = onBack,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape    = MaterialTheme.shapes.extraLarge
            ) {
                Text("DONE")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SummaryStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}

@Composable
private fun RouteCanvas(gpsPoints: List<Pair<Double, Double>>, modifier: Modifier = Modifier) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceVariant, modifier = modifier) {
        val lineColor = PrimaryGreen
        val dotColor  = MaterialTheme.colorScheme.primary

        Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            if (gpsPoints.size < 2) return@Canvas

            val lats = gpsPoints.map { it.first }
            val lngs = gpsPoints.map { it.second }
            val minLat = lats.min(); val maxLat = lats.max()
            val minLng = lngs.min(); val maxLng = lngs.max()
            val latRange = (maxLat - minLat).coerceAtLeast(0.0001)
            val lngRange = (maxLng - minLng).coerceAtLeast(0.0001)

            fun toOffset(lat: Double, lng: Double): Offset {
                val x = ((lng - minLng) / lngRange * size.width).toFloat()
                val y = ((maxLat - lat) / latRange * size.height).toFloat()
                return Offset(x, y)
            }

            val path = Path()
            gpsPoints.forEachIndexed { i, (lat, lng) ->
                val o = toOffset(lat, lng)
                if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
            }
            drawPath(path, color = lineColor, style = Stroke(width = 3.dp.toPx()))

            // Start dot
            toOffset(gpsPoints.first().first, gpsPoints.first().second).let {
                drawCircle(Color.Green, radius = 6.dp.toPx(), center = it)
            }
            // End dot
            toOffset(gpsPoints.last().first, gpsPoints.last().second).let {
                drawCircle(Color.Red, radius = 6.dp.toPx(), center = it)
            }
        }
    }
}

private fun parseGpsPoints(json: String): List<Pair<Double, Double>> {
    return runCatching {
        Json.parseToJsonElement(json).jsonArray.map { arr ->
            arr.jsonArray[0].jsonPrimitive.content.toDouble() to
                    arr.jsonArray[1].jsonPrimitive.content.toDouble()
        }
    }.getOrDefault(emptyList())
}
