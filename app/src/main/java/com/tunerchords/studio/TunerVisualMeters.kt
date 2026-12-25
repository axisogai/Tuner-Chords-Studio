package com.tunerchords.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TunerCentsArcMeter(
    cents: Double?,
    modifier: Modifier = Modifier
) {
    val value = (cents ?: 0.0).coerceIn(-50.0, 50.0)
    val locked = cents != null && kotlin.math.abs(cents) <= 5.0

    Canvas(modifier = modifier.fillMaxWidth().height(116.dp)) {
        val stroke = 3.dp.toPx()
        val radius = size.width * 0.43f
        val center = Offset(size.width / 2f, size.height * 0.88f)
        val start = 212f
        val sweep = 116f

        drawArc(
            color = StudioColors.SubtleBorder,
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = if (locked) StudioColors.TunedGreen else StudioColors.TunedGreen.copy(alpha = 0.5f),
            startAngle = 262f,
            sweepAngle = 16f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx(), cap = StrokeCap.Round)
        )

        for (tick in -50..50 step 5) {
            val angle = (start + ((tick + 50) / 100f) * sweep) * (PI.toFloat() / 180f)
            val major = tick % 10 == 0
            val inner = radius - if (major) 13.dp.toPx() else 7.dp.toPx()
            val outer = radius - 1.dp.toPx()
            val p1 = Offset(center.x + cos(angle) * inner, center.y + sin(angle) * inner)
            val p2 = Offset(center.x + cos(angle) * outer, center.y + sin(angle) * outer)
            drawLine(
                color = StudioColors.TextSecondary.copy(alpha = if (major) 0.9f else 0.45f),
                start = p1,
                end = p2,
                strokeWidth = if (major) 2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val needleAngle = (start + (((value + 50.0) / 100.0) * sweep)).toFloat() * (PI.toFloat() / 180f)
        val needleEnd = Offset(
            center.x + cos(needleAngle) * (radius - 17.dp.toPx()),
            center.y + sin(needleAngle) * (radius - 17.dp.toPx())
        )
        drawLine(
            color = if (cents == null) StudioColors.TextSecondary else StudioColors.LavenderInteractive,
            start = center,
            end = needleEnd,
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = StudioColors.TextPrimary,
            radius = 5.dp.toPx(),
            center = center
        )
    }
}

@Composable
fun TelemetryMeterBlock(
    label: String,
    percent: Int,
    segmented: Boolean,
    modifier: Modifier = Modifier
) {
    val value = percent.coerceIn(0, 100)
    val activeColor = when {
        value >= 75 -> StudioColors.TunedGreen
        value >= 45 -> StudioColors.WarningAmber
        else -> StudioColors.LavenderInteractive
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = StudioColors.TextSecondary)
            Text("$value%", style = MaterialTheme.typography.labelSmall, color = StudioColors.TextPrimary)
        }
        if (segmented) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(10) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (value >= (index + 1) * 10) activeColor else StudioColors.SubtleBorder)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(StudioColors.SubtleBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(value / 100f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(activeColor)
                )
            }
        }
    }
}
