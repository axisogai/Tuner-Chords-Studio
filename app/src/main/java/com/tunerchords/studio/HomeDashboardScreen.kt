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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.tunerchords.studio.core.instruments.HeadstockLayoutFactory
import com.tunerchords.studio.core.instruments.HeadstockPreset
import com.tunerchords.studio.core.instruments.InstrumentCatalog
import com.tunerchords.studio.core.instruments.TuningCatalog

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
    val instrument = InstrumentCatalog.all.firstOrNull { it.id == preferences.instrumentId }
        ?: InstrumentCatalog.guitar6
    val tuning = TuningCatalog.forInstrument(instrument)
        .firstOrNull { it.id == preferences.tuningId }
    val preset = HeadstockPreset.entries.firstOrNull { it.id == preferences.headstockPresetId }
        ?: HeadstockLayoutFactory.supportedPresets(instrument).firstOrNull()
    val referenceA4 = preferences.referenceA4Hz.toInt()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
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
                border = BorderStroke(1.dp, StudioColors.LavenderAccent.copy(alpha = 0.75f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        "INSTRUMENTO ATUAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioColors.TextSecondary
                    )
                    Text(
                        instrument.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioColors.TextPrimary
                    )
                    Text(
                        "Afinação: ${tuning?.displayName ?: "não selecionada"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioColors.TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = StudioColors.CardSurface.copy(alpha = 0.9f)
                    ) {
                        Text(
                            "A4 = $referenceA4 Hz · Headstock ${preset?.displayName ?: "não configurado"}",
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
                    ) {
                        Text("Abrir afinador")
                        Spacer(Modifier.width(8.dp))
                        Text("→")
                    }
                }
            }
        }

        item {
            Text(
                "Atalhos rápidos",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = StudioColors.TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardShortcut(
                        title = "Favoritos",
                        subtitle = "Acordes e afinações salvos",
                        symbol = "☆",
                        onClick = onOpenFavorites,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardShortcut(
                        title = "Dicionário",
                        subtitle = "Buscar e simplificar acordes",
                        symbol = "♬",
                        onClick = onOpenDictionary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashboardShortcut(
                        title = "Estroboscópico",
                        subtitle = "Afinação de alta precisão",
                        symbol = "◎",
                        onClick = onOpenStrobe,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardShortcut(
                        title = "Histórico",
                        subtitle = "Sessões e consultas recentes",
                        symbol = "◷",
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioColors.CardSurface,
                border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Instrumentos e ajustes",
                            fontWeight = FontWeight.SemiBold,
                            color = StudioColors.TextPrimary
                        )
                        Text(
                            "Afinação, headstock e referência A4",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioColors.TextSecondary
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenSettings,
                        border = BorderStroke(1.dp, StudioColors.SubtleBorder)
                    ) {
                        Text("Abrir")
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardShortcut(
    title: String,
    subtitle: String,
    symbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = StudioColors.CardSurface,
        border = BorderStroke(1.dp, StudioColors.SubtleBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(symbol, color = StudioColors.TextSecondary, fontSize = 22.sp)
                Text("›", color = StudioColors.TextSecondary, fontSize = 22.sp)
            }
            Text(
                title,
                fontWeight = FontWeight.SemiBold,
                color = StudioColors.TextPrimary
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = StudioColors.TextSecondary
            )
        }
    }
}
