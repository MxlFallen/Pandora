package com.pandora.app.modules.images

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.pandora.app.services.FileSharing
import com.pandora.app.services.StorageService
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import java.io.File

@Composable
fun ImageViewerScreen(file: File, navController: NavController) {
    val context = LocalContext.current
    var scale by remember(file) { mutableStateOf(1f) }
    var rotation by remember(file) { mutableStateOf(0f) }
    var offset by remember(file) { mutableStateOf(Offset.Zero) }
    var showInfo by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = file.name,
            onBack = { navController.popBackStack() },
            onMenu = { showInfo = true }
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(file.absolutePath) {
                    detectTransformGestures { _, pan, zoom, degrees ->
                        scale = (scale * zoom).coerceIn(0.25f, 8f)
                        offset += pan
                        rotation += degrees
                    }
                }
        ) {
            AsyncImage(
                model = file,
                contentDescription = file.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        rotationZ = rotation
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                scale = 1f
                rotation = 0f
                offset = Offset.Zero
            }) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "Redefinir", tint = PandoraGold)
            }
            IconButton(onClick = { rotation += 90f }) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Girar", tint = PandoraGold)
            }
            IconButton(onClick = {
                try {
                    if (!FileSharing.share(context, listOf(file))) {
                        Toast.makeText(context, "Não foi possível compartilhar", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Local não compatível com compartilhamento", Toast.LENGTH_SHORT).show()
                }
            }) {
                Icon(Icons.Filled.Share, contentDescription = "Compartilhar", tint = PandoraGold)
            }
            IconButton(onClick = { showInfo = true }) {
                Icon(Icons.Filled.Info, contentDescription = "Informações", tint = PandoraGold)
            }
        }
        Text(
            "${StorageService.formatBytes(file.length())} • pinça para zoom e arraste para mover",
            color = PandoraTextSecondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text(file.name) },
            text = {
                Column {
                    Text("Local: ${file.absolutePath}")
                    Text("Tamanho: ${StorageService.formatBytes(file.length())}")
                    Text("Modificado: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(file.lastModified()))}")
                    Text("PSD/IPV exigem um decodificador de camadas específico.", color = PandoraTextSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("Fechar") }
            }
        )
    }
}
