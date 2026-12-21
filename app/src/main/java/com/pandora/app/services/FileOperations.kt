package com.pandora.app.services

import java.io.File
import java.io.IOException

object FileOperations {

    fun copyRecursively(source: File, destination: File): File {
        if (!source.exists()) throw IOException("Origem não existe: ${source.path}")
        if (destination.exists()) throw IOException("Destino já existe: ${destination.path}")
        if (source.isDirectory && isInside(source, destination)) {
            throw IOException("Não é possível copiar uma pasta para dentro de si mesma")
        }
        if (source.isDirectory) {
            if (!destination.mkdirs() && !destination.isDirectory) {
                throw IOException("Não foi possível criar ${destination.path}")
            }
            source.listFiles()?.forEach { child ->
                copyRecursively(child, File(destination, child.name))
            }
        } else {
            destination.parentFile?.mkdirs()
            source.inputStream().use { input ->
                destination.outputStream().use { output -> input.copyTo(output) }
            }
        }
        return destination
    }

    fun moveRecursively(source: File, destination: File): File {
        if (!source.exists()) throw IOException("Origem não existe: ${source.path}")
        if (destination.exists()) throw IOException("Destino já existe: ${destination.path}")
        if (source.isDirectory && isInside(source, destination)) {
            throw IOException("Não é possível mover uma pasta para dentro de si mesma")
        }
        destination.parentFile?.mkdirs()
        if (source.renameTo(destination)) return destination
        copyRecursively(source, destination)
        if (!deleteRecursively(source)) {
            throw IOException("Não foi possível remover a origem após a cópia")
        }
        return destination
    }

    fun deleteRecursively(file: File): Boolean {
        if (!file.exists()) return true
        if (file.isDirectory) {
            val children = file.listFiles() ?: return false
            val childrenDeleted = children.all { deleteRecursively(it) }
            return childrenDeleted && file.delete()
        }
        return file.delete()
    }

    fun createFolder(parent: File, requestedName: String): File {
        val name = requestedName.trim()
        require(name.isNotEmpty()) { "Informe um nome para a pasta" }
        require(!name.contains('/') && !name.contains('\\')) { "O nome não pode conter barras" }
        val folder = uniqueFile(parent, name)
        if (!folder.mkdirs()) throw IOException("Não foi possível criar a pasta")
        return folder
    }

    fun rename(file: File, requestedName: String): File {
        val name = requestedName.trim()
        require(name.isNotEmpty()) { "Informe um nome" }
        require(!name.contains('/') && !name.contains('\\')) { "O nome não pode conter barras" }
        val parent = file.parentFile ?: throw IOException("Não foi possível determinar a pasta de origem")
        if (File(parent, name).canonicalFile == file.canonicalFile) return file
        val destination = uniqueFile(parent, name)
        if (!file.renameTo(destination)) throw IOException("Não foi possível renomear o item")
        return destination
    }

    fun uniqueFile(directory: File, requestedName: String): File {
        val direct = File(directory, requestedName)
        if (!direct.exists()) return direct
        val dot = requestedName.lastIndexOf('.')
        val base = if (dot > 0) requestedName.substring(0, dot) else requestedName
        val extension = if (dot > 0) requestedName.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = File(directory, "$base ($index)$extension")
            if (!candidate.exists()) return candidate
            index++
        }
    }

    private fun isInside(source: File, destination: File): Boolean {
        val sourcePath = source.canonicalPath + File.separator
        val destinationPath = destination.canonicalPath
        return destinationPath == source.canonicalPath || destinationPath.startsWith(sourcePath)
    }
}
