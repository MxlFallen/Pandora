package com.pandora.app.modules.explorer

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.foundation.Image as ComposeImage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.pandora.app.engine.FileCategory
import com.pandora.app.engine.PandoraEngine
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraGoldAged
import com.pandora.app.sit.theme.PandoraSurfaceElevated
import com.pandora.app.sit.theme.PandoraTextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class ExplorerFileAction {
    OPEN,
    EXTRACT,
    COMPRESS,
    SHARE,
    COPY,
    MOVE,
    RENAME,
    PROPERTIES,
    DELETE
}

@Composable
fun ExplorerFileContextMenu(
    file: File,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onAction: (ExplorerFileAction) -> Unit
) {
    val canExtract = remember(file) { supportsExtraction(file) }

    fun dispatch(action: ExplorerFileAction) {
        onDismissRequest()
        onAction(action)
    }

    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) {
        DropdownMenuItem(text = { Text("Abrir") }, onClick = { dispatch(ExplorerFileAction.OPEN) })
        if (canExtract) {
            DropdownMenuItem(
                text = { Text("Descompactar") },
                onClick = { dispatch(ExplorerFileAction.EXTRACT) }
            )
        }
        DropdownMenuItem(
            text = { Text("Compactar") },
            onClick = { dispatch(ExplorerFileAction.COMPRESS) }
        )
        DropdownMenuItem(
            text = { Text("Compartilhar") },
            onClick = { dispatch(ExplorerFileAction.SHARE) }
        )
        DropdownMenuItem(text = { Text("Copiar") }, onClick = { dispatch(ExplorerFileAction.COPY) })
        DropdownMenuItem(text = { Text("Mover") }, onClick = { dispatch(ExplorerFileAction.MOVE) })
        DropdownMenuItem(
            text = { Text("Renomear") },
            onClick = { dispatch(ExplorerFileAction.RENAME) }
        )
        DropdownMenuItem(
            text = { Text("Propriedades") },
            onClick = { dispatch(ExplorerFileAction.PROPERTIES) }
        )
        DropdownMenuItem(
            text = { Text("Excluir") },
            onClick = { dispatch(ExplorerFileAction.DELETE) }
        )
    }
}

@Composable
fun ExplorerFileThumbnail(file: File, modifier: Modifier = Modifier) {
    val category = remember(file) {
        if (file.isDirectory) null else PandoraEngine.identify(file).category
    }
    Box(
        modifier = modifier.background(PandoraSurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        when {
            file.isDirectory -> Icon(
                imageVector = Icons.Filled.Folder,
                contentDescription = null,
                tint = PandoraGold,
                modifier = Modifier.size(28.dp)
            )
            category == FileCategory.IMAGE -> {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                    tint = PandoraGoldAged,
                    modifier = Modifier.size(28.dp)
                )
                AsyncImage(
                    model = file,
                    contentDescription = file.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            category == FileCategory.VIDEO -> VideoThumbnail(file)
            else -> Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = PandoraTextSecondary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun VideoThumbnail(file: File) {
    val frame = produceState<Bitmap?>(initialValue = null, key1 = file.absolutePath) {
        value = withContext(Dispatchers.IO) { readVideoFrame(file) }
    }.value
    Icon(
        imageVector = Icons.Filled.PlayCircle,
        contentDescription = null,
        tint = PandoraGoldAged,
        modifier = Modifier.size(28.dp)
    )
    if (frame != null) {
        ComposeImage(
            bitmap = frame.asImageBitmap(),
            contentDescription = file.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun readVideoFrame(file: File): Bitmap? {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        val frame = retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return null
        val largestSide = maxOf(frame.width, frame.height)
        if (largestSide <= 256) return frame
        val scale = 256f / largestSide
        Bitmap.createScaledBitmap(
            frame,
            (frame.width * scale).toInt().coerceAtLeast(1),
            (frame.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } catch (e: Exception) {
        null
    } finally {
        retriever.release()
    }
}

private fun supportsExtraction(file: File): Boolean {
    if (file.isDirectory) return false
    return file.extension.lowercase() in setOf(
        "zip",
        "cbz",
        "apk",
        "xapk",
        "aps",
        "epub",
        "odt",
        "docx"
    )
}
