package com.pandora.app.modules.explorer

import android.content.Context
import android.content.Intent
import android.os.Environment
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.documentfile.provider.DocumentFile
import androidx.navigation.NavController
import com.pandora.app.navigation.RouteArgs
import com.pandora.app.data.PandoraStore
import com.pandora.app.engine.FileCategory
import com.pandora.app.engine.PandoraEngine
import com.pandora.app.services.ArchiveService
import com.pandora.app.services.DocumentFileOperations
import com.pandora.app.services.FileOperations
import com.pandora.app.services.FileSharing
import com.pandora.app.services.PermissionService
import com.pandora.app.services.StorageService
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraBronze
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraGoldAged
import com.pandora.app.sit.theme.PandoraGoldLight
import com.pandora.app.sit.theme.PandoraSurface
import com.pandora.app.sit.theme.PandoraSurfaceElevated
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class NameDialogMode { NONE, CREATE_FOLDER, RENAME }
private enum class TransferOperation { COPY, MOVE, COMPRESS, EXTRACT }

private fun extractArchive(context: Context, archive: File, destination: DocumentFile): Boolean {
    val temporary = File(context.cacheDir, "pandora_extract_${System.currentTimeMillis()}")
    return try {
        if (!temporary.exists() && !temporary.mkdirs()) return false
        ArchiveService.extractAll(archive, temporary)
        temporary.listFiles().orEmpty().all { entry ->
            DocumentFileOperations.copyTo(context, entry, destination)
        }
    } catch (e: Exception) {
        false
    } finally {
        FileOperations.deleteRecursively(temporary)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExplorerScreen(navController: NavController, path: String?) {
    val context = LocalContext.current
    val store = remember { PandoraStore(context) }
    val scope = rememberCoroutineScope()
    val startPath = path ?: Environment.getExternalStorageDirectory().absolutePath
    var currentDir by remember(path) { mutableStateOf(File(startPath)) }
    var allFiles by remember(path) { mutableStateOf<List<File>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var selectedPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var gridMode by remember { mutableStateOf(store.gridView) }
    var sortByName by remember { mutableStateOf(store.sortByName) }
    var showHidden by remember { mutableStateOf(store.showHiddenFiles) }
    var favoriteVersion by remember { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    var nameDialogMode by remember { mutableStateOf(NameDialogMode.NONE) }
    var nameInput by remember { mutableStateOf("") }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var propertiesFile by remember { mutableStateOf<File?>(null) }
    var pendingTransfer by remember { mutableStateOf<TransferOperation?>(null) }
    var selectionMenuOpen by remember { mutableStateOf(false) }
    var accessError by remember { mutableStateOf<String?>(null) }
    var selectionMode by remember(path) { mutableStateOf(false) }
    var sortDialogOpen by remember { mutableStateOf(false) }
    var filterDialogOpen by remember { mutableStateOf(false) }
    var filterCategory by remember(path) { mutableStateOf<FileCategory?>(null) }
    var transferFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    val searchFocusRequester = remember { FocusRequester() }

    fun toast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun refresh() {
        val directory = currentDir
        val error = when {
            !directory.exists() -> "A pasta não existe ou foi removida."
            !directory.canRead() -> "Sem permissão de leitura para esta pasta."
            directory.listFiles() == null -> "Não foi possível ler esta pasta."
            else -> null
        }
        accessError = error
        allFiles = if (error == null) StorageService.listFiles(directory) else emptyList()
    }

    LaunchedEffect(currentDir.absolutePath) {
        refresh()
    }

    val visibleFiles = remember(allFiles, query, showHidden, sortByName, filterCategory) {
        allFiles
            .filter { showHidden || !it.name.startsWith(".") }
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
            .filter { file ->
                file.isDirectory || filterCategory == null ||
                    PandoraEngine.identify(file).category == filterCategory
            }
            .sortedWith { first, second ->
                if (first.isDirectory != second.isDirectory) {
                    if (first.isDirectory) -1 else 1
                } else if (sortByName) {
                    first.name.compareTo(second.name, ignoreCase = true)
                } else {
                    second.lastModified().compareTo(first.lastModified())
                }
            }
    }
    val selectedFiles = remember(allFiles, selectedPaths) {
        allFiles.filter { selectedPaths.contains(it.absolutePath) }
    }
    val favoritePaths = remember(favoriteVersion) {
        store.favorites().map { it.path }.toSet()
    }

    fun navigateTo(directory: File) {
        navController.navigate(
            "explorer/${RouteArgs.encode(directory.absolutePath)}"
        )
    }

    fun toggleSelection(file: File) {
        selectionMode = true
        selectedPaths = if (selectedPaths.contains(file.absolutePath)) {
            selectedPaths - file.absolutePath
        } else {
            selectedPaths + file.absolutePath
        }
    }

    fun clearSelection() {
        selectedPaths = emptySet()
        selectionMode = false
    }

    fun openFile(file: File) {
        if (file.isDirectory) {
            navigateTo(file)
        } else if (!FileSharing.openView(context, file)) {
            toast("Não há um aplicativo compatível para abrir este arquivo")
        }
    }

    fun toggleFavorite(file: File) {
        store.toggleFavorite(file)
        favoriteVersion++
        toast(if (store.isFavorite(file.canonicalPath)) "Adicionado aos favoritos" else "Removido dos favoritos")
    }

    fun submitName() {
        try {
            when (nameDialogMode) {
                NameDialogMode.CREATE_FOLDER -> FileOperations.createFolder(currentDir, nameInput)
                NameDialogMode.RENAME -> {
                    val file = selectedFiles.singleOrNull()
                        ?: throw IllegalStateException("Selecione um item para renomear")
                    FileOperations.rename(file, nameInput)
                }
                NameDialogMode.NONE -> return
            }
            nameDialogMode = NameDialogMode.NONE
            selectedPaths = emptySet()
            selectionMode = false
            refresh()
        } catch (e: Exception) {
            toast(e.message ?: "Não foi possível concluir a operação")
        }
    }

    fun confirmDelete() {
        var failed = 0
        selectedFiles.forEach { file ->
            if (store.moveToTrash(file) == null) failed++
        }
        showDeleteConfirmation = false
        selectedPaths = emptySet()
        selectionMode = false
        refresh()
        toast(if (failed == 0) "Itens movidos para a lixeira" else "Alguns itens não puderam ser movidos")
    }

    val transferLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        val operation = pendingTransfer
        if (uri != null && operation != null) {
            val destination = DocumentFile.fromTreeUri(context, uri)
            val filesToTransfer = transferFiles
            pendingTransfer = null
            transferFiles = emptyList()
            if (destination == null) {
                toast("Pasta de destino inválida")
            } else {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                } catch (e: Exception) {
                }
                scope.launch {
                    val succeeded = withContext(Dispatchers.IO) {
                        when (operation) {
                            TransferOperation.COMPRESS -> {
                                try {
                                    val temporary = File(context.cacheDir, "pandora_archive_${System.currentTimeMillis()}.zip")
                                    ArchiveService.createZip(filesToTransfer, temporary)
                                    val folderName = currentDir.name.ifEmpty { "pandora" }
                                        .replace(Regex("[^a-zA-Z0-9._()-]"), "_")
                                    val archiveDestination = destination.createFile("application/zip", "$folderName.zip")
                                        ?: throw IllegalStateException("Não foi possível criar o ZIP")
                                    context.contentResolver.openOutputStream(archiveDestination.uri, "w")?.use { output ->
                                        temporary.inputStream().use { input -> input.copyTo(output) }
                                    } ?: throw IllegalStateException("Não foi possível escrever o ZIP")
                                    temporary.delete()
                                    true
                                } catch (e: Exception) {
                                    false
                                }
                            }
                            TransferOperation.EXTRACT -> {
                                val archive = filesToTransfer.singleOrNull()
                                archive != null && extractArchive(context, archive, destination)
                            }
                            else -> {
                                filesToTransfer.all { file ->
                                    if (operation == TransferOperation.COPY) {
                                        DocumentFileOperations.copyTo(context, file, destination)
                                    } else {
                                        DocumentFileOperations.moveTo(context, file, destination)
                                    }
                                }
                            }
                        }
                    }
                    withContext(Dispatchers.Main) {
                        toast(if (succeeded) "Transferência concluída" else "Alguns itens não puderam ser transferidos")
                        selectedPaths = emptySet()
                        selectionMode = false
                        refresh()
                    }
                }
            }
        } else {
            pendingTransfer = null
            transferFiles = emptyList()
        }
    }

    val safLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            PermissionService.saveTreeUri(context, uri)
            navController.navigate(
                "safExplorer/${RouteArgs.encode(uri.toString())}"
            )
        }
    }

    fun startTransfer(operation: TransferOperation, files: List<File>) {
        if (files.isEmpty()) return
        transferFiles = files
        pendingTransfer = operation
        transferLauncher.launch(null)
    }

    fun handleContextAction(action: ExplorerFileAction, file: File) {
        when (action) {
            ExplorerFileAction.OPEN -> openFile(file)
            ExplorerFileAction.EXTRACT -> startTransfer(TransferOperation.EXTRACT, listOf(file))
            ExplorerFileAction.COMPRESS -> startTransfer(TransferOperation.COMPRESS, listOf(file))
            ExplorerFileAction.SHARE -> {
                try {
                    if (!FileSharing.share(context, listOf(file))) {
                        toast("Não foi possível compartilhar")
                    }
                } catch (e: Exception) {
                    toast("Este local não permite compartilhamento pelo Pandora")
                }
            }
            ExplorerFileAction.COPY -> startTransfer(TransferOperation.COPY, listOf(file))
            ExplorerFileAction.MOVE -> startTransfer(TransferOperation.MOVE, listOf(file))
            ExplorerFileAction.RENAME -> {
                selectionMode = true
                selectedPaths = setOf(file.absolutePath)
                nameInput = file.name
                nameDialogMode = NameDialogMode.RENAME
            }
            ExplorerFileAction.PROPERTIES -> propertiesFile = file
            ExplorerFileAction.DELETE -> {
                selectionMode = true
                selectedPaths = setOf(file.absolutePath)
                showDeleteConfirmation = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PandoraBackground)
    ) {
        Box {
            PandoraHeader(
                title = "PANDORA",
                subtitle = currentDir.name.ifEmpty { currentDir.absolutePath },
                onBack = {
                    val parent = currentDir.parentFile
                    if (parent != null) navigateTo(parent) else navController.popBackStack()
                },
                onMenu = { menuOpen = true }
            )
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 56.dp)
            ) {
                DropdownMenuItem(
                    text = { Text("Pesquisar") },
                    onClick = {
                        menuOpen = false
                        searchFocusRequester.requestFocus()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Ordenar por") },
                    onClick = {
                        menuOpen = false
                        sortDialogOpen = true
                    }
                )
                DropdownMenuItem(
                    text = { Text(if (gridMode) "Modo lista" else "Modo grade") },
                    onClick = {
                        gridMode = !gridMode
                        store.gridView = gridMode
                        menuOpen = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Filtros") },
                    onClick = {
                        menuOpen = false
                        filterDialogOpen = true
                    }
                )
                DropdownMenuItem(
                    text = { Text("Selecionar") },
                    onClick = {
                        selectionMode = true
                        menuOpen = false
                    }
                )
                DropdownMenuItem(
                    text = { Text("Nova pasta") },
                    onClick = {
                        menuOpen = false
                        nameInput = ""
                        nameDialogMode = NameDialogMode.CREATE_FOLDER
                    }
                )
                DropdownMenuItem(
                    text = { Text("Atualizar") },
                    onClick = {
                        menuOpen = false
                        refresh()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Abrir pasta protegida (SAF)") },
                    onClick = {
                        menuOpen = false
                        safLauncher.launch(null)
                    }
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(searchFocusRequester)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            placeholder = { Text("Pesquisar nesta pasta") },
            singleLine = true,
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Limpar pesquisa")
                    }
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            IconButton(onClick = { sortDialogOpen = true }) {
                Icon(Icons.Filled.SortByAlpha, contentDescription = "Ordenar", tint = PandoraGold)
            }
            IconButton(onClick = {
                gridMode = !gridMode
                store.gridView = gridMode
            }) {
                Icon(
                    if (gridMode) Icons.AutoMirrored.Filled.List else Icons.Filled.GridView,
                    contentDescription = "Alterar visualização",
                    tint = PandoraGold
                )
            }
            IconButton(onClick = {
                nameInput = ""
                nameDialogMode = NameDialogMode.CREATE_FOLDER
            }) {
                Icon(Icons.Filled.CreateNewFolder, contentDescription = "Nova pasta", tint = PandoraGold)
            }
            IconButton(onClick = {
                selectionMode = true
                selectedPaths = if (selectedPaths.size == visibleFiles.size) {
                    emptySet()
                } else {
                    visibleFiles.map { it.absolutePath }.toSet()
                }
            }) {
                Icon(Icons.Filled.SelectAll, contentDescription = "Selecionar", tint = PandoraGold)
            }
        }
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)

        if (visibleFiles.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = accessError ?: if (query.isBlank()) "Pasta vazia" else "Nenhum item encontrado",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PandoraTextSecondary
                    )
                    if (accessError != null) {
                        TextButton(onClick = { safLauncher.launch(null) }) {
                            Text("Abrir pasta protegida (SAF)")
                        }
                    }
                }
            }
        } else if (gridMode) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                contentPadding = PaddingValues(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                gridItems(visibleFiles, key = { it.absolutePath }) { file ->
                    FileGridItem(
                        file = file,
                        selected = selectedPaths.contains(file.absolutePath),
                        selectionMode = selectionMode,
                        favorite = favoritePaths.contains(file.canonicalPath),
                        onClick = { openFile(file) },
                        onLongClick = { toggleSelection(file) },
                        onToggleSelect = { toggleSelection(file) },
                        onFavorite = { toggleFavorite(file) },
                        onContextAction = { action -> handleContextAction(action, file) }
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                listItems(visibleFiles, key = { it.absolutePath }) { file ->
                    FileListItem(
                        file = file,
                        selected = selectedPaths.contains(file.absolutePath),
                        selectionMode = selectionMode,
                        favorite = favoritePaths.contains(file.canonicalPath),
                        onClick = { openFile(file) },
                        onLongClick = { toggleSelection(file) },
                        onToggleSelect = { toggleSelection(file) },
                        onFavorite = { toggleFavorite(file) },
                        onContextAction = { action -> handleContextAction(action, file) }
                    )
                    HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                }
            }
        }

        if (selectionMode) {
            HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
            Box(modifier = Modifier.background(PandoraSurface)) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${selectedFiles.size} item(ns) selecionado(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = PandoraTextSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { clearSelection() }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancelar seleção", tint = PandoraGold)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SelectionAction(
                            Icons.Filled.ContentCopy,
                            "Copiar",
                            enabled = selectedFiles.isNotEmpty()
                        ) { startTransfer(TransferOperation.COPY, selectedFiles) }
                        SelectionAction(
                            Icons.Filled.Folder,
                            "Mover",
                            enabled = selectedFiles.isNotEmpty()
                        ) { startTransfer(TransferOperation.MOVE, selectedFiles) }
                        SelectionAction(
                            Icons.Filled.Delete,
                            "Excluir",
                            enabled = selectedFiles.isNotEmpty()
                        ) { showDeleteConfirmation = true }
                        SelectionAction(
                            Icons.Filled.Edit,
                            "Renomear",
                            enabled = selectedFiles.size == 1
                        ) {
                            nameInput = selectedFiles.first().name
                            nameDialogMode = NameDialogMode.RENAME
                        }
                        IconButton(onClick = { selectionMenuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Mais", tint = PandoraGold)
                        }
                        DropdownMenu(
                            expanded = selectionMenuOpen,
                            onDismissRequest = { selectionMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Compactar em ZIP") },
                                enabled = selectedFiles.isNotEmpty(),
                                onClick = {
                                    selectionMenuOpen = false
                                    startTransfer(TransferOperation.COMPRESS, selectedFiles)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Compartilhar") },
                                enabled = selectedFiles.isNotEmpty(),
                                onClick = {
                                    selectionMenuOpen = false
                                    try {
                                        FileSharing.share(context, selectedFiles)
                                    } catch (e: Exception) {
                                        toast("Este local não permite compartilhamento")
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Favoritar") },
                                enabled = selectedFiles.isNotEmpty(),
                                onClick = {
                                    selectionMenuOpen = false
                                    selectedFiles.forEach { store.addFavorite(it) }
                                    favoriteVersion++
                                    clearSelection()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Propriedades") },
                                enabled = selectedFiles.size == 1,
                                onClick = {
                                    selectionMenuOpen = false
                                    propertiesFile = selectedFiles.first()
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (sortDialogOpen) {
        AlertDialog(
            onDismissRequest = { sortDialogOpen = false },
            title = { Text("Ordenar por") },
            text = {
                Column {
                    listOf(true to "Nome", false to "Data").forEach { (name, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    sortByName = name
                                    store.sortByName = name
                                    sortDialogOpen = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = sortByName == name,
                                onClick = {
                                    sortByName = name
                                    store.sortByName = name
                                    sortDialogOpen = false
                                }
                            )
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { sortDialogOpen = false }) { Text("Fechar") }
            }
        )
    }

    if (filterDialogOpen) {
        val filters = listOf<Pair<FileCategory?, String>>(
            null to "Todos",
            FileCategory.IMAGE to "Imagens",
            FileCategory.VIDEO to "Vídeos",
            FileCategory.AUDIO to "Músicas",
            FileCategory.DOCUMENT to "Documentos",
            FileCategory.ARCHIVE to "Compactados"
        )
        AlertDialog(
            onDismissRequest = { filterDialogOpen = false },
            title = { Text("Filtros") },
            text = {
                Column {
                    filters.forEach { (category, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { filterCategory = category }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = filterCategory == category,
                                onClick = { filterCategory = category }
                            )
                            Text(label, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = showHidden,
                            onCheckedChange = {
                                showHidden = it
                                store.showHiddenFiles = it
                            }
                        )
                        Text(
                            "Mostrar arquivos ocultos",
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { filterDialogOpen = false }) { Text("Aplicar") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        filterCategory = null
                        filterDialogOpen = false
                    }
                ) { Text("Limpar") }
            }
        )
    }

    if (nameDialogMode != NameDialogMode.NONE) {
        AlertDialog(
            onDismissRequest = { nameDialogMode = NameDialogMode.NONE },
            title = {
                Text(if (nameDialogMode == NameDialogMode.CREATE_FOLDER) "Nova pasta" else "Renomear item")
            },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    placeholder = { Text("Nome") }
                )
            },
            confirmButton = {
                TextButton(onClick = { submitName() }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { nameDialogMode = NameDialogMode.NONE }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Mover para a lixeira?") },
            text = { Text("${selectedFiles.size} item(ns) serão movidos para a lixeira do Pandora.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete() }) { Text("Mover") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancelar") }
            }
        )
    }

    propertiesFile?.let { file ->
        val info = PandoraEngine.identifyWithSignature(file)
        AlertDialog(
            onDismissRequest = { propertiesFile = null },
            title = { Text(file.name) },
            text = {
                Column {
                    Text("Tipo: ${info.category.name.lowercase()}")
                    Text("Tamanho: ${if (file.isDirectory) "Pasta" else StorageService.formatBytes(file.length())}")
                    Text("Local: ${file.absolutePath}")
                    Text("Modificado: ${java.text.DateFormat.getDateTimeInstance().format(java.util.Date(file.lastModified()))}")
                }
            },
            confirmButton = {
                TextButton(onClick = { propertiesFile = null }) { Text("Fechar") }
            }
        )
    }
}

@Composable
private fun SelectionAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick, enabled = enabled) {
            Icon(icon, contentDescription = label, tint = if (enabled) PandoraGold else PandoraTextSecondary)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) PandoraTextPrimary else PandoraTextSecondary,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileListItem(
    file: File,
    selected: Boolean,
    selectionMode: Boolean,
    favorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onFavorite: () -> Unit,
    onContextAction: (ExplorerFileAction) -> Unit
) {
    val info = remember(file) { PandoraEngine.identify(file) }
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (selected) PandoraSurfaceElevated else PandoraBackground)
                .combinedClickable(
                    onClick = { if (selectionMode) onToggleSelect() else onClick() },
                    onLongClick = onLongClick
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
            }
            ExplorerFileThumbnail(file = file, modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PandoraTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (file.isDirectory) {
                        "Pasta"
                    } else {
                        "${StorageService.formatBytes(file.length())} • ${info.category.name.lowercase()}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = PandoraTextSecondary
                )
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = PandoraGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = "Opções", tint = PandoraTextSecondary)
            }
        }
        ExplorerFileContextMenu(
            file = file,
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            onAction = onContextAction
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileGridItem(
    file: File,
    selected: Boolean,
    selectionMode: Boolean,
    favorite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onFavorite: () -> Unit,
    onContextAction: (ExplorerFileAction) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box {
        Column(
            modifier = Modifier
                .padding(4.dp)
                .background(if (selected) PandoraSurfaceElevated else PandoraSurface)
                .combinedClickable(
                    onClick = { if (selectionMode) onToggleSelect() else onClick() },
                    onLongClick = onLongClick
                )
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (selectionMode) {
                    Checkbox(checked = selected, onCheckedChange = { onToggleSelect() })
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                IconButton(onClick = onFavorite, modifier = Modifier.size(32.dp)) {
                    Icon(
                        if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorito",
                        tint = PandoraGold,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Filled.MoreVert,
                        contentDescription = "Opções",
                        tint = PandoraTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            ExplorerFileThumbnail(
                file = file,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodySmall,
                color = PandoraTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        ExplorerFileContextMenu(
            file = file,
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            onAction = onContextAction
        )
    }
}
