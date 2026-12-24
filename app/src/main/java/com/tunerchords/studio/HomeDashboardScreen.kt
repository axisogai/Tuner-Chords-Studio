package com.tunerchords.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
        modifier = modifier
            .fillMaxSize()
            .background(StudioColors.Background)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tuner & Chords Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Seu estúdio portátil de afinação e acordes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF163329),
                    border = BorderStroke(1.dp, Color(0xFF235343))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WifiOff,
                            contentDescription = null,
                            tint = StudioColors.TunedGreen,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Offline OK",
                            color = StudioColors.TunedGreen,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        item(key = "current_instrument") {
            val cardShape = RoundedCornerShape(20.dp)
            Card(
                shape = cardShape,
                colors = CardDefaults.cardColors(containerColor = Color(0xFF272636)),
                border = BorderStroke(1.dp, StudioColors.LavenderAccent.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF20202E), Color(0xFF302E45))
                            )
                        )
                ) {
                    GuitarWatermark(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 4.dp)
                            .size(166.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .padding(start = 20.dp, top = 20.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "INSTRUMENTO ATUAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioColors.TextSecondary
                        )
                        Text(
                            text = instrument.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Afinação: ${tuning?.displayName ?: "não selecionada"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StudioColors.CardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, StudioColors.SubtleBorder.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "A4 = ${preferences.referenceA4Hz.toInt()} Hz · Headstock ${preset?.displayName ?: "não configurado"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Button(
                            onClick = onOpenTuner,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.LavenderAccent,
                                contentColor = StudioColors.TextPrimary
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp)
                        ) {
                            Text("Abrir Afinador  →")
                        }
                    }
                }
            }
        }

        item(key = "shortcuts") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Atalhos rápidos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardShortcut(
                        icon = Icons.Outlined.GridView,
                        title = "Último acorde",
                        subtitle = lastChord?.title ?: "Nenhuma consulta recente",
                        onClick = onOpenDictionary,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardShortcut(
                        icon = Icons.Outlined.StarBorder,
                        title = "Favoritos",
                        subtitle = "${favorites.size} salvos · Acordes e presets",
                        onClick = onOpenFavorites,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardShortcut(
                        icon = Icons.Outlined.GraphicEq,
                        title = "Estroboscópico",
                        subtitle = "Modo palco rápido",
                        onClick = onOpenStrobe,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardShortcut(
                        icon = Icons.Outlined.LibraryMusic,
                        title = "Dicionário",
                        subtitle = "Busca, filtros e simplificar",
                        onClick = onOpenDictionary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "recent_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Atividade recente",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary
                )
                if (history.size > 2) {
                    TextButton(onClick = onOpenHistory) {
                        Text(
                            text = "Ver histórico",
                            color = StudioColors.LavenderInteractive,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        if (recentEntries.isEmpty()) {
            item(key = "recent_empty") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = StudioColors.CardSurface),
                    border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Suas consultas de acordes e sessões de afinação aparecerão aqui.",
                        modifier = Modifier.padding(16.dp),
                        color = StudioColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(recentEntries, key = { it.id }) { entry ->
                val isChord = entry.type == HistoryType.CHORD.storageKey
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioColors.CardSurface,
                    border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${entry.title} — ${entry.subtitle}",
                            color = StudioColors.TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = if (isChord) onOpenDictionary else onOpenHistory,
                            border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isChord) "Abrir" else "Ativar",
                                color = StudioColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardShortcut(
    icon: ImageVector,
    title: String,
    subtitle: String,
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = StudioColors.LavenderAccent.copy(alpha = 0.32f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = StudioColors.TextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = StudioColors.TextSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = title,
                color = StudioColors.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = StudioColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GuitarWatermark(modifier: Modifier = Modifier) {
    val guitarColor = StudioColors.LavenderInteractive.copy(alpha = 0.13f)
    val staffColor = StudioColors.LavenderInteractive.copy(alpha = 0.10f)

    Canvas(modifier = modifier) {
        // Curvas suaves de pauta musical ao fundo.
        repeat(4) { index ->
            val y = size.height * (0.20f + index * 0.105f)
            val staff = Path().apply {
                moveTo(size.width * 0.02f, y + size.height * 0.08f)
                cubicTo(
                    size.width * 0.34f, y - size.height * 0.10f,
                    size.width * 0.66f, y - size.height * 0.10f,
                    size.width * 1.02f, y + size.height * 0.03f
                )
            }
            drawPath(
                path = staff,
                color = staffColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Corpo, braço e cabeça de uma guitarra em traço fino.
        run {
            val body = Path().apply {
                moveTo(size.width * 0.43f, size.height * 0.57f)
                cubicTo(
                    size.width * 0.24f, size.height * 0.47f,
                    size.width * 0.15f, size.height * 0.65f,
                    size.width * 0.27f, size.height * 0.79f
                )
                cubicTo(
                    size.width * 0.35f, size.height * 0.89f,
                    size.width * 0.53f, size.height * 0.86f,
                    size.width * 0.57f, size.height * 0.70f
                )
                cubicTo(
                    size.width * 0.61f, size.height * 0.61f,
                    size.width * 0.53f, size.height * 0.55f,
                    size.width * 0.43f, size.height * 0.57f
                )
            }
            drawPath(
                path = body,
                color = guitarColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            drawCircle(
                color = guitarColor,
                radius = size.minDimension * 0.055f,
                center = Offset(size.width * 0.39f, size.height * 0.70f),
                style = Stroke(width = 2.dp.toPx())
            )
            drawLine(
                color = guitarColor,
                start = Offset(size.width * 0.43f, size.height * 0.60f),
                end = Offset(size.width * 0.78f, size.height * 0.25f),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = guitarColor,
                start = Offset(size.width * 0.48f, size.height * 0.65f),
                end = Offset(size.width * 0.83f, size.height * 0.30f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            val headstock = Path().apply {
                moveTo(size.width * 0.74f, size.height * 0.22f)
                lineTo(size.width * 0.82f, size.height * 0.12f)
                lineTo(size.width * 0.94f, size.height * 0.18f)
                lineTo(size.width * 0.87f, size.height * 0.34f)
                close()
            }
            drawPath(
                path = headstock,
                color = guitarColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            repeat(3) { index ->
                val pegY = size.height * (0.17f + index * 0.055f)
                drawLine(
                    color = guitarColor,
                    start = Offset(size.width * 0.85f, pegY),
                    end = Offset(size.width * 0.94f, pegY - size.height * 0.015f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
