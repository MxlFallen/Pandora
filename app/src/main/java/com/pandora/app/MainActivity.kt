package com.pandora.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.pandora.app.navigation.PandoraNavHost
import com.pandora.app.services.PermissionService
import com.pandora.app.sit.theme.PandoraTheme

class MainActivity : ComponentActivity() {

    private val storagePermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (PermissionService.needsStoragePermission(this)) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                storagePermissionLauncher.launch(arrayOf(
                    android.Manifest.permission.READ_MEDIA_IMAGES,
                    android.Manifest.permission.READ_MEDIA_VIDEO,
                    android.Manifest.permission.READ_MEDIA_AUDIO
                ))
            } else {
                storagePermissionLauncher.launch(arrayOf(
                    android.Manifest.permission.READ_EXTERNAL_STORAGE
                ))
            }
        }

        setContent {
            PandoraTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PandoraAppNavHost()
                }
            }
        }
    }
}

@Composable
fun PandoraAppNavHost() {
    val navController = rememberNavController()
    PandoraNavHost(navController = navController)
}
