package com.pandora.app.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.pandora.app.engine.PandoraEngine
import java.io.File

object FileSharing {

    fun uriFor(context: Context, file: File): Uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )

    fun viewIntent(context: Context, file: File): Intent? {
        val info = PandoraEngine.identifyWithSignature(file)
        val mimeType = info.mimeType ?: return null
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uriFor(context, file), mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun shareIntent(context: Context, files: List<File>): Intent {
        val uris = files.map { uriFor(context, it) }
        return if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = PandoraEngine.identifyWithSignature(files.first()).mimeType ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            }
        }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    fun openView(context: Context, file: File): Boolean {
        return try {
            val intent = viewIntent(context, file) ?: return false
            context.startActivity(Intent.createChooser(intent, "Abrir com").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            false
        }
    }

    fun share(context: Context, files: List<File>): Boolean {
        if (files.isEmpty()) return false
        return try {
            context.startActivity(
                Intent.createChooser(shareIntent(context, files), "Compartilhar").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun shareUris(context: Context, uris: List<Uri>): Boolean {
        if (uris.isEmpty()) return false
        return try {
            val intent = if (uris.size == 1) {
                Intent(Intent.ACTION_SEND).apply {
                    type = context.contentResolver.getType(uris.first()) ?: "*/*"
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                }
            } else {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "*/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                }
            }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(intent, "Compartilhar").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            false
        }
    }
}
