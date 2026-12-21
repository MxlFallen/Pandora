package com.pandora.app.services

import com.pandora.app.engine.FileCategory
import com.pandora.app.engine.PandoraEngine
import java.io.File

object MediaLibrary {

    fun scan(
        root: File,
        categories: Set<FileCategory>,
        extensions: Set<String> = emptySet()
    ): List<File> = scan(listOf(root), categories, extensions)

    fun scan(
        roots: Iterable<File>,
        categories: Set<FileCategory>,
        extensions: Set<String> = emptySet()
    ): List<File> {
        val result = mutableListOf<File>()
        val visitedDirectories = mutableSetOf<String>()
        val visitedFiles = mutableSetOf<String>()
        roots.forEach rootsLoop@{ root ->
            if (!root.exists()) return@rootsLoop
            val pending = ArrayDeque<File>()
            pending.addLast(root)
            while (pending.isNotEmpty()) {
                val current = pending.removeFirst()
                if (!visitedDirectories.add(current.canonicalPath)) continue
                val children = try {
                    current.listFiles()
                } catch (e: SecurityException) {
                    null
                } ?: continue
                children.forEach childrenLoop@{ file ->
                    if (file.name.startsWith(".")) return@childrenLoop
                    if (file.isDirectory) {
                        pending.addLast(file)
                    } else if (matches(file, categories, extensions)) {
                        val path = file.canonicalPath
                        if (visitedFiles.add(path)) result.add(file)
                    }
                }
            }
        }
        return result.sortedByDescending { it.lastModified() }
    }

    fun matches(file: File, categories: Set<FileCategory>, extensions: Set<String>): Boolean {
        val extension = file.extension.lowercase()
        if (extensions.isNotEmpty() && extension !in extensions) return false
        return categories.isEmpty() || PandoraEngine.identify(file).category in categories
    }
}
