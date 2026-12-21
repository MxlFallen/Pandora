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
        val path = Environment.getDataDirectory().path
        val stat = StatFs(path)
        return StorageInfo(
            name = "Armazenamento interno",
            totalBytes = stat.totalBytes,
            freeBytes = stat.availableBytes,
            path = path,
            isPrimary = true
        )
    }

    fun getExternalStorage(): StorageInfo? {
        val dir = Environment.getExternalStorageDirectory()
        if (!dir.exists() && !dir.mkdirs()) return null
        val stat = StatFs(dir.path)
        if (stat.totalBytes <= 0) return null
        return StorageInfo(
            name = "Cartão SD",
            totalBytes = stat.totalBytes,
            freeBytes = stat.availableBytes,
            path = dir.path,
            isPrimary = false
        )
    }

    fun getAllStorages(): List<StorageInfo> {
        val result = mutableListOf<StorageInfo>()
        result.add(getInternalStorage())
        getExternalStorage()?.let { result.add(it) }
        return result
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        return String.format("%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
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
