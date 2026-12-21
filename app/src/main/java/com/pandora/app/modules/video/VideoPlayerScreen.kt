package com.pandora.app.modules.video

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.pandora.app.sit.components.PandoraHeader
import com.pandora.app.sit.theme.PandoraBackground
import com.pandora.app.sit.theme.PandoraBorder
import com.pandora.app.sit.theme.PandoraGold
import com.pandora.app.sit.theme.PandoraTextPrimary
import com.pandora.app.sit.theme.PandoraTextSecondary
import java.io.File

@Composable
fun VideoPlayerScreen(file: File, navController: NavController) {
    val context = LocalContext.current
    var player by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val preferences = remember { context.getSharedPreferences("video_positions", Context.MODE_PRIVATE) }
    val positionKey = file.absolutePath

    DisposableEffect(file) {
        onDispose {
            player?.let { view ->
                preferences.edit().putInt(positionKey, view.currentPosition).apply()
                view.stopPlayback()
            }
            player = null
            mediaPlayer = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(PandoraBackground)) {
        PandoraHeader(
            title = "PANDORA",
            subtitle = file.name,
            onBack = { navController.popBackStack() }
        )
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(300.dp).background(Color.Black),
            factory = { context ->
                VideoView(context).apply {
                    setVideoPath(file.absolutePath)
                    val controller = android.widget.MediaController(context)
                    controller.setAnchorView(this)
                    setMediaController(controller)
                    setOnPreparedListener { preparedPlayer ->
                        val savedPosition = preferences.getInt(positionKey, 0)
                        if (savedPosition > 0) seekTo(savedPosition)
                        start()
                        mediaPlayer = preparedPlayer
                        player = this
                    }
                    setOnCompletionListener {
                        preferences.edit().putInt(positionKey, 0).apply()
                    }
                }
            }
        )
        HorizontalDivider(color = PandoraBorder, thickness = 0.5.dp)
        Column(modifier = Modifier.padding(16.dp)) {
            Text(file.name, color = PandoraTextPrimary, style = MaterialTheme.typography.titleMedium)
            Text(
                "A reprodução retoma da última posição salva. Use os controles do reprodutor para reproduzir, pausar e buscar.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            Text("Velocidade", color = PandoraGold, style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(0.5f, 1f, 1.5f, 2f).forEach { speed ->
                    TextButton(onClick = {
                        mediaPlayer?.setPlaybackParams(PlaybackParams().setSpeed(speed))
                    }) {
                        Text("${speed}x", color = PandoraTextPrimary)
                    }
                }
            }
            Text(
                "Legendas e faixas de áudio dependem do codec e das faixas embarcadas no arquivo.",
                color = PandoraTextSecondary,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}
