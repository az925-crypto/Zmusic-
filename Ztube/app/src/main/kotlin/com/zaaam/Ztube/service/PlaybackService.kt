package com.zaaam.Ztube.service

import android.content.Intent
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Foreground service yang bikin playback lanjut di background (audio jalan walau
 * app di-minimize / layar mati) + notifikasi media. Membungkus ExoPlayer SINGLETON
 * (yang sama dipakai PlayerScreen), jadi semua logika kualitas/audio tetap di UI.
 */
@OptIn(UnstableApi::class)
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject lateinit var player: ExoPlayer

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    // User swipe app dari recent: kalau lagi nggak main, stop service.
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        // Player singleton TIDAK di-release di sini (masih dipakai UI). Cukup
        // lepas session-nya.
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }
}
