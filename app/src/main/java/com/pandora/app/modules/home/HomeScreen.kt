package com.pandora.app.modules.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SdCard
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import com.pandora.app.navigation.RouteArgs
import com.pandora.app.navigation.PandoraRoute
import com.pandora.app.services.StorageInfo
import com.pandora.app.services.StorageService
import com.pandora.app.sit.components.PandoraCard
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.components.PandoraModuleCard
import com.pandora.app.sit.components.PandoraSectionTitle
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraSurface
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary

data class ModuleItem(
    val label: String,
    val icon: ImageVector,
    val route: PandoraRoute
)

val modulesList = listOf(
    ModuleItem("Galeria", Icons.Filled.PhotoLibrary, PandoraRoute.Gallery),
    ModuleItem("Biblioteca", Icons.AutoMirrored.Filled.LibraryBooks, PandoraRoute.Library),
    ModuleItem("Música", Icons.Filled.PlayCircle, PandoraRoute.Music),
    ModuleItem("Imagens", Icons.Filled.Image, PandoraRoute.Images),
    ModuleItem("Vídeo", Icons.Filled.PlayCircle, PandoraRoute.Video),
    ModuleItem("Conversor", Icons.Filled.Sync, PandoraRoute.Converter),
    ModuleItem("Compactados", Icons.Filled.Archive, PandoraRoute.Archives),
    ModuleItem("Aplicativos", Icons.Filled.Smartphone, PandoraRoute.Apps),
    ModuleItem("Nuvem", Icons.Filled.Cloud, PandoraRoute.Cloud),
    ModuleItem("Compartilhamento", Icons.Filled.Share, PandoraRoute.Share),
    ModuleItem("Acesso remoto", Icons.Filled.AccountCircle, PandoraRoute.Remote)
)

@Composable
fun HomeScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var storages by remember { mutableStateOf<List<StorageInfo>>(emptyList()) }

    fun refreshStorages() {
        storages = StorageService.getAllStorages(context)
    }

    LaunchedEffect(context) {
        refreshStorages()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshStorages()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PandoraBackground)
    ) {
        PandoraHeader()

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                storages.forEach { storage ->
                    StorageCard(
                        storage = storage,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            navController.navigate(
                                "explorer/${RouteArgs.encode(storage.path)}"
                            )
                        }
                    )
                }
            }

            HorizontalDivider(
                color = PandoraBorder,
                thickness = 0.5.dp,
                modifier = Modifier.padding(vertical = 8.dp)
            )

            PandoraSectionTitle("MÓDULOS")

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.height(280.dp)
            ) {
                items(modulesList) { module ->
                    PandoraModuleCard(
                        label = module.label,
                        icon = module.icon,
                        onClick = { navController.navigate(module.route.route) }
                    )
                }
            }
        }

        PandoraBottomBar(navController = navController)
    }
}

@Composable
fun StorageCard(
    storage: StorageInfo,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    PandoraCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (storage.isPrimary) Icons.Filled.SdStorage else Icons.Filled.SdCard,
                    contentDescription = null,
                    tint = PandoraGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = storage.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = PandoraTextPrimary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (storage.isAvailable) {
                Text(
                    text = "Livre: ${StorageService.formatBytes(storage.freeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PandoraTextSecondary
                )
                Text(
                    text = "Total: ${StorageService.formatBytes(storage.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PandoraTextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { storage.usagePercent() / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = PandoraGold,
                    trackColor = PandoraSurface
                )
                Text(
                    text = "${"%.1f".format(storage.usagePercent())}% usado",
                    style = MaterialTheme.typography.bodySmall,
                    color = PandoraTextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            } else {
                Text(
                    text = "Não detectado",
                    style = MaterialTheme.typography.bodySmall,
                    color = PandoraTextSecondary
                )
            }
        }
    }
}

@Composable
fun PandoraBottomBar(navController: NavController) {
    NavigationBar(
        containerColor = PandoraSurface,
        contentColor = PandoraGold
    ) {
        val items = listOf(
            Triple("Lixeira", Icons.Filled.Delete, PandoraRoute.Trash),
            Triple("Favoritos", Icons.Filled.Favorite, PandoraRoute.Favorites),
            Triple("Config", Icons.Filled.Settings, PandoraRoute.Settings)
        )
        items.forEach { (label, icon, route) ->
            NavigationBarItem(
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, style = MaterialTheme.typography.bodySmall) },
                selected = false,
                onClick = { navController.navigate(route.route) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = PandoraGold,
                    unselectedIconColor = PandoraTextSecondary,
                    selectedTextColor = PandoraGold,
                    unselectedTextColor = PandoraTextSecondary,
                    indicatorColor = PandoraBackground
                )
            )
        }
    }
}
