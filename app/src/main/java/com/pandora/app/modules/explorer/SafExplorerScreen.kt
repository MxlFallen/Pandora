package com.pandora.app.modules.explorer

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.pandora.app.engine.PandoraEngine
import com.pandora.app.services.DocumentFileOperations
import com.pandora.app.services.FileSharing
import com.pandora.app.services.PermissionService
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

private enum class SafDialogMode { NONE, CREATE_FOLDER, RENAME, DELETE }

@Composable
fun SafExplorerScreen(rootUri: String, navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uri = remember(rootUri) { Uri.parse(rootUri) }
    val root = remember(uri) { DocumentFile.fromTreeUri(context, uri) }
    var history by remember(rootUri) { mutableStateOf<List<DocumentFile>>(emptyList()) }
    val currentDirectory = history.lastOrNull() ?: root
    var entries by remember { mutableStateOf<List<DocumentFile>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var dialogMode by remember { mutableStateOf(SafDialogMode.NONE) }
    var dialogFile by remember { mutableStateOf<DocumentFile?>(null) }
    var nameInput by remember { mutableStateOf("") }
    var pendingFile by remember { mutableStateOf<DocumentFile?>(null) }
    var pendingMove by remember { mutableStateOf(false) }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun refresh() {
        val directory = currentDirectory
        if (directory == null) {
            error = "A pasta não está mais autorizada. Abra-a novamente pelas Configurações."
            return
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    directory.listFiles().orEmpty()
                        .sortedWith { first, second ->
                            if (first.isDirectory != second.isDirectory) {
                                if (first.isDirectory) -1 else 1
                            } else {
                                first.name.orEmpty().lowercase().compareTo(second.name.orEmpty().lowercase())
                            }
                        }
                }
            }
            result.onSuccess { entries = it; error = null }
                .onFailure { error = "Não foi possível ler a pasta. Verifique a permissão SAF." }
        }
    }

    LaunchedEffect(rootUri) {
        PermissionService.saveTreeUri(context, uri)
    }
    LaunchedEffect(currentDirectory?.uri.toString()) {
        refresh()
    }

    val destinationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { destinationUri ->
        val source = pendingFile
        val move = pendingMove
        pendingFile = null
        if (destinationUri == null || source == null) return@rememberLauncherForActivityResult
        val destination = DocumentFile.fromTreeUri(context, destinationUri)
        if (destination == null) {
            toast("Pasta de destino inválida")
            return@rememberLauncherForActivityResult
        }
        PermissionService.saveTreeUri(context, destinationUri)
        scope.launch {
            val succeeded = withContext(Dispatchers.IO) {
                if (move) DocumentFileOperations.moveTo(context, source, destination)
                else DocumentFileOperations.copyTo(context, source, destination)
            }
            withContext(Dispatchers.Main) {
                toast(if (succeeded) "Operação concluída" else "Não foi possível concluir a operação")
                refresh()
            }
        }
    }

    fun openFile(file: DocumentFile) {
        if (file.isDirectory) {
            history = history + file
            return
        }
        val mimeType = context.contentResolver.getType(file.uri)
            ?: PandoraEngine.identify(File(file.name.orEmpty())).mimeType
            ?: "*/*"
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(file.uri, mimeType)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (e: Exception) {
            toast("Não há um aplicativo compatível")
        }
    }

    fun submitDialog() {
        val directory = currentDirectory
        try {
            when (dialogMode) {
                SafDialogMode.CREATE_FOLDER -> {
                    if (directory == null || !directory.canWrite()) throw IllegalStateException("Pasta sem permissão de escrita")
                    directory.createDirectory(nameInput.trim()) ?: throw IllegalStateException("Não foi possível criar a pasta")
                }
                SafDialogMode.RENAME -> {
                    val file = dialogFile ?: throw IllegalStateException("Nenhum item selecionado")
                    if (!file.canWrite() || !file.renameTo(nameInput.trim())) throw IllegalStateException("Não foi possível renomear")
                }
                SafDialogMode.DELETE -> {
                    val file = dialogFile ?: throw IllegalStateException("Nenhum item selecionado")
                    if (!file.delete()) throw IllegalStateException("Não foi possível excluir")
                }
                SafDialogMode.NONE -> return
            }
            dialogMode = SafDialogMode.NONE
            dialogFile = null
            refresh()
        } catch (e: Exception) {
            toast(e.message ?: "Não foi possível concluir a operação")
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = currentDirectory?.name ?: "Pasta protegida",
            onBack = {
                if (history.isNotEmpty()) history = history.dropLast(1) else navController.popBackStack()
            }
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            placeholder = { Text("Pesquisar nesta pasta") },
            singleLine = true
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(onClick = {
                nameInput = ""
                dialogFile = null
                dialogMode = SafDialogMode.CREATE_FOLDER
            }) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = PandoraGold)
                Text("Nova pasta", modifier = Modifier.padding(start = 6.dp))
            }
            TextButton(onClick = { refresh() }) { Text("Atualizar") }
        }
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        if (error != null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error ?: "Erro de acesso", color = PandoraTextSecondary)
                    TextButton(onClick = { navController.popBackStack() }) { Text("Voltar") }
                }
            }
        } else {
            val visibleEntries = entries.filter { query.isBlank() || it.name.orEmpty().contains(query, ignoreCase = true) }
            if (visibleEntries.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Pasta vazia ou nenhum item encontrado", color = PandoraTextSecondary)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(visibleEntries, key = { it.uri.toString() }) { file ->
                        SafFileItem(
                            file = file,
                            onOpen = { openFile(file) },
                            onShare = {
                                if (!FileSharing.shareUris(context, listOf(file.uri))) toast("Não foi possível compartilhar")
                            },
                            onCopy = {
                                pendingFile = file
                                pendingMove = false
                                destinationLauncher.launch(null)
                            },
                            onMove = {
                                pendingFile = file
                                pendingMove = true
                                destinationLauncher.launch(null)
                            },
                            onRename = {
                                dialogFile = file
                                nameInput = file.name.orEmpty()
                                dialogMode = SafDialogMode.RENAME
                            },
                            onDelete = {
                                dialogFile = file
                                dialogMode = SafDialogMode.DELETE
                            }
                        )
                        HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                    }
                }
            }
        }
        Text(
            "Acesso SAF • permissões podem ser revogadas nas Configurações",
            color = PandoraTextSecondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }

    if (dialogMode != SafDialogMode.NONE) {
        AlertDialog(
            onDismissRequest = { dialogMode = SafDialogMode.NONE },
            title = {
                Text(
                    when (dialogMode) {
                        SafDialogMode.CREATE_FOLDER -> "Nova pasta"
                        SafDialogMode.RENAME -> "Renomear item"
                        SafDialogMode.DELETE -> "Excluir item?"
                        SafDialogMode.NONE -> ""
                    }
                )
            },
            text = {
                if (dialogMode == SafDialogMode.DELETE) {
                    Text("O item será removido da pasta autorizada.")
                } else {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        placeholder = { Text("Nome") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { submitDialog() }) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { dialogMode = SafDialogMode.NONE }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SafFileItem(
    file: DocumentFile,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (file.isDirectory) Icons.Filled.Folder else Icons.Filled.Info,
            contentDescription = null,
            tint = PandoraGold,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(file.name.orEmpty(), color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Text(
                if (file.isDirectory) "Pasta" else StorageService.formatBytes(file.length()),
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Opções", tint = PandoraTextSecondary)
            }
            androidx.compose.material3.DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                androidx.compose.material3.DropdownMenuItem(text = { Text("Abrir") }, onClick = { menuOpen = false; onOpen() })
                androidx.compose.material3.DropdownMenuItem(text = { Text("Compartilhar") }, onClick = { menuOpen = false; onShare() })
                androidx.compose.material3.DropdownMenuItem(text = { Text("Copiar para...") }, onClick = { menuOpen = false; onCopy() })
                androidx.compose.material3.DropdownMenuItem(text = { Text("Mover para...") }, onClick = { menuOpen = false; onMove() })
                androidx.compose.material3.DropdownMenuItem(text = { Text("Renomear") }, onClick = { menuOpen = false; onRename() })
                androidx.compose.material3.DropdownMenuItem(text = { Text("Excluir") }, onClick = { menuOpen = false; onDelete() })
            }
        }
    }
}
