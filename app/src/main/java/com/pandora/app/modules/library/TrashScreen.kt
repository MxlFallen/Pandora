package com.pandora.app.modules.library

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.pandora.app.data.PandoraStore
import com.pandora.app.data.TrashEntry
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import java.text.DateFormat
import java.util.Date

@Composable
fun TrashScreen(navController: NavController) {
    val context = LocalContext.current
    val store = remember { PandoraStore(context) }
    var entries by remember { mutableStateOf<List<TrashEntry>>(emptyList()) }
    var pendingDelete by remember { mutableStateOf<TrashEntry?>(null) }
    var confirmClear by remember { mutableStateOf(false) }

    fun refresh() {
        entries = store.trash().sortedByDescending { it.deletedAt }
    }

    LaunchedEffect(Unit) {
        refresh()
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = "Lixeira",
            onBack = { navController.popBackStack() }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        if (entries.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("A lixeira está vazia", color = PandoraTextSecondary)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(entries, key = { it.storedPath }) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Original: ${entry.originalPath}\n${DateFormat.getDateTimeInstance().format(Date(entry.deletedAt))}",
                                color = PandoraTextSecondary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = {
                            if (store.restore(entry)) {
                                refresh()
                                Toast.makeText(context, "Item restaurado", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Não foi possível restaurar; verifique o destino", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Filled.Restore, contentDescription = "Restaurar", tint = PandoraGold)
                        }
                        IconButton(onClick = { pendingDelete = entry }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Excluir permanentemente", tint = PandoraGold)
                        }
                    }
                    HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { confirmClear = true }) { Text("Esvaziar lixeira") }
            }
        }
    }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Excluir permanentemente?") },
            text = { Text("${entry.name} será apagado permanentemente, sem possibilidade de restauração.") },
            confirmButton = {
                TextButton(onClick = {
                    store.deleteForever(entry)
                    pendingDelete = null
                    refresh()
                }) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Esvaziar lixeira?") },
            text = { Text("Todos os itens serão apagados permanentemente.") },
            confirmButton = {
                TextButton(onClick = {
                    store.clearTrash()
                    confirmClear = false
                    refresh()
                }) { Text("Esvaziar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("Cancelar") }
            }
        )
    }
}
