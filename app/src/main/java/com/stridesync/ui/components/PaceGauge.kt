package com.stridesync.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stridesync.model.PaceZone
import com.stridesync.model.formatPace
import com.stridesync.ui.theme.PrimaryGreen
import com.stridesync.ui.theme.PrimaryOrange
import com.stridesync.ui.theme.PrimaryRed

@Composable
fun PaceGauge(
    currentPaceSecPerKm: Float,
    targetPaceSecPerKm: Float,
    deviationPct: Float,
    paceZone: PaceZone,
    modifier: Modifier = Modifier
) {
    val zoneColor = when (paceZone) {
        PaceZone.ON_TARGET    -> PrimaryGreen
        PaceZone.SLIGHTLY_OFF -> PrimaryOrange
        PaceZone.WAY_OFF      -> PrimaryRed
    }

    val deltaSign  = if (deviationPct > 0) "+" else ""
    val deltaLabel = if (currentPaceSecPerKm > 0f) {
        val diffSec = currentPaceSecPerKm - targetPaceSecPerKm
        val sign    = if (diffSec > 0) "+" else ""
        val absSec  = Math.abs(diffSec).toInt()
        val m = absSec / 60
        val s = absSec % 60
        val formatted = if (m > 0) "$sign${m}:${"%02d".format(s)}" else "$sign${s}s"
        "$formatted vs target"
    } else "–"

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = zoneColor.copy(alpha = 0.12f),
            modifier = Modifier.padding(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text  = formatPace(currentPaceSecPerKm),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color      = zoneColor,
                        fontSize   = 52.sp
                    )
                )
                Text(
                    text  = "min/km",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text  = deltaLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = zoneColor
        )
        Text(
            text  = "Target ${formatPace(targetPaceSecPerKm)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        )
    }
}
