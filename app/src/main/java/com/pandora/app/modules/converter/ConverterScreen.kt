package com.pandora.app.modules.converter

import android.net.Uri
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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.pandora.app.services.ConverterService
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraSurface
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ConversionOperation { IMAGES_TO_PDF, IMAGES_TO_CBZ, CBZ_TO_PDF }

@Composable
fun ConverterScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingOperation by remember { mutableStateOf<ConversionOperation?>(null) }
    var pendingUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var status by remember { mutableStateOf("Selecione uma conversão offline") }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    val createDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val operation = pendingOperation
        val inputs = pendingUris
        if (uri == null || operation == null || inputs.isEmpty()) return@rememberLauncherForActivityResult
        status = "Convertendo..."
        scope.launch {
            val succeeded = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                        when (operation) {
                            ConversionOperation.IMAGES_TO_PDF -> ConverterService.imagesToPdf(context, inputs, output)
                            ConversionOperation.IMAGES_TO_CBZ -> ConverterService.imagesToCbz(context, inputs, output)
                            ConversionOperation.CBZ_TO_PDF -> ConverterService.cbzToPdf(context, inputs.first(), output)
                        }
                    } != null
                } catch (e: Exception) {
                    false
                }
            }
            withContext(Dispatchers.Main) {
                status = if (succeeded) "Conversão concluída no local selecionado" else "Não foi possível concluir a conversão"
                toast(status)
                pendingOperation = null
                pendingUris = emptyList()
            }
        }
    }


    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val operation = pendingOperation
        val selected = uris.orEmpty()
        if (operation != null && selected.isNotEmpty() && operation != ConversionOperation.CBZ_TO_PDF) {
            pendingUris = selected
            val extension = if (operation == ConversionOperation.IMAGES_TO_CBZ) "cbz" else "pdf"
            createDocumentLauncher.launch("pandora.${extension}")
        }
    }

    val documentPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && pendingOperation == ConversionOperation.CBZ_TO_PDF) {
            pendingUris = listOf(uri)
            createDocumentLauncher.launch("pandora.pdf")
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = "Conversor",
            onBack = { navController.popBackStack() }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Conversões locais, sem servidores externos",
                color = PandoraTextPrimary,
                style = MaterialTheme.typography.titleMedium
            )
            ConverterOption(
                icon = Icons.Filled.Image,
                title = "Imagens para PDF",
                description = "Selecione uma ou várias imagens e salve o PDF",
                onClick = {
                    pendingOperation = ConversionOperation.IMAGES_TO_PDF
                    imagePicker.launch(arrayOf("image/*"))
                }
            )
            ConverterOption(
                icon = Icons.Filled.Archive,
                title = "Imagens para CBZ",
                description = "Crie um compactado de páginas para leitura de quadrinhos",
                onClick = {
                    pendingOperation = ConversionOperation.IMAGES_TO_CBZ
                    imagePicker.launch(arrayOf("image/*"))
                }
            )
            ConverterOption(
                icon = Icons.Filled.Description,
                title = "CBZ para PDF",
                description = "Converta as imagens de um arquivo CBZ/ZIP",
                onClick = {
                    pendingOperation = ConversionOperation.CBZ_TO_PDF
                    documentPicker.launch(arrayOf("*/*"))
                }
            )
            HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
            Text(
                "PDF para imagens, áudio e vídeo ainda exigem renderizadores/codecs adicionais. Nenhuma conversão simulada é oferecida.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
            Text(status, color = PandoraGold, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ConverterOption(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(containerColor = PandoraSurface, contentColor = PandoraTextPrimary)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = PandoraGold)
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium)
                Text(description, color = PandoraTextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
