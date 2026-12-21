package com.pandora.app.modules.library

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.pandora.app.services.ArchiveService
import com.pandora.app.services.FileOperations
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ComicReaderScreen(file: File, navController: NavController) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("comic_progress", Context.MODE_PRIVATE) }
    val progressKey = file.absolutePath
    var pages by remember { mutableStateOf<List<File>>(emptyList()) }
    var currentPage by remember { mutableStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(file) {
        loading = true
        error = null
        val loaded = withContext(Dispatchers.IO) {
            try {
                val cache = File(context.cacheDir, "comic_${file.absolutePath.hashCode()}")
                FileOperations.deleteRecursively(cache)
                if (!cache.mkdirs()) throw IllegalStateException("Não foi possível preparar o leitor")
                ArchiveService.entries(file)
                    .filter { !it.directory && File(it.name).extension.lowercase() in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp") }
                    .map { entry -> ArchiveService.extractEntry(file, entry.name, cache) }
            } catch (e: Exception) {
                emptyList()
            }
        }
        pages = loaded
        if (loaded.isEmpty()) {
            error = "Nenhuma imagem compatível foi encontrada no CBZ"
        } else {
            currentPage = preferences.getInt(progressKey, 0).coerceIn(0, loaded.lastIndex)
        }
        loading = false
    }

    LaunchedEffect(currentPage, pages) {
        if (pages.isNotEmpty()) {
            preferences.edit().putInt(progressKey, currentPage).apply()
        }
    }

    val safePage = if (pages.isEmpty()) 0 else currentPage.coerceIn(0, pages.lastIndex)

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = file.name,
            onBack = { navController.popBackStack() }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PandoraGold)
            }
        } else if (error != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(error ?: "Erro ao abrir", color = PandoraTextSecondary)
            }
        } else {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AsyncImage(
                    model = pages[safePage],
                    contentDescription = "Página ${safePage + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { currentPage = safePage - 1 }, enabled = safePage > 0) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Página anterior", tint = PandoraGold)
                }
                Text(
                    "${safePage + 1} / ${pages.size}",
                    color = PandoraTextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
                IconButton(onClick = { currentPage = safePage + 1 }, enabled = safePage < pages.lastIndex) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Próxima página", tint = PandoraGold)
                }
            }
            Text(
                "Progresso salvo automaticamente • CBR requer biblioteca RAR",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}
