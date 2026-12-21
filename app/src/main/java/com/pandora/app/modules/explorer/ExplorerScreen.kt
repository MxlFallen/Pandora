package com.pandora.app.modules.explorer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.pandora.app.engine.FileCategory
import com.pandora.app.engine.PandoraEngine
import com.pandora.app.services.StorageService
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraBronze
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraGoldAged
import com.pandora.app.sit.theme.PandoraGoldLight
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import java.io.File

@Composable
fun ExplorerScreen(navController: NavController, path: String?) {
    val currentPath = path ?: android.os.Environment.getExternalStorageDirectory().path
    val currentDir = remember(currentPath) { File(currentPath) }

    var files by remember(currentPath) { mutableStateOf<List<File>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(currentPath) {
        isLoading = true
        files = StorageService.listFiles(currentDir)
        isLoading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PandoraBackground)
    ) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = currentDir.name.ifEmpty { "/" },
            onBack = {
                val parent = currentDir.parentFile
                if (parent != null) {
                    navController.navigate(
                        "explorer/${java.net.URLEncoder.encode(parent.path, "UTF-8")}"
                    )
                } else {
                    navController.popBackStack()
                }
            },
            onMenu = { }
        )

        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PandoraGold)
            }
        } else if (files.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Pasta vazia",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PandoraTextSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)
            ) {
                items(files) { file ->
                    FileListItem(
                        file = file,
                        onClick = {
                            if (file.isDirectory) {
                                navController.navigate(
                                    "explorer/${java.net.URLEncoder.encode(file.path, "UTF-8")}"
                                )
                            }
                        }
                    )
                    HorizontalDivider(
                        color = PandoraBorder,
                        thickness = 0.3.dp,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FileListItem(file: File, onClick: () -> Unit) {
    val info = remember(file) { PandoraEngine.identify(file) }
    val icon = when {
        file.isDirectory -> Icons.Filled.Folder
        info.category == FileCategory.IMAGE -> Icons.Filled.Image
        info.category == FileCategory.VIDEO || info.category == FileCategory.AUDIO -> Icons.Filled.PlayCircle
        else -> Icons.Filled.InsertDriveFile
    }
    val iconTint = when {
        file.isDirectory -> PandoraGold
        info.category == FileCategory.IMAGE -> PandoraGoldLight
        info.category == FileCategory.VIDEO -> PandoraGoldAged
        info.category == FileCategory.AUDIO -> PandoraBronze
        else -> PandoraTextSecondary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodyMedium,
                color = PandoraTextPrimary,
                maxLines = 1
            )
            if (!file.isDirectory) {
                Text(
                    text = "${StorageService.formatBytes(file.length())} • ${info.category.name.lowercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PandoraTextSecondary
                )
            }
        }
        IconButton(onClick = { }) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = "Opções",
                tint = PandoraTextSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
