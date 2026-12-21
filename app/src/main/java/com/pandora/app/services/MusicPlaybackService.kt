package com.pandora.app.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.pandora.app.MainActivity
import com.pandora.app.R
import java.io.File

class MusicPlaybackService : Service() {
    companion object {
        const val ACTION_PLAY = "com.pandora.app.action.PLAY_MUSIC"
        const val ACTION_TOGGLE = "com.pandora.app.action.TOGGLE_MUSIC"
        const val ACTION_STOP = "com.pandora.app.action.STOP_MUSIC"
        const val EXTRA_PATH = "com.pandora.app.extra.MUSIC_PATH"
        private const val CHANNEL_ID = "pandora_music"
        private const val NOTIFICATION_ID = 4102

        fun play(context: Context, file: File) {
            context.startForegroundService(
                Intent(context, MusicPlaybackService::class.java)
                    .setAction(ACTION_PLAY)
                    .putExtra(EXTRA_PATH, file.absolutePath)
            )
        }

        fun toggle(context: Context) {
            context.startService(Intent(context, MusicPlaybackService::class.java).setAction(ACTION_TOGGLE))
        }

        fun stop(context: Context) {
            context.startService(Intent(context, MusicPlaybackService::class.java).setAction(ACTION_STOP))
        }
    }

    private var player: MediaPlayer? = null
    private var currentPath: String? = null
    private var prepared = false

    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(CHANNEL_ID, "Pandora Música", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val path = intent.getStringExtra(EXTRA_PATH)
                if (path != null && path != currentPath) {
                    startNewTrack(path)
                } else if (path != null) {
                    startForeground(NOTIFICATION_ID, buildNotification())
                    togglePlayback()
                }
            }
            ACTION_TOGGLE -> togglePlayback()
            ACTION_STOP -> stopSelf()
        }
        return START_STICKY
    }

    private fun startNewTrack(path: String) {
        releasePlayer()
        currentPath = path
        prepared = false
        startForeground(NOTIFICATION_ID, buildNotification())
        try {
            player = MediaPlayer().apply {
                setDataSource(path)
                setOnPreparedListener {
                    prepared = true
                    start()
                    updateNotification()
                }
                setOnCompletionListener {
                    prepared = false
                    updateNotification()
                }
                setOnErrorListener { _, what, extra ->
                    prepared = false
                    updateNotification()
                    stopSelf()
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun togglePlayback() {
        val mediaPlayer = player ?: run {
            stopSelf()
            return
        }
        try {
            if (mediaPlayer.isPlaying) {
                mediaPlayer.pause()
            } else if (prepared) {
                mediaPlayer.start()
            } else {
                return
            }
            updateNotification()
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun buildNotification(): android.app.Notification {
        val title = currentPath?.let { File(it).name } ?: "Pandora Música"
        val playing = try { player?.isPlaying == true } catch (e: Exception) { false }
        val toggleIntent = PendingIntent.getService(
            this,
            0,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val contentIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(if (playing) "Reproduzindo" else "Pausado")
            .setContentIntent(contentIntent)
            .setOngoing(playing)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .addAction(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "Pausar" else "Reproduzir",
                toggleIntent
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Parar", stopIntent)
            .build()
    }

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
    }

    private fun releasePlayer() {
        prepared = false
        player?.release()
        player = null
    }

    override fun onDestroy() {
        releasePlayer()
        stopForeground(true)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
