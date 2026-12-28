
package com.tunerchords.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@Composable
fun TelemetryMeterBlock(
    label: String,
    percent: Int,
    segmented: Boolean,
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0, 100)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("$label:", style = MaterialTheme.typography.bodySmall,
                color = StudioColors.TextSecondary)
            Text("$clamped%", style = MaterialTheme.typography.bodySmall,
                color = StudioColors.TunedGreen)
        }
        if (segmented) {
            val segments = 18
            val activeSegments = ((clamped / 100f) * segments).toInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                repeat(segments) { index ->
                    Box(
                        modifier = Modifier.weight(1f).height(6.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (index < activeSegments) StudioColors.TunedGreen else StudioColors.SubtleBorder)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxWidth().height(6.dp)
                    .clip(RoundedCornerShape(50)).background(StudioColors.SubtleBorder)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(clamped / 100f).height(6.dp)
                        .clip(RoundedCornerShape(50)).background(StudioColors.TunedGreen)
                )
            }
        }
    }
}
