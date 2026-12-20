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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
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
            DashboardModuleButton("Afinador")
            DashboardModuleButton("Acordes")
            DashboardModuleButton("Favoritos")
            DashboardModuleButton("Configurações")
            Text(
                text = "Fundação do aplicativo — primeira versão em desenvolvimento.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
private fun DashboardModuleButton(label: String) {
    Button(
        onClick = { /* Navigation is introduced in the next implementation increment. */ },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label)
    }
}
