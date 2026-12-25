
package com.tunerchords.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun TunerCentsArcMeter(cents: Double?, modifier: Modifier = Modifier) {
    val clampedCents = (cents ?: 0.0).coerceIn(-50.0, 50.0)
    val isLocked = cents != null && kotlin.math.abs(cents) <= 0.5

    Canvas(modifier = modifier.fillMaxWidth().height(128.dp)) {
        val radius = min(size.width * 0.48f, size.height * 0.90f)
        val center = Offset(size.width / 2f, size.height * 0.98f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        drawArc(
            color = StudioColors.SubtleBorder, startAngle = 212f, sweepAngle = 116f,
            useCenter = false, topLeft = topLeft, size = arcSize,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        drawArc(
            color = if (isLocked) StudioColors.TunedGreen else StudioColors.TunedGreen.copy(alpha = 0.30f),
            startAngle = 262f, sweepAngle = 16f, useCenter = false,
            topLeft = topLeft, size = arcSize,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        for (tick in -50..50 step 2) {
            val fraction = (tick + 50) / 100f
            val angle = (212f + fraction * 116f) * PI.toFloat() / 180f
            val major = tick % 10 == 0
            val tickLength = if (major) 18.dp.toPx() else 10.dp.toPx()
            val outer = Offset(
                center.x + cos(angle) * (radius - 4.dp.toPx()),
                center.y + sin(angle) * (radius - 4.dp.toPx())
            )
            val inner = Offset(
                center.x + cos(angle) * (radius - 4.dp.toPx() - tickLength),
                center.y + sin(angle) * (radius - 4.dp.toPx() - tickLength)
            )
            drawLine(
                color = if (tick == 0) StudioColors.TunedGreen
                    else if (major) StudioColors.TextSecondary else StudioColors.SubtleBorder,
                start = inner, end = outer,
                strokeWidth = if (tick == 0 || major) 2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        if (cents != null) {
            val angle = (270.0 + clampedCents / 50.0 * 58.0).toFloat() * PI.toFloat() / 180f
            val tip = Offset(
                center.x + cos(angle) * radius * 0.78f,
                center.y + sin(angle) * radius * 0.78f
            )
            val needleColor = if (isLocked) StudioColors.TunedGreen else StudioColors.TextPrimary
            drawLine(needleColor, center, tip, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(needleColor, radius = 5.dp.toPx(), center = center)
        }
    }
}
