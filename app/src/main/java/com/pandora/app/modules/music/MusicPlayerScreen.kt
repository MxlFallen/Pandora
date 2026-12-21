package com.pandora.app.modules.music

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.pandora.app.services.MusicPlaybackService
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import java.io.File

@Composable
fun MusicPlayerScreen(file: File, navController: NavController) {
    val context = LocalContext.current
    LaunchedEffect(file) {
        MusicPlaybackService.play(context, file)
    }
    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = "Música",
            onBack = { navController.popBackStack() }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(file.name, color = PandoraTextPrimary, style = MaterialTheme.typography.headlineMedium)
            Text(
                "Reprodução em segundo plano com controles na notificação e na tela de bloqueio.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                IconButton(onClick = { MusicPlaybackService.toggle(context) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Reproduzir ou pausar", tint = PandoraGold, modifier = Modifier.padding(8.dp))
                }
                IconButton(onClick = { MusicPlaybackService.stop(context) }) {
                    Icon(Icons.Filled.Stop, contentDescription = "Parar", tint = PandoraGold)
                }
            }
            Text(
                "Equalizador e edição de metadados requerem integrações específicas; elas não são simuladas.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 24.dp)
            )
        }
    }
}
