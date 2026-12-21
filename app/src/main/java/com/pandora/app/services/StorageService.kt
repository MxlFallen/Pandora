package com.pandora.app.services

import android.content.Context
import android.os.Environment
import android.os.StatFs
import java.io.File

data class StorageInfo(
    val name: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val path: String,
    val isPrimary: Boolean
) {
    val usedBytes: Long get() = totalBytes - freeBytes
    val isAvailable: Boolean get() = totalBytes > 0

    fun usagePercent(): Float {
        if (totalBytes <= 0) return 0f
        return (usedBytes.toFloat() / totalBytes.toFloat()) * 100f
    }
}

object StorageService {

    fun getInternalStorage(): StorageInfo {
        return storageInfo("Armazenamento interno", Environment.getExternalStorageDirectory(), true)
    }

    fun getExternalStorage(context: Context): StorageInfo? {
        val primaryPath = Environment.getExternalStorageDirectory().canonicalPath
        val secondaryDirectory = context.getExternalFilesDirs(null).drop(1).firstOrNull { it != null } ?: return null
        val root = storageRoot(secondaryDirectory) ?: return null
        if (root.canonicalPath == primaryPath || !root.exists()) return null
        val info = storageInfo("Cartão SD", root, false)
        return info.takeIf { it.isAvailable }
    }

    fun getAllStorages(context: Context): List<StorageInfo> {
        val result = mutableListOf(getInternalStorage())
        getExternalStorage(context)?.let { result.add(it) }
        return result
    }

    private fun storageRoot(directory: File): File? {
        val path = directory.absolutePath
        val androidIndex = path.indexOf("${File.separator}Android${File.separator}")
        return if (androidIndex > 0) File(path.substring(0, androidIndex)) else directory
    }

    private fun storageInfo(name: String, directory: File, primary: Boolean): StorageInfo {
        val stat = StatFs(directory.path)
        return StorageInfo(
            name = name,
            totalBytes = stat.totalBytes,
            freeBytes = stat.availableBytes,
            path = directory.absolutePath,
            isPrimary = primary
        )
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        return String.format(java.util.Locale.getDefault(), "%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
    }

    fun listFiles(dir: File): List<File> {
        val files = dir.listFiles() ?: return emptyList()
        return files.sortedWith { a, b ->
            if (a.isDirectory && !b.isDirectory) -1
            else if (!a.isDirectory && b.isDirectory) 1
            else a.name.compareTo(b.name, ignoreCase = true)
        }
    }
}
