package com.stridesync.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stridesync.model.PaceZone
import com.stridesync.ui.theme.PrimaryGreen
import com.stridesync.ui.theme.PrimaryOrange
import com.stridesync.ui.theme.PrimaryRed

@Composable
fun BeatVisualizer(
    bpm: Float,
    paceZone: PaceZone,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp
) {
    val beatColor = when (paceZone) {
        PaceZone.ON_TARGET    -> PrimaryGreen
        PaceZone.SLIGHTLY_OFF -> PrimaryOrange
        PaceZone.WAY_OFF      -> PrimaryRed
    }

    val infiniteTransition = rememberInfiniteTransition(label = "beat")
    val beatIntervalMs = if (bpm > 0f) (60_000f / bpm).toInt() else 600

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue  = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = beatIntervalMs
                0f at 0
                1f at (beatIntervalMs * 0.08f).toInt() using FastOutSlowInEasing
                0f at (beatIntervalMs * 0.4f).toInt() using LinearEasing
                0f at beatIntervalMs
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    val ringScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue  = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = beatIntervalMs
                1f  at 0
                1.2f at (beatIntervalMs * 0.08f).toInt() using FastOutSlowInEasing
                1f  at (beatIntervalMs * 0.4f).toInt() using LinearEasing
                1f  at beatIntervalMs
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "scale"
    )

    Canvas(modifier = modifier.size(size)) {
        val cx     = this.size.width / 2f
        val cy     = this.size.height / 2f
        val radius = this.size.minDimension / 2f * 0.7f

        if (isRunning) {
            drawCircle(
                color  = beatColor.copy(alpha = 0.15f + pulse * 0.35f),
                radius = radius * ringScale,
                center = androidx.compose.ui.geometry.Offset(cx, cy)
            )
        }
        drawCircle(
            color  = if (isRunning) beatColor else Color.Gray,
            radius = radius,
            center = androidx.compose.ui.geometry.Offset(cx, cy),
            style  = Stroke(width = 4.dp.toPx())
        )
        drawCircle(
            color  = if (isRunning) beatColor.copy(alpha = 0.3f + pulse * 0.7f) else Color.Gray.copy(alpha = 0.3f),
            radius = radius * 0.55f,
            center = androidx.compose.ui.geometry.Offset(cx, cy)
        )
    }
}
