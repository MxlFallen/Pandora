package com.pandora.app.services

import com.pandora.app.engine.FileCategory
import com.pandora.app.engine.PandoraEngine
import java.io.File

object MediaLibrary {
    private data class PendingDirectory(val file: File, val depth: Int)

    fun scan(
        root: File,
        categories: Set<FileCategory>,
        extensions: Set<String> = emptySet(),
        limit: Int = 400,
        maxDepth: Int = 8
    ): List<File> {
        if (!root.exists()) return emptyList()
        val result = mutableListOf<File>()
        val pending = ArrayDeque<PendingDirectory>()
        val visited = mutableSetOf<String>()
        pending.addLast(PendingDirectory(root, 0))
        while (pending.isNotEmpty() && result.size < limit) {
            val current = pending.removeFirst()
            if (current.depth > maxDepth || !visited.add(current.file.canonicalPath)) continue
            val children = current.file.listFiles() ?: continue
            children.forEach { file ->
                if (file.name.startsWith(".")) return@forEach
                if (file.isDirectory) {
                    pending.addLast(PendingDirectory(file, current.depth + 1))
                } else if (matches(file, categories, extensions)) {
                    result.add(file)
                }
            }
        }
        return result.sortedByDescending { it.lastModified() }.take(limit)
    }

    fun matches(file: File, categories: Set<FileCategory>, extensions: Set<String>): Boolean {
        val extension = file.extension.lowercase()
        if (extensions.isNotEmpty() && extension !in extensions) return false
        return categories.isEmpty() || PandoraEngine.identify(file).category in categories
    }
}
