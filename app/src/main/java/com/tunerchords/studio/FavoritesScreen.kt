package com.tunerchords.studio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun FavoritesScreen() {
    val context = LocalContext.current
    val favoritesFlow = remember(context) { FavoriteRepository.observe(context) }
    val favorites by favoritesFlow.collectAsState(initial = emptyList())
    val historyFlow = remember(context) { HistoryRepository.observe(context) }
    val recentEntries by historyFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableStateOf("chords") }
    var query by rememberSaveable { mutableStateOf("") }

    val visibleFavorites = favorites.filter { favorite ->
        val matchesTab = if (selectedTab == "chords") {
            favorite.type == FavoriteType.CHORD || favorite.type == FavoriteType.VOICING
        } else favorite.type == FavoriteType.TUNING
        matchesTab && (query.isBlank() ||
            favorite.title.contains(query, ignoreCase = true) ||
            favorite.subtitle.contains(query, ignoreCase = true) ||
            favorite.details.contains(query, ignoreCase = true))
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(StudioColors.Background)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Favoritos", style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold, color = StudioColors.TextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⌁ Offline", style = MaterialTheme.typography.labelSmall, color = StudioColors.TextSecondary)
                Icon(Icons.Default.Favorite, contentDescription = null, tint = StudioColors.LavenderInteractive)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotBlank()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Limpar busca")
                    }
                }
            },
            placeholder = { Text("Buscar nos favoritos…") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = StudioColors.LavenderInteractive,
                unfocusedBorderColor = StudioColors.SubtleBorder,
                focusedTextColor = StudioColors.TextPrimary,
                unfocusedTextColor = StudioColors.TextPrimary,
                focusedPlaceholderColor = StudioColors.TextSecondary,
                unfocusedPlaceholderColor = StudioColors.TextSecondary
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedTab == "chords",
                onClick = { selectedTab = "chords" },
                label = { Text("♥  Acordes (${favorites.count { it.type == FavoriteType.CHORD || it.type == FavoriteType.VOICING }})") }
            )
            FilterChip(
                selected = selectedTab == "tunings",
                onClick = { selectedTab = "tunings" },
                label = { Text("♬  Afinações & Headstocks (${favorites.count { it.type == FavoriteType.TUNING }})") }
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (selectedTab == "chords") "Acordes Salvos" else "Afinações & Headstocks Salvas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = StudioColors.TextPrimary
            )
            Text("★", color = StudioColors.WarningAmber)
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (visibleFavorites.isEmpty()) {
                item(key = "favorites-empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = StudioColors.CardSurface),
                        border = BorderStroke(1.dp, StudioColors.SubtleBorder),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(if (query.isBlank()) "Nada salvo nesta categoria" else "Nenhum resultado",
                                color = StudioColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (query.isBlank()) "Salve acordes, posições e afinações para acessá-los rapidamente, mesmo offline."
                                else "Tente outro nome de acorde, instrumento ou afinação.",
                                color = StudioColors.TextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            } else if (selectedTab == "chords") {
                items(visibleFavorites.chunked(2), key = { row -> row.joinToString { it.id } }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        row.forEach { favorite ->
                            FavoriteChordCard(
                                favorite = favorite,
                                modifier = Modifier.weight(1f),
                                onRemove = { scope.launch { FavoriteRepository.remove(context, favorite.id) } }
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                items(visibleFavorites, key = { it.id }) { favorite ->
                    FavoriteTuningCard(favorite) {
                        scope.launch { FavoriteRepository.remove(context, favorite.id) }
                    }
                }
            }

            item(key = "recent-activity-heading") {
                Text(
                    "Atividade recente",
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioColors.TextPrimary
                )
            }

            if (recentEntries.isEmpty()) {
                item(key = "recent-activity-empty") {
                    Text(
                        "Suas consultas de acordes e sessões do afinador aparecerão aqui.",
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        color = StudioColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                items(recentEntries.take(2), key = { "history:${it.id}" }) { entry ->
                    RecentActivityCard(entry)
                }
            }
        }

    }
}

@Composable
private fun RecentActivityCard(entry: HistoryEntity) {
    val dateLabel = remember(entry.occurredAt) {
        java.text.DateFormat.getDateTimeInstance(
            java.text.DateFormat.SHORT,
            java.text.DateFormat.SHORT
        ).format(java.util.Date(entry.occurredAt))
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = StudioColors.CardSurface),
        border = BorderStroke(1.dp, StudioColors.SubtleBorder),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (entry.type == HistoryType.CHORD.storageKey) "♫" else "⌁",
                color = StudioColors.LavenderInteractive,
                style = MaterialTheme.typography.titleLarge
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(entry.title, color = StudioColors.TextPrimary,
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(entry.subtitle, color = StudioColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall, maxLines = 1)
                if (entry.details.isNotBlank()) {
                    Text(entry.details, color = StudioColors.TextSecondary,
                        style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
            Text(dateLabel, color = StudioColors.TextSecondary,
                style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun FavoriteChordCard(
    favorite: UserFavorite,
    modifier: Modifier,
    onRemove: () -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = StudioColors.CardSurface),
        border = BorderStroke(1.dp, StudioColors.SubtleBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(favorite.title, color = StudioColors.TextPrimary,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(favorite.subtitle, color = StudioColors.TextSecondary,
                style = MaterialTheme.typography.bodySmall)
            if (favorite.type == FavoriteType.VOICING) {
                FavoriteMiniDiagram(favorite.details)
            }
            if (favorite.details.isNotBlank()) {
                Text(favorite.details, color = StudioColors.LavenderInteractive,
                    style = MaterialTheme.typography.labelSmall, maxLines = 2)
            }
            TextButton(onClick = onRemove) {
                Text("★ Salvo", color = StudioColors.WarningAmber)
            }
        }
    }
}

@Composable
private fun FavoriteMiniDiagram(details: String) {
    val notation = details.substringBefore(" · ").trim()
    val frets = notation.split(Regex("\\s+")).map { it.toIntOrNull() }
    if (frets.size < 2 || frets.size > 12) return

    val playedFrets = frets.filterNotNull().filter { it > 0 }
    val firstFret = playedFrets.minOrNull() ?: 1
    val baseFret = if (firstFret > 1) firstFret - 1 else 0
    val lineColor = StudioColors.TextSecondary.copy(alpha = 0.75f)
    val dotColor = StudioColors.LavenderInteractive

    Canvas(modifier = Modifier.width(112.dp).height(82.dp)) {
        val left = 9.dp.toPx()
        val right = size.width - 9.dp.toPx()
        val top = 13.dp.toPx()
        val bottom = size.height - 7.dp.toPx()
        val stringGap = (right - left) / (frets.size - 1).coerceAtLeast(1)
        val fretGap = (bottom - top) / 4f

        for (fretLine in 0..4) {
            val y = top + fretLine * fretGap
            drawLine(
                color = lineColor,
                start = Offset(left, y),
                end = Offset(right, y),
                strokeWidth = if (fretLine == 0 && baseFret == 0) 2.2.dp.toPx() else 1.dp.toPx()
            )
        }
        frets.forEachIndexed { index, fret ->
            val x = left + index * stringGap
            drawLine(
                color = lineColor,
                start = Offset(x, top),
                end = Offset(x, bottom),
                strokeWidth = 1.dp.toPx()
            )
            when {
                fret == null -> {
                    val y = top - 7.dp.toPx()
                    drawLine(lineColor, Offset(x - 2.dp.toPx(), y - 2.dp.toPx()),
                        Offset(x + 2.dp.toPx(), y + 2.dp.toPx()), 1.2.dp.toPx())
                    drawLine(lineColor, Offset(x - 2.dp.toPx(), y + 2.dp.toPx()),
                        Offset(x + 2.dp.toPx(), y - 2.dp.toPx()), 1.2.dp.toPx())
                }
                fret == 0 -> drawCircle(lineColor, 2.6.dp.toPx(), Offset(x, top - 7.dp.toPx()))
                fret > baseFret && fret <= baseFret + 4 -> {
                    val y = top + (fret - baseFret - 0.5f) * fretGap
                    drawCircle(dotColor, 4.dp.toPx(), Offset(x, y))
                }
            }
        }
    }
}

@Composable
private fun FavoriteTuningCard(favorite: UserFavorite, onRemove: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = StudioColors.CardSurface),
        border = BorderStroke(1.dp, StudioColors.SubtleBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(favorite.title, color = StudioColors.TextPrimary,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(favorite.subtitle, color = StudioColors.TextSecondary,
                    style = MaterialTheme.typography.bodySmall)
                if (favorite.details.isNotBlank()) {
                    Text(favorite.details, color = StudioColors.TextSecondary,
                        style = MaterialTheme.typography.bodySmall, maxLines = 2)
                }
            }
            TextButton(onClick = onRemove) {
                Text("★", color = StudioColors.WarningAmber)
            }
        }
    }
}
