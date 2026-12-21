package com.pandora.app.services

import android.content.Context
import androidx.documentfile.provider.DocumentFile
import com.pandora.app.engine.PandoraEngine
import java.io.File
import java.io.IOException

object DocumentFileOperations {

    fun copyTo(context: Context, source: File, destination: DocumentFile): Boolean {
        return try {
            copyEntry(context, source, destination)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun moveTo(context: Context, source: File, destination: DocumentFile): Boolean {
        if (!copyTo(context, source, destination)) return false
        return FileOperations.deleteRecursively(source)
    }

    private fun copyEntry(context: Context, source: File, destination: DocumentFile) {
        if (source.isDirectory) {
            val directory = destination.createDirectory(source.name)
                ?: throw IOException("Não foi possível criar a pasta de destino")
            source.listFiles()?.forEach { child -> copyEntry(context, child, directory) }
        } else {
            val info = PandoraEngine.identifyWithSignature(source)
            val output = destination.createFile(info.mimeType ?: "*/*", source.name)
                ?: throw IOException("Não foi possível criar o arquivo de destino")
            context.contentResolver.openOutputStream(output.uri, "w")?.use { outputStream ->
                source.inputStream().use { inputStream -> inputStream.copyTo(outputStream) }
            } ?: throw IOException("Não foi possível abrir o destino")
        }
    }
}
