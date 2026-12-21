package com.pandora.app.modules.shared

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as listItems
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.pandora.app.navigation.RouteArgs
import com.pandora.app.data.PandoraStore
import com.pandora.app.engine.FileCategory
import com.pandora.app.engine.PandoraEngine
import com.pandora.app.services.FileSharing
import com.pandora.app.services.MediaLibrary
import com.pandora.app.services.StorageService
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraGoldAged
import com.pandora.app.sit.theme.PandoraSurface
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun MediaBrowserScreen(
    title: String,
    navController: NavController,
    categories: Set<FileCategory>,
    extensions: Set<String> = emptySet(),
    showThumbnails: Boolean = false,
    onOpen: ((Context, File) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val store = remember { PandoraStore(context) }
    var files by remember { mutableStateOf<List<File>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var favoriteVersion by remember { mutableStateOf(0) }
    var roots by remember { mutableStateOf(StorageService.getStorageFiles(context)) }

    LaunchedEffect(roots) {
        loading = true
        files = withContext(Dispatchers.IO) {
            MediaLibrary.scan(roots, categories, extensions)
        }
        loading = false
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                roots = StorageService.getStorageFiles(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val visibleFiles = remember(files, query) {
        files.filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
    }
    val favoritePaths = remember(favoriteVersion) { store.favorites().map { it.path }.toSet() }

    fun open(file: File) {
        if (onOpen != null) {
            onOpen(context, file)
            return
        }
        when (PandoraEngine.identifyWithSignature(file).category) {
            FileCategory.IMAGE -> navController.navigate(
                "image/${RouteArgs.encode(file.absolutePath)}"
            )
            FileCategory.VIDEO -> navController.navigate(
                "videoPlayer/${RouteArgs.encode(file.absolutePath)}"
            )
            FileCategory.AUDIO -> navController.navigate(
                "musicPlayer/${RouteArgs.encode(file.absolutePath)}"
            )
            FileCategory.COMIC -> {
                if (file.extension.equals("cbz", ignoreCase = true)) {
                    navController.navigate(
                        "comicReader/${RouteArgs.encode(file.absolutePath)}"
                    )
                } else {
                    Toast.makeText(context, "CBR requer uma biblioteca RAR adicional", Toast.LENGTH_SHORT).show()
                }
            }
            else -> if (!FileSharing.openView(context, file)) {
                Toast.makeText(context, "Não há um aplicativo compatível", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = title,
            onBack = { navController.popBackStack() }
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            placeholder = { Text("Pesquisar em ${title.lowercase()}") },
            singleLine = true
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PandoraGold)
            }
        } else if (visibleFiles.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Nenhum arquivo encontrado", color = PandoraTextSecondary)
                    Text(
                        "Verifique as permissões de armazenamento e a pasta principal.",
                        color = PandoraTextSecondary,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        } else if (showThumbnails) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 140.dp),
                contentPadding = PaddingValues(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                gridItems(visibleFiles, key = { it.absolutePath }) { file ->
                    MediaGridItem(
                        file = file,
                        favorite = favoritePaths.contains(file.canonicalPath),
                        onClick = { open(file) },
                        onFavorite = {
                            store.toggleFavorite(file)
                            favoriteVersion++
                        }
                    )
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                listItems(visibleFiles, key = { it.absolutePath }) { file ->
                    MediaListItem(
                        file = file,
                        favorite = favoritePaths.contains(file.canonicalPath),
                        onClick = { open(file) },
                        onFavorite = {
                            store.toggleFavorite(file)
                            favoriteVersion++
                        }
                    )
                    HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                }
            }
        }
        Text(
            text = "${visibleFiles.size} arquivo(s) • armazenamento interno e removível",
            color = PandoraTextSecondary,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MediaGridItem(file: File, favorite: Boolean, onClick: () -> Unit, onFavorite: () -> Unit) {
    Column(
        modifier = Modifier
            .padding(4.dp)
            .background(PandoraSurface)
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (PandoraEngine.identify(file).category == FileCategory.IMAGE) {
                AsyncImage(
                    model = file,
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .size(120.dp)
                        .background(PandoraBackground)
                )
            } else {
                Icon(
                    Icons.Filled.Image,
                    contentDescription = null,
                    tint = PandoraGoldAged,
                    modifier = Modifier.size(48.dp).align(Alignment.Center)
                )
            }
            IconButton(onClick = onFavorite, modifier = Modifier.align(Alignment.TopEnd).size(32.dp)) {
                Icon(
                    if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorito",
                    tint = PandoraGold,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            file.name,
            color = PandoraTextPrimary,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun MediaListItem(file: File, favorite: Boolean, onClick: () -> Unit, onFavorite: () -> Unit) {
    val info = remember(file) { PandoraEngine.identify(file) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        Icon(
            imageVector = when (info.category) {
                FileCategory.IMAGE -> Icons.Filled.Image
                FileCategory.VIDEO, FileCategory.AUDIO -> Icons.Filled.PlayCircle
                else -> Icons.Filled.Info
            },
            contentDescription = null,
            tint = PandoraGoldAged,
            modifier = Modifier.size(24.dp)
        )
        Column(modifier = Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(file.name, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            Text(
                "${StorageService.formatBytes(file.length())} • ${info.category.name.lowercase()}",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Favorito",
                tint = PandoraGold
            )
        }
    }
}
