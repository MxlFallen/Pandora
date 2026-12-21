package com.pandora.app.modules.apps

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Environment
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Smartphone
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.pandora.app.engine.FileCategory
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

private data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val sourceDir: String?
)

@Composable
fun AppsScreen(navController: NavController) {
    val context = LocalContext.current
    val packageManager = context.packageManager
    val scope = rememberCoroutineScope()
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var apks by remember { mutableStateOf<List<File>>(emptyList()) }
    var selectedApp by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var loading by remember { mutableStateOf(true) }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    fun loadData() {
        loading = true
        scope.launch {
            val newApps = withContext(Dispatchers.IO) {
                packageManager.getInstalledPackages(0).map { packageInfo ->
                    val applicationInfo = packageInfo.applicationInfo
                    InstalledAppInfo(
                        label = packageManager.getApplicationLabel(applicationInfo).toString(),
                        packageName = packageInfo.packageName,
                        versionName = packageInfo.versionName ?: "desconhecida",
                        versionCode = androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(packageInfo),
                        sourceDir = applicationInfo.sourceDir
                    )
                }.sortedBy { it.label.lowercase() }
            }
            val newApks = withContext(Dispatchers.IO) {
                MediaLibrary.scan(
                    Environment.getExternalStorageDirectory(),
                    setOf(FileCategory.APK),
                    setOf("apk", "xapk")
                )
            }
            installedApps = newApps
            apks = newApks
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = "Aplicativos",
            onBack = { navController.popBackStack() },
            onMenu = { loadData() }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        if (loading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Carregando aplicativos...", color = PandoraTextSecondary)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                item {
                    Text(
                        "Instalados (${installedApps.size})",
                        color = PandoraGold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                items(installedApps, key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Smartphone, contentDescription = null, tint = PandoraGold)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                                .clickable {
                                    val intent = packageManager.getLaunchIntentForPackage(app.packageName)
                                    if (intent != null) context.startActivity(intent) else toast("Este aplicativo não possui atividade principal")
                                }
                        ) {
                            Text(app.label, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text("${app.packageName} • ${app.versionName}", color = PandoraTextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { selectedApp = app }) {
                            Icon(Icons.Filled.Info, contentDescription = "Informações", tint = PandoraGold)
                        }
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.parse("package:${app.packageName}"))
                            context.startActivity(intent)
                        }) {
                            Icon(Icons.Filled.Smartphone, contentDescription = "Desinstalar", tint = PandoraTextSecondary)
                        }
                    }
                    HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                }
                item {
                    Text(
                        "Pacotes APK/XAPK encontrados (${apks.size})",
                        color = PandoraGold,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                items(apks, key = { it.absolutePath }) { apk ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Smartphone, contentDescription = null, tint = PandoraGold)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                                .clickable {
                                    if (apk.extension.equals("apk", ignoreCase = true)) {
                                        try {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW)
                                                    .setDataAndType(
                                                        FileSharing.uriFor(context, apk),
                                                        "application/vnd.android.package-archive"
                                                    )
                                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            )
                                        } catch (e: Exception) {
                                            toast("Não foi possível abrir o instalador")
                                        }
                                    } else {
                                        toast("XAPK requer montagem de splits; instalação ainda não suportada")
                                    }
                                }
                        ) {
                            Text(apk.name, color = PandoraTextPrimary, style = MaterialTheme.typography.bodyMedium)
                            Text(StorageService.formatBytes(apk.length()), color = PandoraTextSecondary, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = {
                            try {
                                FileSharing.share(context, listOf(apk))
                            } catch (e: Exception) {
                                toast("Não foi possível compartilhar o pacote")
                            }
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = "Compartilhar", tint = PandoraGold)
                        }
                    }
                    HorizontalDivider(color = PandoraBorder, thickness = 0.3.dp)
                }
            }
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text(app.label) },
            text = {
                Column {
                    Text("Pacote: ${app.packageName}")
                    Text("Versão: ${app.versionName} (${app.versionCode})")
                    Text("Origem: ${app.sourceDir ?: "não informada"}")
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedApp = null }) { Text("Fechar") }
            },
            dismissButton = {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.parse("package:${app.packageName}"))
                    context.startActivity(intent)
                    selectedApp = null
                }) { Text("Desinstalar") }
            }
        )
    }
}
