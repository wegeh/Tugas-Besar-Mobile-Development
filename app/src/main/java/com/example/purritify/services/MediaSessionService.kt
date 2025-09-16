package com.example.purritify.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.purritify.MainActivity
import com.example.purritify.R
import dagger.hilt.android.AndroidEntryPoint

object PlaybackConstants {
    const val ACTION_PLAY = "com.example.purritify.PLAY"
    const val ACTION_PAUSE = "com.example.purritify.PAUSE"
    const val ACTION_STOP = "com.example.purritify.STOP"
    const val ACTION_NEXT = "com.example.purritify.NEXT"
    const val ACTION_PREV = "com.example.purritify.PREV"
    const val ACTION_SEEK = "com.example.purritify.SEEK"
    const val ACTION_REGISTER_CLIENT = "com.example.purritify.REGISTER_CLIENT"
    const val ACTION_SET_PLAYLIST = "com.example.purritify.SET_PLAYLIST"
    const val EXTRA_PLAYLIST = "com.example.purritify.EXTRA_PLAYLIST"
    const val EXTRA_START_INDEX = "com.example.purritify.EXTRA_START_INDEX"
    const val EXTRA_MEDIA_URI = "com.example.purritify.EXTRA_MEDIA_URI"
    const val EXTRA_SEEK_POSITION = "com.example.purritify.EXTRA_SEEK_POSITION"
    const val EXTRA_TITLE = "com.example.purritify.EXTRA_TITLE"
    const val EXTRA_ARTIST = "com.example.purritify.EXTRA_ARTIST"
    const val EXTRA_ARTWORK_URI = "com.example.purritify.EXTRA_ARTWORK_URI"

    const val CHANNEL_ID = "purritify_channel_id"
    const val NOTIF_ID = 42
}

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class PurritifyPlayerService : MediaSessionService() {
    private lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession

    override fun onCreate() {
        super.onCreate()

        player = ExoPlayer.Builder(this).build()

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(createContentIntent())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession {
        return mediaSession
    }

    override fun onDestroy() {
        mediaSession.release()
        player.release()
        super.onDestroy()
    }

    private fun createContentIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java)
        return PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
