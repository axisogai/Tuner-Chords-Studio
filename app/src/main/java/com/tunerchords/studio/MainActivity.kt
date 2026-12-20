package com.tunerchords.studio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private enum class AppDestination(
    val label: String,
    val symbol: String
) {
    HOME("Início", "⌂"),
    TUNER("Afinador", "♫"),
    CHORDS("Acordes", "♬"),
    FAVORITES("Favoritos", "☆"),
    SETTINGS("Config.", "⚙")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TunerChordsApp()
            }
        }
    }
}

@Composable
private fun TunerChordsApp() {
    var destination by rememberSaveable { mutableStateOf(AppDestination.HOME) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { item ->
                    NavigationBarItem(
                        selected = destination == item,
                        onClick = { destination = item },
                        icon = { Text(item.symbol) },
                        label = { Text(item.label) }
                    )
                }
            }
        }
    ) { contentPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (destination) {
                AppDestination.HOME -> HomeScreen(
                    onOpenTuner = { destination = AppDestination.TUNER },
                    onOpenChords = { destination = AppDestination.CHORDS }
                )
                AppDestination.TUNER -> ModulePlaceholder(
                    title = "Afinador",
                    description = "Afinador cromático e estroboscópico. A captura de áudio e a calibração serão integradas nesta etapa."
                )
                AppDestination.CHORDS -> ModulePlaceholder(
                    title = "Dicionário de acordes",
                    description = "Busca por nome, fundamental ou fórmula, com diagramas gerados a partir das digitações."
                )
                AppDestination.FAVORITES -> ModulePlaceholder(
                    title = "Favoritos",
                    description = "Seus acordes, posições e afinações favoritos ficarão disponíveis offline."
                )
                AppDestination.SETTINGS -> ModulePlaceholder(
                    title = "Configurações",
                    description = "Instrumento, afinação, referência A4, headstock, diagramas e preferências do aplicativo."
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    onOpenTuner: () -> Unit,
    onOpenChords: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(PaddingValues(24.dp)),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Tuner & Chords Studio",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Afinação precisa e consulta de acordes, com funcionamento offline.",
            style = MaterialTheme.typography.bodyLarge
        )
        Button(onClick = onOpenTuner, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir afinador")
        }
        Button(onClick = onOpenChords, modifier = Modifier.fillMaxWidth()) {
            Text("Explorar acordes")
        }
        Text(
            text = "Primeira versão em desenvolvimento.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ModulePlaceholder(
    title: String,
    description: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Text(description, style = MaterialTheme.typography.bodyLarge)
        Text(
            "Este módulo será implementado por etapas; nenhuma leitura de áudio ou dado fictício é exibido nesta tela.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
