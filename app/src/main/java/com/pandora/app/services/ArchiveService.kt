package com.pandora.app.services

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

data class ArchiveEntryInfo(
    val name: String,
    val size: Long,
    val compressedSize: Long,
    val directory: Boolean
)

object ArchiveService {

    fun entries(archive: File): List<ArchiveEntryInfo> {
        ZipFile(archive).use { zip ->
            return zip.entries().toList().map { entry ->
                ArchiveEntryInfo(entry.name, entry.size, entry.compressedSize, entry.isDirectory)
            }.sortedBy { it.name }
        }
    }

    fun extractAll(archive: File, destination: File): Int {
        val destinationPath = destination.canonicalPath + File.separator
        var count = 0
        ZipFile(archive).use { zip ->
            zip.entries().toList().forEach { entry ->
                val output = File(destination, entry.name).canonicalFile
                if (!output.path.startsWith(destinationPath) && output.path != destination.canonicalPath) {
                    throw IOException("Entrada insegura no arquivo compactado: ${entry.name}")
                }
                if (entry.isDirectory) {
                    output.mkdirs()
                } else {
                    output.parentFile?.mkdirs()
                    zip.getInputStream(entry).use { input ->
                        FileOutputStream(output).use { outputStream -> input.copyTo(outputStream) }
                    }
                    count++
                }
            }
        }
        return count
    }

    fun extractEntry(archive: File, entryName: String, destination: File): File {
        val destinationPath = destination.canonicalPath + File.separator
        val output = File(destination, entryName).canonicalFile
        if (!output.path.startsWith(destinationPath)) {
            throw IOException("Entrada insegura no arquivo compactado")
        }
        ZipFile(archive).use { zip ->
            val entry = zip.getEntry(entryName) ?: throw IOException("Entrada não encontrada")
            if (entry.isDirectory) {
                output.mkdirs()
                return output
            }
            output.parentFile?.mkdirs()
            zip.getInputStream(entry).use { input ->
                FileOutputStream(output).use { outputStream -> input.copyTo(outputStream) }
            }
        }
        return output
    }

    fun createZip(files: List<File>, destination: File) {
        if (files.isEmpty()) throw IOException("Selecione pelo menos um item")
        val destinationPath = destination.canonicalPath
        files.forEach { file ->
            if (file.isDirectory) {
                val sourcePath = file.canonicalPath + File.separator
                if (destinationPath == file.canonicalPath || destinationPath.startsWith(sourcePath)) {
                    throw IOException("O ZIP de destino não pode ser criado dentro da própria origem")
                }
            }
        }
        ZipOutputStream(destination.outputStream().buffered()).use { zip ->
            files.forEach { file -> addToZip(zip, file, file.name) }
        }
    }

    private fun addToZip(zip: ZipOutputStream, file: File, entryName: String) {
        if (file.isDirectory) {
            val directoryEntry = ZipEntry("$entryName/")
            zip.putNextEntry(directoryEntry)
            zip.closeEntry()
            file.listFiles()?.forEach { child -> addToZip(zip, child, "$entryName/${child.name}") }
        } else {
            zip.putNextEntry(ZipEntry(entryName))
            file.inputStream().use { input -> input.copyTo(zip) }
            zip.closeEntry()
        }
    }
}
