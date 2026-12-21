package com.tunerchords.studio

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.tunerchords.studio.core.audio.StrobeMotion
import kotlin.math.ceil

@Composable
fun StrobeTunerIndicator(cents: Double?, modifier: Modifier = Modifier) {
    val motion = StrobeMotion.fromCents(cents ?: 0.0)
    val duration = if (motion.cyclesPerSecond > 0f) {
        (1000f / motion.cyclesPerSecond).toInt().coerceAtLeast(250)
    } else 1000
    val transition = rememberInfiniteTransition(label = "strobe")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration),
            repeatMode = RepeatMode.Restart
        ),
        label = "strobePhase"
    )

    Canvas(modifier = modifier.fillMaxWidth().height(76.dp)) {
        val radius = CornerRadius(12.dp.toPx())
        drawRoundRect(
            color = Color(0xFF17212B),
            cornerRadius = radius,
            size = size
        )
        val barWidth = size.width / 18f
        val pitchPeriod = barWidth * 2f
        val shift = phase * pitchPeriod * motion.direction
        clipRect {
            var x = -pitchPeriod + shift
            val count = ceil(size.width / pitchPeriod).toInt() + 3
            repeat(count) {
                drawRoundRect(
                    color = Color(0xFF72E0B2),
                    topLeft = Offset(x, size.height * 0.18f),
                    size = Size(barWidth, size.height * 0.64f),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
                x += pitchPeriod
            }
        }
    }
}
