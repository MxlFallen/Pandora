package com.pandora.app.services

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

object PermissionService {

    private const val REQ_STORAGE = 1001
    private const val REQ_MEDIA = 1002
    private const val SAF_PREFERENCES = "pandora_saf"
    private const val TREE_URIS = "tree_uris"

    fun needsStoragePermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED
                    || ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) != PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        }
    }

    fun requestStoragePermission(activity: Activity) {
        ActivityCompat.requestPermissions(activity, storagePermissions(), if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) REQ_MEDIA else REQ_STORAGE)
    }

    fun storagePermissions(): Array<String> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissions = mutableListOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                permissions.add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
            }
            return permissions.toTypedArray()
        }
        return arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    fun canManageAllFiles(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return true
        return Environment.isExternalStorageManager()
    }

    @Suppress("InlinedApi")
    fun canRequestManageAllFiles(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return true
        val intent = Intent(
            Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        return context.packageManager.resolveActivity(intent, 0) != null
    }

    fun requestManageAllFiles(activity: Activity): Boolean {
        if (canManageAllFiles()) return true
        if (!canRequestManageAllFiles(activity)) return false
        val intent = Intent(
            Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION,
            Uri.parse("package:${activity.packageName}")
        )
        activity.startActivity(intent)
        return true
    }

    fun hasAllPermissions(context: Context): Boolean {
        return !needsStoragePermission(context) && canManageAllFiles()
    }

    fun saveTreeUri(context: Context, uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.takePersistableUriPermission(uri, flags)
        } catch (e: Exception) {
        }
        val preferences = context.getSharedPreferences(SAF_PREFERENCES, Context.MODE_PRIVATE)
        val uris = preferences.getStringSet(TREE_URIS, emptySet())?.toMutableSet() ?: mutableSetOf()
        uris.add(uri.toString())
        preferences.edit().putStringSet(TREE_URIS, uris).apply()
    }

    fun treeUris(context: Context): List<Uri> {
        val preferences = context.getSharedPreferences(SAF_PREFERENCES, Context.MODE_PRIVATE)
        return preferences.getStringSet(TREE_URIS, emptySet()).orEmpty().mapNotNull { value ->
            runCatching { Uri.parse(value) }.getOrNull()
        }
    }

    fun revokeTreeUri(context: Context, uri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.releasePersistableUriPermission(uri, flags)
        } catch (e: Exception) {
        }
        val preferences = context.getSharedPreferences(SAF_PREFERENCES, Context.MODE_PRIVATE)
        val uris = preferences.getStringSet(TREE_URIS, emptySet())?.toMutableSet() ?: mutableSetOf()
        uris.remove(uri.toString())
        preferences.edit().putStringSet(TREE_URIS, uris).apply()
    }
}
