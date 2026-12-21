package com.pandora.app.modules.library

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.pandora.app.navigation.RouteArgs
import com.pandora.app.data.FavoriteEntry
import com.pandora.app.data.PandoraStore
import com.pandora.app.services.FileSharing
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import java.io.File

@Composable
fun FavoritesScreen(navController: NavController) {
    val context = LocalContext.current
    val store = remember { PandoraStore(context) }
    var entries by remember { mutableStateOf<List<FavoriteEntry>>(emptyList()) }

    fun refresh() {
        entries = store.favorites().filter { File(it.path).exists() }.sortedByDescending { it.addedAt }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = "Favoritos",
            onBack = { navController.popBackStack() }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        if (entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Nenhum favorito salvo", color = PandoraTextSecondary)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(entries, key = { it.path }) { entry ->
                    val file = File(entry.path)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (file.isDirectory) {
                                    navController.navigate(
                                        "explorer/${RouteArgs.encode(file.absolutePath)}"
                                    )
                                } else if (!FileSharing.openView(context, file)) {
                                    Toast.makeText(context, "Não há aplicativo compatível", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text(entry.path, color = PandoraTextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        IconButton(onClick = {
                            store.toggleFavorite(file)
                            refresh()
                        }) {
                            Icon(Icons.Filled.Favorite, contentDescription = "Remover dos favoritos", tint = PandoraGold)
                        }
                    }
                    HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                }
            }
        }
    }
}
