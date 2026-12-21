package com.pandora.app.modules.library

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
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
    val store = remember { PandoraStore(context) }
    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = "Configurações",
            onBack = { navController.popBackStack() }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Column(modifier = Modifier.padding(16.dp)) {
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
                text = if (PermissionService.hasAllPermissions(context)) "Permissões concedidas" else "Permissões pendentes",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            TextButton(onClick = {
                val activity = context as? android.app.Activity
                if (activity != null && PermissionService.canManageAllFiles()) {
                    PermissionService.requestStoragePermission(activity)
                } else if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    val intent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                    context.startActivity(intent)
                } else if (activity != null) {
                    PermissionService.requestStoragePermission(activity)
                }
            }) {
                Text("Revisar permissões")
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
