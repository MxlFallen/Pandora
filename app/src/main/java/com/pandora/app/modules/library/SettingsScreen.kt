package com.pandora.app.modules.library

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import com.pandora.app.navigation.RouteArgs
import com.pandora.app.data.PandoraStore
import com.pandora.app.services.PermissionService
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary

@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val store = remember { PandoraStore(context) }
    var authorizedUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var permissionsGranted by remember { mutableStateOf(PermissionService.hasAllPermissions(context)) }

    fun refreshPermissions() {
        authorizedUris = PermissionService.treeUris(context)
        permissionsGranted = PermissionService.hasAllPermissions(context)
    }

    LaunchedEffect(Unit) {
        refreshPermissions()
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openSafFolder(uri: Uri) {
        navController.navigate(
            "safExplorer/${RouteArgs.encode(uri.toString())}"
        )
    }

    val safLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            PermissionService.saveTreeUri(context, uri)
            refreshPermissions()
            openSafFolder(uri)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = "Configurações",
            onBack = { navController.popBackStack() }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            SettingsRow(
                title = "Mostrar arquivos ocultos",
                subtitle = "Exibir itens cujo nome começa com ponto",
                checked = store.showHiddenFiles,
                onCheckedChange = { store.showHiddenFiles = it }
            )
            SettingsRow(
                title = "Grade no explorador",
                subtitle = "Usar cartões de itens em vez de lista",
                checked = store.gridView,
                onCheckedChange = { store.gridView = it }
            )
            SettingsRow(
                title = "Ordenar por nome",
                subtitle = "Deselecione para ordenar pelas datas mais recentes",
                checked = store.sortByName,
                onCheckedChange = { store.sortByName = it }
            )
            HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 12.dp))
            Text(
                text = "Permissões de armazenamento",
                color = PandoraTextPrimary,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = if (permissionsGranted) "Permissões concedidas" else "Permissões pendentes; pastas SAF ainda podem ser usadas",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            TextButton(onClick = {
                val activity = context as? android.app.Activity
                if (activity != null) PermissionService.requestStoragePermission(activity)
                else Toast.makeText(context, "Abra as configurações pelo aplicativo Android", Toast.LENGTH_SHORT).show()
            }) {
                Text("Solicitar permissões de mídia")
            }
            TextButton(onClick = {
                val activity = context as? android.app.Activity
                if (activity == null) return@TextButton
                if (!PermissionService.requestManageAllFiles(activity)) {
                    Toast.makeText(
                        context,
                        "Este dispositivo não oferece acesso amplo; use pastas SAF.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }) {
                Text("Revisar acesso a todos os arquivos")
            }
            TextButton(onClick = { safLauncher.launch(null) }) {
                Text("Abrir pasta protegida (SAF)")
            }
            HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 12.dp))
            Text(
                text = "Pastas autorizadas (${authorizedUris.size})",
                color = PandoraTextPrimary,
                style = MaterialTheme.typography.titleMedium
            )
            if (authorizedUris.isEmpty()) {
                Text(
                    text = "Nenhuma pasta SAF salva.",
                    color = PandoraTextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            } else {
                authorizedUris.forEach { uri ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(uri.toString(), color = PandoraTextPrimary, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                        TextButton(onClick = { openSafFolder(uri) }) { Text("Abrir") }
                        TextButton(onClick = {
                            PermissionService.revokeTreeUri(context, uri)
                            refreshPermissions()
                        }) { Text("Revogar") }
                    }
                }
            }
            Text(
                text = "Pandora • identidade SIT • armazenamento local",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 24.dp)
            )
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, color = PandoraTextSecondary, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
