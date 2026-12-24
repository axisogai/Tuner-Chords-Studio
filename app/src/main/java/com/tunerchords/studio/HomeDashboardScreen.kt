package com.tunerchords.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.tunerchords.studio.core.instruments.HeadstockLayoutFactory
import com.tunerchords.studio.core.instruments.HeadstockPreset
import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.TuningCatalog
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeDashboardScreen(
    onOpenTuner: () -> Unit,
    onOpenStrobe: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDictionary: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferencesFlow = remember(context) { AppPreferencesRepository.observe(context) }
    val preferences by preferencesFlow.collectAsState(initial = AppPreferences())
    val favoritesFlow = remember(context) { FavoriteRepository.observe(context) }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val historyFlow = remember(context) { HistoryRepository.observe(context) }
    val history by historyFlow.collectAsState(initial = emptyList())

    val instrument = InstrumentCatalog.all.firstOrNull { it.id == preferences.instrumentId }
        ?: InstrumentCatalog.guitar6
    val tuning = TuningCatalog.forInstrument(instrument)
        .firstOrNull { it.id == preferences.tuningId }
    val preset = HeadstockPreset.entries.firstOrNull { it.id == preferences.headstockPresetId }
        ?: HeadstockLayoutFactory.supportedPresets(instrument).firstOrNull()
    val lastChord = history.firstOrNull { it.type == HistoryType.CHORD.storageKey }
    val recentEntries = history.take(2)

    LazyColumn(
        modifier = modifier.fillMaxSize()
            .background(StudioColors.Background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Tuner & Chords Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioColors.TextPrimary
                    )
                    Text(
                        "Seu estúdio portátil de afinação e acordes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioColors.TextSecondary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF163329),
                    border = BorderStroke(1.dp, Color(0xFF235343))
                ) {
                    Text(
                        "Offline OK",
                        color = StudioColors.TunedGreen,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF272636)),
                border = BorderStroke(1.dp, StudioColors.LavenderAccent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text("INSTRUMENTO ATUAL", style = MaterialTheme.typography.labelSmall,
                        color = StudioColors.TextSecondary)
                    Text(instrument.displayName, style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
                    Text("Afinação: ${tuning?.displayName ?: "não selecionada"}",
                        style = MaterialTheme.typography.bodyMedium, color = StudioColors.TextSecondary)
                    Surface(shape = RoundedCornerShape(8.dp),
                        color = StudioColors.CardSurface.copy(alpha = 0.85f)) {
                        Text(
                            "A4 = ${preferences.referenceA4Hz.toInt()} Hz · Headstock ${preset?.displayName ?: "não configurado"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioColors.TextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onOpenTuner,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioColors.LavenderAccent,
                            contentColor = StudioColors.TextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Abrir Afinador  →") }
                }
            }
        }

        item {
            Text("Atalhos rápidos", style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardShortcut("Último acorde", lastChord?.title ?: "Nenhuma consulta recente",
                        onOpenDictionary, Modifier.weight(1f))
                    DashboardShortcut("Favoritos", "${favorites.size} salvos · acordes e afinações",
                        onOpenFavorites, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardShortcut("Estroboscópico", "Modo de afinação visual",
                        onOpenStrobe, Modifier.weight(1f))
                    DashboardShortcut("Dicionário", "Buscar e simplificar acordes",
                        onOpenDictionary, Modifier.weight(1f))
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("Atividade recente", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
                TextButton(onClick = onOpenHistory) {
                    Text("Ver histórico", color = StudioColors.LavenderInteractive,
                        style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (recentEntries.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = StudioColors.CardSurface),
                    border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                    modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Suas consultas de acordes e sessões de afinação aparecerão aqui.",
                        modifier = Modifier.padding(16.dp), color = StudioColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(recentEntries, key = { it.id }) { entry ->
                Surface(shape = RoundedCornerShape(14.dp), color = StudioColors.CardSurface,
                    border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                    modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, color = StudioColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold)
                            Text(entry.subtitle, color = StudioColors.TextSecondary,
                                style = MaterialTheme.typography.bodySmall)
                            Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                .format(Date(entry.occurredAt)),
                                color = StudioColors.TextSecondary,
                                style = MaterialTheme.typography.labelSmall)
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = if (entry.type == HistoryType.CHORD.storageKey)
                                onOpenDictionary else onOpenHistory,
                            border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) { Text(if (entry.type == HistoryType.CHORD.storageKey) "Abrir" else "Ver") }
                    }
                }
            }
        }

        item {
            OutlinedButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, StudioColors.SubtleBorder)) {
                Text("Abrir histórico completo")
            }
        }

        item {
            Surface(onClick = onOpenSettings, shape = RoundedCornerShape(14.dp),
                color = StudioColors.CardSurface, border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Instrumentos e ajustes", color = StudioColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold)
                        Text("Afinação, headstock e referência A4",
                            color = StudioColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("›", color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
    }
}

@Composable
private fun DashboardShortcut(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(onClick = onClick, shape = RoundedCornerShape(16.dp),
        color = StudioColors.CardSurface, border = BorderStroke(1.dp, StudioColors.SubtleBorder),
        modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, color = StudioColors.TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = StudioColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall)
            Text("Abrir  →", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge)
        }
    }
}
