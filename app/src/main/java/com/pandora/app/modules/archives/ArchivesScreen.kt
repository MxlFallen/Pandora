package com.pandora.app.modules.archives

import android.content.Intent
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.navigation.NavController
import com.pandora.app.engine.FileCategory
import com.pandora.app.services.ArchiveEntryInfo
import com.pandora.app.services.ArchiveService
import com.pandora.app.services.DocumentFileOperations
import com.pandora.app.services.FileOperations
import com.pandora.app.services.FileSharing
import com.pandora.app.services.MediaLibrary
import com.pandora.app.services.StorageService
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ArchivesScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val root = remember { Environment.getExternalStorageDirectory() }
    var archives by remember { mutableStateOf<List<File>>(emptyList()) }
    var selectedArchive by remember { mutableStateOf<File?>(null) }
    var entries by remember { mutableStateOf<List<ArchiveEntryInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var pendingEntry by remember { mutableStateOf<ArchiveEntryInfo?>(null) }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun loadArchives() {
        loading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                MediaLibrary.scan(
                    root,
                    setOf(FileCategory.ARCHIVE),
                    setOf("zip", "cbz", "rar", "7z", "tar", "gz")
                )
            }
            archives = result
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadArchives()
    }

    fun openArchive(archive: File) {
        if (archive.extension.lowercase() !in setOf("zip", "cbz")) {
            toast("Leitura interna disponível para ZIP/CBZ; RAR, 7z, TAR e GZ requerem bibliotecas adicionais")
            return
        }
        scope.launch {
            loading = true
            try {
                val result = withContext(Dispatchers.IO) { ArchiveService.entries(archive) }
                entries = result
                selectedArchive = archive
            } catch (e: Exception) {
                toast(e.message ?: "Não foi possível ler o compactado")
            } finally {
                loading = false
            }
        }
    }

    val extractLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val archive = selectedArchive
        val entry = pendingEntry
        pendingEntry = null
        if (uri == null || archive == null || entry == null) return@rememberLauncherForActivityResult
        val destination = DocumentFile.fromTreeUri(context, uri) ?: return@rememberLauncherForActivityResult
        scope.launch {
            val succeeded = withContext(Dispatchers.IO) {
                try {
                    val temporary = File(context.cacheDir, "pandora_extract_${archive.name.hashCode()}")
                    val extracted = ArchiveService.extractEntry(archive, entry.name, temporary)
                    DocumentFileOperations.copyTo(context, extracted, destination)
                } catch (e: Exception) {
                    false
                }
            }
            withContext(Dispatchers.Main) {
                toast(if (succeeded) "Item extraído" else "Não foi possível extrair o item")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = selectedArchive?.name ?: "Compactados",
            onBack = {
                if (selectedArchive != null) {
                    selectedArchive = null
                    entries = emptyList()
                } else {
                    navController.popBackStack()
                }
            }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PandoraGold)
            }
        } else if (selectedArchive == null) {
            if (archives.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Nenhum compactado encontrado", color = PandoraTextSecondary)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(archives, key = { it.absolutePath }) { archive ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { openArchive(archive) }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Archive, contentDescription = null, tint = PandoraGold)
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(archive.name, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${StorageService.formatBytes(archive.length())} • ${archive.extension.uppercase()}",
                                    color = PandoraTextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Icon(Icons.Filled.Info, contentDescription = null, tint = PandoraTextSecondary)
                        }
                        HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                    }
                }
            }
            Text(
                "ZIP e CBZ são lidos nativamente. Outros formatos exigem bibliotecas específicas.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp)
            )
        } else {
            val archive = selectedArchive!!
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    scope.launch {
                        val result = withContext(Dispatchers.IO) {
                            try {
                                val parent = archive.parentFile
                                    ?: throw IllegalStateException("Pasta de origem não encontrada")
                                val destination = FileOperations.uniqueFile(
                                    parent,
                                    archive.nameWithoutExtension
                                )
                                if (!destination.mkdirs()) throw IllegalStateException("Não foi possível criar a pasta")
                                val count = ArchiveService.extractAll(archive, destination)
                                count to destination
                            } catch (e: Exception) {
                                null
                            }
                        }
                        if (result == null) {
                            toast("Não foi possível extrair o compactado")
                        } else {
                            toast("${result.first} arquivo(s) extraído(s) em ${result.second.path}")
                        }
                    }
                }) { Text("Extrair tudo") }
            }
            if (entries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Compactado vazio", color = PandoraTextSecondary)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(entries, key = { it.name }) { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                if (entry.directory) Icons.Filled.Folder else Icons.Filled.Archive,
                                contentDescription = null,
                                tint = PandoraGold
                            )
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
                                Text(entry.name, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    if (entry.directory) "Pasta" else StorageService.formatBytes(entry.size),
                                    color = PandoraTextSecondary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (!entry.directory) {
                                IconButton(onClick = {
                                    scope.launch {
                                        val extracted = withContext(Dispatchers.IO) {
                                            try {
                                                val temporary = File(context.cacheDir, "pandora_open_${archive.name.hashCode()}")
                                                ArchiveService.extractEntry(archive, entry.name, temporary)
                                            } catch (e: Exception) {
                                                null
                                            }
                                        }
                                        val opened = extracted?.let { file ->
                                            withContext(Dispatchers.Main) { FileSharing.openView(context, file) }
                                        } ?: false
                                        if (!opened) toast("Não foi possível abrir esta entrada")
                                    }
                                }) {
                                    Icon(Icons.Filled.Info, contentDescription = "Abrir", tint = PandoraGold)
                                }
                            }
                            IconButton(onClick = {
                                pendingEntry = entry
                                extractLauncher.launch(null)
                            }) {
                                Icon(Icons.Filled.Folder, contentDescription = "Extrair para pasta", tint = PandoraGold)
                            }
                        }
                        HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                    }
                }
            }
        }
    }
}
