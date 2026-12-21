package com.pandora.app.services

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.os.storage.StorageVolume
import java.io.File

data class StorageInfo(
    val name: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val path: String,
    val isPrimary: Boolean
) {
    val usedBytes: Long get() = totalBytes - freeBytes
    val isAvailable: Boolean get() = totalBytes > 0 && path.isNotBlank()

    fun usagePercent(): Float {
        if (totalBytes <= 0) return 0f
        return (usedBytes.toFloat() / totalBytes.toFloat()) * 100f
    }
}

object StorageService {

    fun getInternalStorage(context: Context): StorageInfo {
        val primaryVolume = storageManager(context)?.getStorageVolumes()?.firstOrNull { it.isPrimary }
        val directory = primaryVolume?.let { volumeDirectory(it) } ?: Environment.getExternalStorageDirectory()
        return storageInfo("Armazenamento interno", directory, true)
    }

    fun getExternalStorages(context: Context): List<StorageInfo> {
        val primaryPath = File(getInternalStorage(context).path).canonicalFile
        val seen = mutableSetOf(primaryPath)
        val result = mutableListOf<StorageInfo>()
        storageManager(context)?.getStorageVolumes().orEmpty()
            .filter { !it.isPrimary }
            .forEach { volume ->
                val directory = volumeDirectory(volume)
                if (!isMounted(volume) || !directory.exists()) return@forEach
                val canonical = directory.canonicalFile
                if (!seen.add(canonical)) return@forEach
                val info = storageInfo(if (volume.isRemovable) "Cartão SD" else "Armazenamento removível", directory, false)
                if (info.isAvailable) result.add(info)
            }
        return result
    }

    fun getExternalStorage(context: Context): StorageInfo? = getExternalStorages(context).firstOrNull()

    fun getAllStorages(context: Context): List<StorageInfo> {
        return listOf(getInternalStorage(context)) + getExternalStorages(context)
    }

    fun getStorageFiles(context: Context): List<File> = getAllStorages(context).map { File(it.path) }

    private fun storageManager(context: Context): StorageManager? {
        return context.getSystemService(StorageManager::class.java)
    }

    private fun isMounted(volume: StorageVolume): Boolean {
        return volume.state == Environment.MEDIA_MOUNTED
    }

    @Suppress("DEPRECATION")
    private fun volumeDirectory(volume: StorageVolume): File {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            volume.directory?.let { return it }
        }
        val path = runCatching {
            volume.javaClass.getMethod("getPath").invoke(volume) as? String
        }.getOrNull()
        return File(path ?: throw IllegalStateException("Diretório do volume não disponível"))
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
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        return String.format(
            java.util.Locale.getDefault(),
            "%.1f %s",
            bytes / Math.pow(1024.0, digitGroups.toDouble()),
            units[digitGroups]
        )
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
