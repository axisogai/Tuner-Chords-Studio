package com.tunerchords.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tunerchords.studio.core.instruments.InstrumentDefinition
import com.tunerchords.studio.core.instruments.TuningDefinition
import com.tunerchords.studio.core.music.ChordFingering
import com.tunerchords.studio.core.music.ChordFingeringGenerator
import com.tunerchords.studio.core.music.ChordFormula

private data class SimplifierCandidate(
    val fingering: ChordFingering,
    val isOriginal: Boolean
)

@Composable
fun ChordSimplifierScreen(
    rootNote: String,
    formula: ChordFormula,
    originalFingering: ChordFingering,
    instrument: InstrumentDefinition,
    tuning: TuningDefinition,
    onBack: () -> Unit,
    onApplyOption: (ChordFingering) -> Unit
) {
    val tuningErrors = remember(instrument, tuning) { tuning.validateFor(instrument) }
    val generated = remember(rootNote, formula, instrument, tuning) {
        if (tuningErrors.isEmpty()) {
            ChordFingeringGenerator.generate(
                instrument = instrument,
                tuning = tuning,
                rootNote = rootNote,
                formula = formula,
                maxFret = 12,
                maxFretSpan = 4,
                maxResults = 18
            )
        } else {
            emptyList()
        }
    }
    val easierCandidates = remember(generated, originalFingering) {
        generated.filter {
            it.fretNotation != originalFingering.fretNotation &&
                it.difficultyScore < originalFingering.difficultyScore
        }
    }
    val alternatives = if (easierCandidates.isNotEmpty()) {
        easierCandidates
    } else {
        generated.filter { it.fretNotation != originalFingering.fretNotation }
    }
    val candidates = remember(originalFingering, alternatives) {
        (listOf(SimplifierCandidate(originalFingering, true)) +
            alternatives.map { SimplifierCandidate(it, false) })
            .distinctBy { it.fingering.fretNotation }
            .take(9)
    }

    var selectedIndex by rememberSaveable(rootNote, formula.id, instrument.id, tuning.id, originalFingering.fretNotation) {
        mutableIntStateOf(0)
    }
    val selected = candidates.getOrNull(selectedIndex.coerceIn(candidates.indices))

    val chordName = rootNote + formula.symbol
    val hasEasierOptions = easierCandidates.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Voltar",
                    tint = StudioColors.TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Simplificar $chordName",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary
                )
                Text(
                    text = "${instrument.displayName} · ${tuning.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = StudioColors.CardSurface,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, StudioColors.SubtleBorder)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                    tint = StudioColors.LavenderInteractive
                )
                Text(
                    text = "As opções são calculadas para o acorde, instrumento e afinação selecionados. A classificação de dificuldade é uma estimativa física, não uma garantia de conforto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioColors.TextSecondary
                )
            }
        }

        if (tuningErrors.isNotEmpty()) {
            Text(
                text = "Não foi possível calcular: ${tuningErrors.joinToString(" ")}",
                color = StudioColors.WarningAmber,
                style = MaterialTheme.typography.bodyMedium
            )
        } else if (candidates.size == 1) {
            Text(
                text = "Não encontrei outra digitação válida dentro dos limites atuais de busca. A forma original foi mantida.",
                color = StudioColors.TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            Text(
                text = if (hasEasierOptions) {
                    "Formas com menor dificuldade estimada aparecem primeiro."
                } else {
                    "Não foi encontrada uma forma com pontuação menor. Estas são outras posições válidas para comparação."
                },
                color = StudioColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }

        candidates.forEachIndexed { index, candidate ->
            val fingering = candidate.fingering
            val isSelected = index == selectedIndex
            val title = when {
                candidate.isOriginal -> "Digitação atual"
                fingering.difficultyScore < originalFingering.difficultyScore -> "Alternativa mais simples"
                else -> "Outra digitação válida"
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedIndex = index },
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    if (isSelected) 1.5.dp else 1.dp,
                    if (isSelected) StudioColors.LavenderInteractive else StudioColors.SubtleBorder
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) {
                        StudioColors.LavenderAccent.copy(alpha = 0.18f)
                    } else {
                        StudioColors.CardSurface
                    }
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = title,
                            modifier = Modifier.weight(1f),
                            color = StudioColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (isSelected) {
                            Icon(
                                Icons.Outlined.CheckCircle,
                                contentDescription = "Selecionada",
                                tint = StudioColors.LavenderInteractive
                            )
                        }
                    }
                    Text(
                        text = fingering.fretNotation,
                        color = StudioColors.TextPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${fingering.difficulty.label} · ${fingering.usedFingerCount} dedos · ${fingering.barres.size} pestanas · posição ${fingering.baseFret}",
                        color = StudioColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Pontuação estimada: ${fingering.difficultyScore}",
                        color = StudioColors.LavenderInteractive,
                        style = MaterialTheme.typography.labelSmall
                    )
                    if (candidate.isOriginal) {
                        Text(
                            text = "Referência para comparar as alternativas.",
                            color = StudioColors.TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        Text(
            text = "A notação mostra uma casa por curso, da corda/curso mais grave ao mais agudo. “x” indica curso abafado. Em instrumentos de cordas duplas, cada curso mantém a mesma casa nas cordas que o compõem.",
            color = StudioColors.TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(2.dp))

        Button(
            onClick = { selected?.let { onApplyOption(it.fingering) } },
            enabled = selected != null && !selected.isOriginal,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Outlined.AutoFixHigh, contentDescription = null)
            Text(
                text = "  Aplicar esta digitação",
                fontWeight = FontWeight.SemiBold
            )
        }
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Voltar sem alterar")
        }
    }
}
