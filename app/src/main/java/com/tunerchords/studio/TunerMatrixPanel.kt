package com.tunerchords.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tunerchords.studio.core.audio.TunerReading
import com.tunerchords.studio.core.instruments.HeadstockLayoutFactory
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.TuningDefinition
import com.tunerchords.studio.core.instruments.TuningStringMatch
import kotlin.math.abs

/**
 * Visualizes the selected instrument's real courses and headstock.
 * Only the string identified by the current monophonic pitch reading is marked active.
 */
@Composable
fun TunerMatrixPanel(
    instrument: InstrumentDefinition,
    tuning: TuningDefinition?,
    headstockPresetId: String,
    reading: TunerReading?,
    stringMatch: TuningStringMatch?,
    modifier: Modifier = Modifier
) {
    val preset = HeadstockLayoutFactory.supportedPresets(instrument)
        .firstOrNull { it.id == headstockPresetId }
        ?: HeadstockLayoutFactory.supportedPresets(instrument).firstOrNull()
    val layout = preset?.let { HeadstockLayoutFactory.create(instrument, it) }
    val activeStringNumbers = stringMatch?.equivalentPhysicalStringNumbers?.toSet()
        ?: stringMatch?.physicalStringNumber?.let(::setOf).orEmpty()
    val allStrings = instrument.courses.sortedBy { it.order }
        .flatMap { it.strings.sortedBy { string -> string.orderInCourse } }
    val pitchByStringId = buildMap {
        allStrings.forEachIndexed { index, string ->
            tuning?.physicalStringPitches?.getOrNull(index)?.let { pitch ->
                put(
                    string.id,
                    tuning.displayNoteNames?.getOrNull(index)?.let { display ->
                        "$display${pitch.octave}"
                    } ?: "${pitch.noteName}${pitch.octave}"
                )
            }
        }
    }
    val activeStringIds = activeStringNumbers.mapNotNull { number ->
        allStrings.getOrNull(allStrings.size - number)?.id
    }.toSet()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = StudioColors.CardSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, StudioColors.SubtleBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "Matriz de cordas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary
                )
                Text(
                    when {
                        tuning == null -> "Selecione uma afinação compatível para identificar as cordas."
                        reading == null -> "Toque uma corda para identificar sua posição na matriz."
                        stringMatch == null -> "Leitura ativa, mas fora da faixa de uma corda solta desta afinação."
                        stringMatch.equivalentPhysicalStringNumbers.size > 1 ->
                            "Leitura atual: cordas ${stringMatch.equivalentPhysicalStringNumbers.sorted().joinToString("/")} · ${stringMatch.noteName}${stringMatch.octave} (mesma frequência; não distinguíveis)"
                        else -> "Leitura atual: ${stringMatch.physicalStringNumber}ª corda · ${stringMatch.noteName}${stringMatch.octave}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
                if (reading != null) {
                    Text(
                        "${"%.2f".format(reading.frequencyHz)} Hz · ${"%+.1f".format(reading.cents)} cents · estabilidade ${(reading.confidence * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioColors.LavenderInteractive
                    )
                }
            }
        }

        if (layout != null) {
            Surface(
                color = StudioColors.CardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Headstock · ${layout.displayName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = StudioColors.TextPrimary
                    )
                    Canvas(Modifier.fillMaxWidth().height(190.dp)) {
                        val centerX = size.width / 2f
                        val boardWidth = size.width * 0.19f
                        val boardHeight = size.height * 0.86f
                        val top = (size.height - boardHeight) / 2f
                        drawRoundRect(
                            color = StudioColors.LavenderAccent,
                            topLeft = Offset(centerX - boardWidth / 2f, top),
                            size = Size(boardWidth, boardHeight),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(boardWidth / 2f)
                        )
                        drawRoundRect(
                            color = StudioColors.LavenderInteractive,
                            topLeft = Offset(centerX - boardWidth / 2f, top),
                            size = Size(boardWidth, boardHeight),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(boardWidth / 2f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        layout.pegs.forEach { peg ->
                            val pegX = size.width * peg.normalizedX
                            val pegY = top + boardHeight * peg.normalizedY
                            val isActive = peg.physicalStringId in activeStringIds
                            val pegColor = if (isActive) StudioColors.TunedGreen else StudioColors.TextSecondary
                            drawLine(
                                color = pegColor,
                                start = Offset(centerX, pegY),
                                end = Offset(pegX, pegY),
                                strokeWidth = if (isActive) 3.dp.toPx() else 1.5.dp.toPx()
                            )
                            drawCircle(
                                color = pegColor,
                                radius = if (isActive) 9.dp.toPx() else 6.dp.toPx(),
                                center = Offset(pegX, pegY)
                            )
                            if (isActive) {
                                drawCircle(
                                    color = StudioColors.TextPrimary,
                                    radius = 12.dp.toPx(),
                                    center = Offset(pegX, pegY),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                    Text(
                        "Verde = corda identificada pela leitura atual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioColors.TextSecondary
                    )
                }
            }
        }

        instrument.courses.sortedByDescending { it.order }.forEachIndexed { displayIndex, course ->
            val courseStrings = course.strings.sortedByDescending { it.orderInCourse }
            val courseIsActive = courseStrings.any { it.id in activeStringIds }
            Surface(
                color = if (courseIsActive) Color(0xFF18352B) else StudioColors.CardSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    1.dp,
                    if (courseIsActive) StudioColors.TunedGreen else StudioColors.SubtleBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${instrument.courses.size - displayIndex}º curso",
                            fontWeight = FontWeight.SemiBold,
                            color = StudioColors.TextPrimary
                        )
                        Text(
                            if (courseIsActive) "LEITURA ATUAL" else "AGUARDANDO LEITURA",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (courseIsActive) StudioColors.TunedGreen else StudioColors.TextSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        courseStrings.forEach { string ->
                            val index = allStrings.indexOfFirst { it.id == string.id }
                            val stringNumber = allStrings.size - index
                            val isActive = string.id in activeStringIds
                            val pitchLabel = pitchByStringId[string.id] ?: "—"
                            Surface(
                                color = if (isActive) StudioColors.TunedGreen.copy(alpha = 0.16f)
                                    else StudioColors.Background,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) StudioColors.TunedGreen else StudioColors.SubtleBorder
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        "${stringNumber}ª corda",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioColors.TextSecondary
                                    )
                                    Text(
                                        pitchLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isActive) StudioColors.TunedGreen else StudioColors.TextPrimary
                                    )
                                    Text(
                                        if (isActive) "Detectada" else "—",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) StudioColors.TunedGreen else StudioColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(
            "O detector atual analisa uma frequência fundamental por vez. As demais cordas permanecem aguardando leitura; esta matriz não representa detecção polifônica simultânea.",
            style = MaterialTheme.typography.bodySmall,
            color = StudioColors.TextSecondary
        )
    }
}
