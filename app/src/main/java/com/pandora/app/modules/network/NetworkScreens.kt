package com.pandora.app.modules.network

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.pandora.app.services.FileSharing
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraSurface
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary

@Composable
fun ShareScreen(navController: NavController) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (!FileSharing.shareUris(context, uris.orEmpty())) {
            Toast.makeText(context, "Nenhum aplicativo disponível para compartilhar", Toast.LENGTH_SHORT).show()
        }
    }
    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(title = "PANDORA", subtitle = "Compartilhamento", onBack = { navController.popBackStack() })
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Transferência de arquivos", color = PandoraTextPrimary, style = MaterialTheme.typography.titleMedium)
            Text(
                "Selecione arquivos e use qualquer aplicativo compatível instalado no Android. Os URIs são compartilhados com permissão de leitura.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = { picker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Text("Selecionar e compartilhar", modifier = Modifier.padding(start = 8.dp))
            }
            HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
            Text(
                "Descoberta Wi-Fi direta, recepção e pareamento entre aparelhos ainda não estão habilitados. Nenhuma conexão simulada é apresentada.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun CloudScreen(navController: NavController) {
    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(title = "PANDORA", subtitle = "Nuvem", onBack = { navController.popBackStack() })
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Provedores compatíveis", color = PandoraTextPrimary, style = MaterialTheme.typography.titleMedium)
            Text(
                "A integração exige SDK, API e autenticação de cada provedor. Nenhum provedor está conectado neste build.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            listOf("Google Drive", "MEGA", "TeraBox", "OneDrive", "Dropbox").forEach { provider ->
                Row(
                    modifier = Modifier.fillMaxWidth().background(PandoraSurface).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Cloud, contentDescription = null, tint = PandoraGold)
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(provider, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium)
                        Text("Não conectado • requer autenticação externa", color = PandoraTextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun RemoteScreen(navController: NavController) {
    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(title = "PANDORA", subtitle = "Acesso remoto", onBack = { navController.popBackStack() })
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Acesso entre dispositivos", color = PandoraTextPrimary, style = MaterialTheme.typography.titleMedium)
            Text(
                "O acesso remoto está desativado. Para habilitá-lo será necessário implementar pareamento por QR/código, confirmação no aparelho remoto, conexão criptografada, permissões explícitas, revogação e encerramento de sessão.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Nenhum servidor ou túnel público é aberto pelo Pandora.",
                color = PandoraGold,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
