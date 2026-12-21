package com.pandora.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import androidx.core.content.ContextCompat
import com.pandora.app.navigation.PandoraNavHost
import com.pandora.app.services.PermissionService
import com.pandora.app.sit.theme.PandoraTheme

class MainActivity : ComponentActivity() {

    private val storagePermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            requestManageStorageIfNeeded()
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (PermissionService.needsStoragePermission(this)) {
            val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO
                )
            } else {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            storagePermissionLauncher.launch(permissions)
        } else {
            requestManageStorageIfNeeded()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            PandoraTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PandoraAppNavHost()
                }
            }
        }
    }

    private fun requestManageStorageIfNeeded() {
        if (!PermissionService.needsStoragePermission(this) && !PermissionService.canManageAllFiles()) {
            PermissionService.requestManageAllFiles(this)
        }
    }
}

@Composable
fun PandoraAppNavHost() {
    val navController = rememberNavController()
    PandoraNavHost(navController = navController)
}
