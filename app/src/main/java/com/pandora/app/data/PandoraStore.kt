package com.pandora.app.data

import android.content.Context
import com.pandora.app.services.FileOperations
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class FavoriteEntry(
    val path: String,
    val name: String,
    val addedAt: Long
)

data class TrashEntry(
    val storedPath: String,
    val originalPath: String,
    val name: String,
    val deletedAt: Long
) {
    val storedFile: File get() = File(storedPath)
    val originalFile: File get() = File(originalPath)
}

class PandoraStore(context: Context) {
    private val preferences = context.getSharedPreferences("pandora_state", Context.MODE_PRIVATE)
    private val trashDirectory = File(context.filesDir, "trash")

    fun isFavorite(path: String): Boolean = favorites().any { it.path == path }

    fun toggleFavorite(file: File) {
        val path = file.canonicalPath
        val current = favorites().toMutableList()
        val existing = current.indexOfFirst { it.path == path }
        if (existing >= 0) {
            current.removeAt(existing)
        } else {
            current.add(FavoriteEntry(path, file.name, System.currentTimeMillis()))
        }
        writeFavorites(current)
    }

    fun addFavorite(file: File) {
        if (!isFavorite(file.canonicalPath)) toggleFavorite(file)
    }

    fun favorites(): List<FavoriteEntry> = readEntries("favorites").mapNotNull { item ->
        val path = item.optString("path")
        if (path.isBlank()) null else FavoriteEntry(
            path = path,
            name = item.optString("name", File(path).name),
            addedAt = item.optLong("addedAt")
        )
    }

    fun trash(): List<TrashEntry> = readEntries("trash").mapNotNull { item ->
        val storedPath = item.optString("storedPath")
        val originalPath = item.optString("originalPath")
        if (storedPath.isBlank() || originalPath.isBlank()) null else TrashEntry(
            storedPath = storedPath,
            originalPath = originalPath,
            name = item.optString("name", File(originalPath).name),
            deletedAt = item.optLong("deletedAt")
        )
    }

    fun moveToTrash(file: File): TrashEntry? {
        if (!file.exists()) return null
        if (!trashDirectory.exists() && !trashDirectory.mkdirs()) return null
        val originalPath = file.canonicalPath
        val stored = FileOperations.uniqueFile(trashDirectory, "${System.currentTimeMillis()}_${file.name}")
        return try {
            FileOperations.moveRecursively(file, stored)
            val entry = TrashEntry(
                storedPath = stored.canonicalPath,
                originalPath = originalPath,
                name = file.name,
                deletedAt = System.currentTimeMillis()
            )
            writeTrash(trash() + entry)
            entry
        } catch (e: Exception) {
            null
        }
    }

    fun restore(entry: TrashEntry): Boolean {
        val stored = entry.storedFile
        val original = entry.originalFile
        if (!stored.exists() || original.exists()) return false
        return try {
            FileOperations.moveRecursively(stored, original)
            writeTrash(trash().filter { it.storedPath != entry.storedPath })
            true
        } catch (e: Exception) {
            false
        }
    }

    fun deleteForever(entry: TrashEntry): Boolean {
        val deleted = FileOperations.deleteRecursively(entry.storedFile)
        if (deleted) writeTrash(trash().filter { it.storedPath != entry.storedPath })
        return deleted
    }

    fun clearTrash() {
        trash().forEach { FileOperations.deleteRecursively(it.storedFile) }
        writeTrash(emptyList())
    }

    var showHiddenFiles: Boolean
        get() = preferences.getBoolean("showHiddenFiles", false)
        set(value) = preferences.edit().putBoolean("showHiddenFiles", value).apply()

    var gridView: Boolean
        get() = preferences.getBoolean("gridView", false)
        set(value) = preferences.edit().putBoolean("gridView", value).apply()

    var sortByName: Boolean
        get() = preferences.getBoolean("sortByName", true)
        set(value) = preferences.edit().putBoolean("sortByName", value).apply()

    private fun readEntries(key: String): List<JSONObject> {
        val array = try {
            JSONArray(preferences.getString(key, "[]") ?: "[]")
        } catch (e: Exception) {
            JSONArray()
        }
        return (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)
        }
    }

    private fun writeFavorites(entries: List<FavoriteEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject().apply {
                put("path", entry.path)
                put("name", entry.name)
                put("addedAt", entry.addedAt)
            })
        }
        preferences.edit().putString("favorites", array.toString()).apply()
    }

    private fun writeTrash(entries: List<TrashEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(JSONObject().apply {
                put("storedPath", entry.storedPath)
                put("originalPath", entry.originalPath)
                put("name", entry.name)
                put("deletedAt", entry.deletedAt)
            })
        }
        preferences.edit().putString("trash", array.toString()).apply()
    }
}
