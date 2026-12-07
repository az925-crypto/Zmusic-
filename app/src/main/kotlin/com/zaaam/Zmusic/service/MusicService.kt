package com.zaaam.Zmusic.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.zaaam.Zmusic.R
import com.zaaam.Zmusic.data.MusicRepository
import com.zaaam.Zmusic.data.SettingsRepository
import com.zaaam.Zmusic.di.ApplicationScope
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.util.AudioSessionHolder
import com.zaaam.Zmusic.util.QueueManager
import com.zaaam.Zmusic.util.RepeatMode
import com.zaaam.Zmusic.util.SleepTimerManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.zaaam.Zmusic.model.entity.toSong
import com.zaaam.Zmusic.widget.ZmusicWidgetProvider
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject

@AndroidEntryPoint
class MusicService : MediaSessionService() {

    @Inject lateinit var queueManager: QueueManager
    @Inject lateinit var repository: MusicRepository
    @Inject lateinit var sleepTimerManager: SleepTimerManager
    @Inject lateinit var audioSessionHolder: AudioSessionHolder
    @Inject lateinit var equalizerManager: com.zaaam.Zmusic.util.EqualizerManager
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject @ApplicationScope lateinit var appScope: CoroutineScope

    private lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaSession

    // ── Audio FX & Crossfade ────────────────────────────────────────────────
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var loudnessSessionId: Int = -1
    private var sleepVolumeMultiplier: Float = 1.0f
    private var crossfadeVolumeMultiplier: Float = 1.0f
    private var fadeInSongId: String? = null
    private var crossfadeMonitorJob: Job? = null

    // ── Coroutine Scope ─────────────────────────────────────────────────────
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private var currentPlayJob: Job? = null
    private var errorRetryJob: Job? = null

    // ── Thread-Safety Flags ─────────────────────────────────────────────────
    private val isHandlingError = AtomicBoolean(false)

    // ── Playback State ──────────────────────────────────────────────────────
    private var currentSong: Song? = null
    private var songStartTime = 0L
    private var accumulatedDuration = 0L
    private var hasRecordedForCurrentSong = false

    private var currentMoodHint: String? = null
    private var currentSourceQuery: String? = null

    // ── Error Retry ─────────────────────────────────────────────────────────
    private var consecutiveErrorCount = 0
    private val MAX_CONSECUTIVE_ERRORS = 3

    // ── URL Cache ────────────────────────────────────────────────────────────
    // Tetap digunakan untuk cache URL agar getCachedUrlOrFetch() bisa skip
    // network call saat URL untuk lagu ini sudah fresh di cache.
    private val prefetchCache = ConcurrentHashMap<String, Pair<String, Long>>()
    private val PREFETCH_TTL_MS = 5 * 60 * 1000L
    private val MAX_PREFETCH_CACHE_SIZE = 10
    private val MAX_FETCH_ATTEMPTS = 3

    // ── GAPLESS PLAYBACK — Spotify Approach ─────────────────────────────────
    //
    // ROOT CAUSE GAP: pendekatan lama (single MediaItem) menyebabkan:
    //   STATE_ENDED → fetch URL (network) → setMediaItem() → prepare() → buffer audio → play()
    //   Ini ciptakan gap 2-5 detik (jaringan bagus) atau 10-15 detik (jaringan lambat).
    //
    // FIX — Spotify Approach:
    //   1. Saat current song mulai play, langsung jadwalkan add MediaItem lagu berikutnya
    //      ke ExoPlayer via player.addMediaItem().
    //   2. ExoPlayer otomatis pre-buffer audio data lagu berikutnya DI BACKGROUND selagi
    //      current song masih berjalan.
    //   3. Saat current song habis, ExoPlayer auto-advance ke lagu berikutnya secara
    //      gapless — TANPA network call saat transisi.
    //   4. onMediaItemTransition(AUTO) menggantikan STATE_ENDED untuk auto-advance:
    //      update currentSong, advance QueueManager index, jadwalkan add lagu berikutnya.
    //   5. STATE_ENDED sekarang hanya berarti SEMUA item di queue ExoPlayer habis.
    //
    // playerQueue: tracks lagu-lagu yang saat ini ada di ExoPlayer's internal queue.
    //   Index 0 = lagu yang sedang dimainkan.
    //   Ini harus diupdate sync dengan operasi player.setMediaItem/addMediaItem/clearMediaItems.
    //   HANYA diakses dari Main thread (serviceScope = Dispatchers.Main).
    private val playerQueue = ArrayDeque<Song>()
    private var addNextJob: Job? = null

    // ── Notification ────────────────────────────────────────────────────────
    companion object {
        private const val TAG = "ZmusicService"
        private const val FOREGROUND_NOTIF_ID  = 1
        private const val PLAYBACK_CHANNEL_ID  = "zmusic_playback"

        // Widget actions
        const val ACTION_PLAY_PLAYLIST      = "com.zaaam.Zmusic.ACTION_PLAY_PLAYLIST"
        const val ACTION_TOGGLE_PLAY_PAUSE  = "com.zaaam.Zmusic.ACTION_TOGGLE_PLAY_PAUSE"
        const val ACTION_NEXT               = "com.zaaam.Zmusic.ACTION_NEXT"
        const val EXTRA_PLAYLIST_ID         = "playlist_id"

        // Widget now playing broadcast
        const val ACTION_UPDATE_WIDGET  = "com.zaaam.Zmusic.ACTION_UPDATE_WIDGET"
        const val EXTRA_SONG_TITLE      = "song_title"
        const val EXTRA_SONG_ARTIST     = "song_artist"
        const val EXTRA_IS_PLAYING      = "is_playing"
    }

    // ════════════════════════════════════════════════════════════════════════
    // broadcastWidgetUpdate — kirim state Now Playing ke widget
    // ════════════════════════════════════════════════════════════════════════

    private fun broadcastWidgetUpdate(song: Song?, isPlaying: Boolean) {
        val intent = Intent(this, ZmusicWidgetProvider::class.java).apply {
            action = ACTION_UPDATE_WIDGET
            putExtra(EXTRA_SONG_TITLE,  song?.title  ?: "")
            putExtra(EXTRA_SONG_ARTIST, song?.artist ?: "")
            putExtra(EXTRA_IS_PLAYING,  isPlaying)
        }
        sendBroadcast(intent)
    }

    // ════════════════════════════════════════════════════════════════════════
    // onStartCommand — handle widget actions
    // ════════════════════════════════════════════════════════════════════════

    private fun promoteForegroundForWidgetAction() {
        val placeholderNotif = NotificationCompat.Builder(this, PLAYBACK_CHANNEL_ID)
            .setContentTitle("Zmusic")
            .setContentText("Mempersiapkan pemutaran...")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setOngoing(true)
            .build()
        try {
            ServiceCompat.startForeground(
                this,
                FOREGROUND_NOTIF_ID,
                placeholderNotif,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                } else {
                    0
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "promoteForegroundForWidgetAction gagal", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)

        when (intent?.action) {

            ACTION_PLAY_PLAYLIST -> {
                promoteForegroundForWidgetAction()
                val playlistId = intent.getLongExtra(EXTRA_PLAYLIST_ID, -1L)
                if (playlistId == -1L) {
                    if (!player.isPlaying && player.mediaItemCount == 0) {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                    return result
                }

                serviceScope.launch {
                    try {
                        val playlistWithSongs = withContext(Dispatchers.IO) {
                            repository.getPlaylistWithSongs(playlistId).first()
                        }
                        val songs = playlistWithSongs?.songs?.map { it.toSong() }.orEmpty()
                        if (songs.isEmpty()) {
                            if (!player.isPlaying && player.mediaItemCount == 0) {
                                stopForeground(STOP_FOREGROUND_REMOVE)
                                stopSelf()
                            }
                            return@launch
                        }

                        queueManager.setQueue(
                            songs       = songs,
                            startIndex  = 0,
                            sourceQuery = "widget_playlist"
                        )
                        queueManager.requestPlay(songs[0], userInitiated = true)
                    } catch (e: Exception) {
                        Log.e(TAG, "ACTION_PLAY_PLAYLIST gagal untuk playlistId=$playlistId", e)
                        if (!player.isPlaying && player.mediaItemCount == 0) {
                            stopForeground(STOP_FOREGROUND_REMOVE)
                            stopSelf()
                        }
                    }
                }
            }

            ACTION_TOGGLE_PLAY_PAUSE -> {
                promoteForegroundForWidgetAction()
                if (player.isPlaying) {
                    player.pause()
                } else if (player.mediaItemCount > 0) {
                    player.play()
                } else {
                    val cur = queueManager.current()
                    if (cur != null) {
                        playSong(cur, userInitiated = true)
                    } else {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }

            ACTION_NEXT -> {
                promoteForegroundForWidgetAction()
                val nextSong = queueManager.next()
                if (nextSong != null) {
                    playSong(nextSong, userInitiated = true)
                } else if (!player.isPlaying && player.mediaItemCount == 0) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }

        return result
    }

    // ════════════════════════════════════════════════════════════════════════
    // onCreate
    // ════════════════════════════════════════════════════════════════════════

    override fun onCreate() {
        super.onCreate()

        // ── Setup Notification Channel ──────────────────────────────────────
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                PLAYBACK_CHANNEL_ID,
                "Music Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Kontrol pemutaran musik Zmusic"
                setShowBadge(false)
            }
            val notifManager = getSystemService(NotificationManager::class.java)
            notifManager.createNotificationChannel(channel)
        }

        // NOTE: Jangan panggil startForeground() di onCreate() — MediaSessionService
        // mengelola foreground notification secara otomatis, dan startForeground()
        // tanpa syarat di onCreate() crash ForegroundServiceStartNotAllowedException
        // di Android 12+ saat service di-bind dari background.

        // ── Build ExoPlayer ─────────────────────────────────────────────────
        player = ExoPlayer.Builder(this)
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setBufferDurationsMs(
                        30_000,  // minBufferMs
                        60_000,  // maxBufferMs
                        2_500,   // bufferForPlaybackMs
                        5_000    // bufferForPlaybackAfterRebufferMs
                    )
                    .build()
            )
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                // Biarkan ExoPlayer kelola Audio Focus agar juga berlaku saat play/resume
                // lewat MediaSession, Bluetooth, notifikasi, dan FloatingPlayer.
                true
            )
            .setHandleAudioBecomingNoisy(true)
            // WAKE_MODE_NETWORK: ExoPlayer otomatis kelola wake + WiFi lock hanya saat playing
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        // ── HEMAT BATERAI (mode muxed fallback) ─────────────────────────────
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .build()

        audioSessionHolder.setSessionId(player.audioSessionId)
        // Attach built-in equalizer & normalisasi volume ke session ExoPlayer
        equalizerManager.ensureAttached()
        applyVolumeNormalization(settingsRepository.volumeNormalizationEnabled.value, player.audioSessionId)
        mediaSession = MediaSession.Builder(this, player).build()

        // ── Player Listener ─────────────────────────────────────────────────
        player.addListener(object : Player.Listener {

            // ── GAPLESS: onMediaItemTransition ─────────────────────────────
            // Menggantikan STATE_ENDED untuk auto-advance lagu.
            //
            // REASON_AUTO   : ExoPlayer selesai play item saat ini dan auto-advance
            //                 ke item berikutnya yang sudah di-buffer (gapless).
            //                 → Update state, advance QueueManager, jadwalkan next.
            // REASON_REPEAT : ExoPlayer repeat item yang sama (RepeatMode.ONE aktif).
            //                 → Hanya reset timing untuk record durasi per play.
            // REASON_PLAYLIST_CHANGED / REASON_SEEK: user action — diabaikan di sini
            //                 karena playSong() sudah handle update state sendiri.
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                when (reason) {
                    Player.MEDIA_ITEM_TRANSITION_REASON_AUTO -> {
                        Log.d(TAG, "MediaItemTransition: REASON_AUTO — gapless berhasil, currentSong=${currentSong?.title}")
                        // Gapless auto-advance berhasil!
                        // Record play dari lagu yang baru selesai (masih currentSong lama).
                        recordCurrentPlay()

                        // Check Sleep Timer: Stop at End of Song
                        if (sleepTimerManager.stopAtEndOfSong.value) {
                            Log.d(TAG, "SleepTimer: Stop at end of song tercapai — pause playback")
                            sleepTimerManager.cancel()
                            player.pause()
                            if (playerQueue.isNotEmpty()) playerQueue.removeFirst()
                            val nextSong = queueManager.next()
                            if (nextSong != null) {
                                currentSong = nextSong
                                currentMoodHint = queueManager.currentMoodHint.value
                                currentSourceQuery = queueManager.currentSourceQuery.value
                                songStartTime = 0L
                                accumulatedDuration = 0L
                                hasRecordedForCurrentSong = false
                                broadcastWidgetUpdate(nextSong, false)
                            }
                            return
                        }

                        // BUG FIX: Reset error counter — transisi berhasil berarti
                        // tidak ada error beruntun. Counter yang tidak direset bisa
                        // membuat lagu berikutnya langsung di-skip saat ada error
                        // pertama karena counter sudah "bocor" dari sesi sebelumnya.
                        consecutiveErrorCount = 0
                        isHandlingError.set(false)

                        // Pop lagu yang baru selesai dari playerQueue
                        if (playerQueue.isNotEmpty()) playerQueue.removeFirst()

                        // Advance QueueManager index agar sync dengan ExoPlayer
                        val nextSong = queueManager.next()
                        Log.d(TAG, "MediaItemTransition: REASON_AUTO — nextSong=${nextSong?.title}, index=${queueManager.currentIndex.value}")
                        if (nextSong != null) {
                            currentSong = nextSong
                            currentMoodHint = queueManager.currentMoodHint.value
                            currentSourceQuery = queueManager.currentSourceQuery.value
                            songStartTime = 0L
                            accumulatedDuration = 0L
                            hasRecordedForCurrentSong = false
                            if (settingsRepository.crossfadeSeconds.value > 0) {
                                fadeInSongId = nextSong.id
                            } else {
                                crossfadeVolumeMultiplier = 1.0f
                                applyEffectiveVolume()
                            }
                            broadcastWidgetUpdate(nextSong, player.isPlaying)

                            // Jadwalkan add lagu berikutnya ke ExoPlayer untuk
                            // gapless transition berikutnya
                            scheduleAddNextToPlayer()
                        }
                        // Jika nextSong null: STATE_ENDED akan segera menyusul
                        // (ExoPlayer exhausted) — ditangani di onPlaybackStateChanged
                    }

                    Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT -> {
                        // RepeatMode.ONE: lagu yang sama diulang oleh ExoPlayer.
                        // Record durasi play sebelumnya lalu reset untuk play berikutnya.
                        recordCurrentPlay()
                        hasRecordedForCurrentSong = false
                        songStartTime = 0L
                        accumulatedDuration = 0L
                        if (settingsRepository.crossfadeSeconds.value > 0) {
                            fadeInSongId = currentSong?.id
                        }
                    }
                    // PLAYLIST_CHANGED dan SEEK diabaikan — ditangani oleh playSong()
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                audioSessionHolder.setSessionId(audioSessionId)
                equalizerManager.ensureAttached()
                applyVolumeNormalization(settingsRepository.volumeNormalizationEnabled.value, audioSessionId)
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    consecutiveErrorCount = 0
                }
                if (state == Player.STATE_ENDED) {
                    Log.d(TAG, "STATE_ENDED — currentSong=${currentSong?.title}, queueSize=${queueManager.queue.value.size}, currentIndex=${queueManager.currentIndex.value}")
                    recordCurrentPlay()
                    consecutiveErrorCount = 0

                    val next = queueManager.next()
                    Log.d(TAG, "STATE_ENDED — next=${next?.title}, akan ${if (next != null) "playSong" else "stopSelf"}")
                    if (next != null) {
                        playSong(next, userInitiated = false)
                    } else {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "onPlayerError — ${error.errorCodeName}: ${error.message}, currentSong=${currentSong?.title}, isHandling=${isHandlingError.get()}")
                if (!isHandlingError.compareAndSet(false, true)) return

                // ── BUG FIX: Identifikasi lagu yang BENAR-BENAR error ──────────────
                //
                // Masalah lama: kode selalu memakai `currentSong` sebagai lagu yang
                // error. Padahal error bisa berasal dari lagu BERIKUTNYA yang sedang
                // di-pre-buffer di background untuk gapless playback.
                //
                // Akibatnya: lagu A main dengan baik → lagu B gagal di-buffer →
                // onPlayerError fires → kode kira A yang error → force-restart A
                // dari posisi tengah → lagu "hiccup" → kalau retry juga gagal →
                // skipNextAuto() → A berhenti sebelum waktunya!
                //
                // Fix: gunakan player.currentMediaItem?.mediaId untuk tau lagu mana
                // yang sedang aktif di ExoPlayer, lalu cocokkan dengan playerQueue.
                val failingMediaId = player.currentMediaItem?.mediaId
                val failingSong = when {
                    failingMediaId == null               -> currentSong
                    failingMediaId == currentSong?.id    -> currentSong
                    // Error berasal dari pre-queued next song
                    else -> playerQueue.firstOrNull { it.id == failingMediaId } ?: currentSong
                }
                val song = failingSong ?: run { isHandlingError.set(false); return }
                val isCurrentSongFailing = (song.id == currentSong?.id)

                consecutiveErrorCount++

                if (consecutiveErrorCount > MAX_CONSECUTIVE_ERRORS) {
                    isHandlingError.set(false)
                    consecutiveErrorCount = 0
                    if (isCurrentSongFailing) {
                        // Current song benar-benar tidak bisa diputar → skip
                        playNextAuto()
                    } else {
                        // Pre-queued next song yang gagal → buang dari queue ExoPlayer,
                        // biarkan current song terus main. STATE_ENDED akan handle fallback.
                        val failIdx = (0 until player.mediaItemCount)
                            .firstOrNull { player.getMediaItemAt(it).mediaId == song.id }
                        if (failIdx != null) {
                            player.removeMediaItem(failIdx)
                            playerQueue.removeAll { it.id == song.id }
                        }
                    }
                    return
                }

                // Posisi hanya relevan untuk current song retry
                val position = if (isCurrentSongFailing) player.currentPosition else 0L

                errorRetryJob = serviceScope.launch {
                    try {
                        val backoffMs = (1000L * (1 shl (consecutiveErrorCount - 1)))
                            .coerceAtMost(5000L)
                        delay(backoffMs)

                        // Invalidate cached URL untuk lagu yang error agar re-fetch fresh
                        prefetchCache.remove(song.id)
                        val freshUrl = repository.getStreamUrl(song.id)

                        if (isCurrentSongFailing) {
                            // ── CURRENT SONG ERROR: retry dengan URL baru ──────────────
                            playerQueue.clear()
                            playerQueue.addLast(song)

                            player.setMediaItem(buildMediaItem(song, freshUrl))
                            player.prepare()
                            player.seekTo(position)
                            player.play()
                            Log.d(TAG, "ErrorRetry: prepare+play ulang dari pos=$position (attempt=$consecutiveErrorCount)")

                            // Jangan reset consecutiveErrorCount di sini — tunggu STATE_READY
                            isHandlingError.set(false)

                            // Re-schedule gapless setelah retry
                            scheduleAddNextToPlayer()
                        } else {
                            // ── PRE-QUEUED NEXT SONG ERROR: replace item di ExoPlayer ─
                            val failIdx = (0 until player.mediaItemCount)
                                .firstOrNull { player.getMediaItemAt(it).mediaId == song.id }
                            if (failIdx != null) {
                                player.removeMediaItem(failIdx)
                                playerQueue.removeAll { it.id == song.id }
                                // Re-add dengan URL yang fresh
                                val newItem = buildMediaItem(song, freshUrl)
                                player.addMediaItem(newItem)
                                playerQueue.addLast(song)
                            }
                            if (player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0) {
                                player.prepare()
                                if (player.playWhenReady) player.play()
                            }
                            isHandlingError.set(false)
                        }

                    } catch (e: CancellationException) {
                        isHandlingError.set(false)
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "ErrorRetry: exception saat re-fetch URL untuk ${song.id}", e)
                        isHandlingError.set(false)
                        if (isCurrentSongFailing) {
                            // Current song benar-benar gagal di-retry → skip
                            playNextAuto()
                        } else {
                            // Pre-queued next song tetap gagal → buang aja.
                            // STATE_ENDED jadi fallback saat current song habis.
                            val failIdx = (0 until player.mediaItemCount)
                                .firstOrNull { player.getMediaItemAt(it).mediaId == song.id }
                            if (failIdx != null) {
                                player.removeMediaItem(failIdx)
                                playerQueue.removeAll { it.id == song.id }
                            }
                        }
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    if (songStartTime == 0L) {
                        songStartTime = System.currentTimeMillis()
                    }
                } else if (songStartTime > 0L) {
                    accumulatedDuration += System.currentTimeMillis() - songStartTime
                    songStartTime = 0L
                }
                broadcastWidgetUpdate(currentSong, isPlaying)
            }
        })

        // ── Observe play commands ───────────────────────────────────────────
        serviceScope.launch {
            queueManager.playCommand.collect { request ->
                playSong(request.song, request.userInitiated, request.mood, request.sourceQuery)
            }
        }

        serviceScope.launch {
            queueManager.speedCommand.collect { speed ->
                val currentPitch = player.playbackParameters.pitch
                player.playbackParameters = PlaybackParameters(speed, currentPitch)
            }
        }

        // ── Pitch Control ───────────────────────────────────────────────────
        serviceScope.launch {
            queueManager.pitchCommand.collect { pitch ->
                val currentSpeed = player.playbackParameters.speed
                player.playbackParameters = PlaybackParameters(currentSpeed, pitch)
            }
        }

        serviceScope.launch {
            sleepTimerManager.volumeMultiplier.collect { multiplier ->
                sleepVolumeMultiplier = multiplier.coerceIn(0f, 1f)
                applyEffectiveVolume()
            }
        }

        serviceScope.launch {
            sleepTimerManager.timerFinished.collect {
                if (player.isPlaying) {
                    player.pause()
                }
                sleepTimerManager.resetVolumeMultiplier()
                sleepVolumeMultiplier = 1.0f
                crossfadeVolumeMultiplier = 1.0f
                applyEffectiveVolume()
            }
        }

        // ── Normalisasi Volume (LoudnessEnhancer) ───────────────────────────
        serviceScope.launch {
            settingsRepository.volumeNormalizationEnabled.collect { enabled ->
                applyVolumeNormalization(enabled, player.audioSessionId)
            }
        }

        // ── Crossfade monitor (smooth fade-out tail + fade-in intro) ────────
        serviceScope.launch {
            settingsRepository.crossfadeSeconds.collect { seconds ->
                restartCrossfadeMonitor(seconds)
            }
        }

        // Sync pre-queued gapless item saat antrean diubah (shuffle, reorder, removeAt)
        serviceScope.launch {
            queueManager.queue.drop(1).collect {
                if (player.mediaItemCount > 1) {
                    player.removeMediaItems(1, player.mediaItemCount)
                }
                while (playerQueue.size > 1) {
                    playerQueue.removeLast()
                }
                if (currentSong != null && queueManager.repeatMode.value != RepeatMode.ONE) {
                    scheduleAddNextToPlayer()
                }
            }
        }

        // ── GAPLESS: Sync RepeatMode ke ExoPlayer ──────────────────────────
        // Untuk RepeatMode.ONE, pakai ExoPlayer's native REPEAT_MODE_ONE agar:
        //   1. ExoPlayer handle loop sendiri → true gapless loop tanpa re-prepare
        //   2. onMediaItemTransition(REASON_REPEAT) fires untuk record play history
        //   3. STATE_ENDED tidak pernah fires → tidak ada restart dengan gap
        //
        // Untuk RepeatMode.OFF dan ALL, kita handle sendiri via onMediaItemTransition(AUTO).
        serviceScope.launch {
            queueManager.repeatMode.collect { mode ->
                player.repeatMode = when (mode) {
                    RepeatMode.ONE -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
                // Saat switch dari ONE ke ALL/OFF, re-schedule agar next song
                // segera di-add ke ExoPlayer (sebelumnya tidak di-add karena ONE)
                if (mode != RepeatMode.ONE) {
                    scheduleAddNextToPlayer()
                }
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // GAPLESS HELPERS
    // ════════════════════════════════════════════════════════════════════════

    // Build MediaItem dengan MediaId = song.id.
    // MediaId penting untuk identifikasi di onMediaItemTransition.
    private fun buildMediaItem(song: Song, url: String): MediaItem =
        MediaItem.Builder()
            .setUri(url)
            .setMediaId(song.id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setArtworkUri(Uri.parse(song.thumbnailUrl))
                    .build()
            )
            .build()

    // Fetch URL dengan retry + gunakan cache kalau tersedia.
    // PENTING: Tidak pakai prefetchCache.remove() agar URL bisa tetap di-cache
    // untuk penggunaan berikutnya (misal saat error retry).
    // Cache hanya di-invalidate secara eksplisit di onPlayerError.
    private suspend fun getCachedUrlOrFetch(songId: String): String {
        val cached = prefetchCache[songId]
        if (cached != null && System.currentTimeMillis() - cached.second < PREFETCH_TTL_MS) {
            return cached.first
        }
        var lastError: Exception? = null
        for (attempt in 0 until MAX_FETCH_ATTEMPTS) {
            try {
                val url = repository.getStreamUrl(songId)
                // Simpan ke cache untuk penggunaan berikutnya
                manageCacheSize()
                prefetchCache[songId] = url to System.currentTimeMillis()
                return url
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.w(TAG, "getCachedUrlOrFetch: attempt ${attempt + 1}/$MAX_FETCH_ATTEMPTS gagal untuk songId=$songId — ${e.javaClass.simpleName}: ${e.message}")
                if (attempt < MAX_FETCH_ATTEMPTS - 1) {
                    delay(1_000L * (attempt + 1)) // backoff: 1s, 2s
                }
            }
        }
        throw lastError!!
    }

    // Bersihkan cache yang sudah expired atau kalau sudah terlalu banyak
    private fun manageCacheSize() {
        if (prefetchCache.size >= MAX_PREFETCH_CACHE_SIZE) {
            val now = System.currentTimeMillis()
            val expiredKeys = prefetchCache.entries
                .filter { (_, v) -> now - v.second >= PREFETCH_TTL_MS }
                .map { it.key }
            expiredKeys.forEach { prefetchCache.remove(it) }
            if (prefetchCache.size >= MAX_PREFETCH_CACHE_SIZE) {
                prefetchCache.clear()
            }
        }
    }

    // Peek lagu berikutnya dari QueueManager secara atomik (tanpa advance index).
    private fun peekNextSong(): Song? {
        if (queueManager.repeatMode.value == RepeatMode.ONE) return null
        return queueManager.peekNext()
    }

    // Jadwalkan add lagu berikutnya ke ExoPlayer untuk gapless playback.
    //
    // Delay 8 detik sebelum fetch URL agar:
    //   1. ExoPlayer punya cukup waktu buffer current song (terutama koneksi lambat)
    //   2. Tidak bersaing bandwidth dengan buffering audio current song
    //   3. Fetch URL next song (NewPipeExtractor) yang berat tidak rebutan network
    //      dengan ExoPlayer yang lagi agresif buffer di awal playback
    //
    // Sebelumnya delay 3s — terlalu singkat, NewPipeExtractor.getStreamUrl() parse
    // full YouTube page dan bisa rebutan bandwidth → choppy audio di awal lagu.
    private fun scheduleAddNextToPlayer() {
        addNextJob?.cancel()

        // Jangan add next kalau RepeatMode.ONE — ExoPlayer handle sendiri
        if (queueManager.repeatMode.value == RepeatMode.ONE) return

        addNextJob = serviceScope.launch {
            delay(8_000) // FIX BUG LAG: naikkan dari 3s ke 8s

            try {
                val nextSong = peekNextSong() ?: return@launch

                // Cek apakah lagu ini sudah ada di playerQueue (hindari double-add)
                if (playerQueue.any { it.id == nextSong.id }) return@launch

                // Cek lagi repeatMode karena bisa berubah selama delay
                if (queueManager.repeatMode.value == RepeatMode.ONE) return@launch

                // Fetch URL — pakai cache kalau ada, fallback ke network
                // Hanya 2 attempt untuk prefetch (lebih ringan dari main fetch)
                val url = try {
                    withContext(Dispatchers.IO) {
                        val cached = prefetchCache[nextSong.id]
                        if (cached != null && System.currentTimeMillis() - cached.second < PREFETCH_TTL_MS) {
                            cached.first
                        } else {
                            val fetched = repository.getStreamUrl(nextSong.id)
                            manageCacheSize()
                            prefetchCache[nextSong.id] = fetched to System.currentTimeMillis()
                            fetched
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "scheduleAddNext: gagal fetch URL untuk ${nextSong?.id}", e)
                    // Gagal fetch URL untuk next song — tidak masalah.
                    // ExoPlayer akan fallback ke STATE_ENDED → playNextAuto()
                    return@launch
                }

                // Verifikasi masih relevan: current song belum berubah
                // (user tidak skip selama kita fetch URL)
                val currentPlayerSong = playerQueue.firstOrNull()
                if (currentPlayerSong?.id != currentSong?.id) return@launch

                // Add ke ExoPlayer — ini yang membuat ExoPlayer mulai buffer audio
                // data lagu berikutnya di background!
                val mediaItem = buildMediaItem(nextSong, url)
                player.addMediaItem(mediaItem)
                playerQueue.addLast(nextSong)

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "scheduleAddNext: exception tak terduga", e)
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // playSong
    // ════════════════════════════════════════════════════════════════════════

    fun playSong(
        song: Song,
        userInitiated: Boolean = false,
        moodHint: String? = null,
        sourceQuery: String? = null
    ) {
        Log.d(TAG, "playSong: ${song.title} | userInitiated=$userInitiated | prevSong=${currentSong?.title}")
        isHandlingError.set(false)
        consecutiveErrorCount = 0

        errorRetryJob?.cancel()
        currentPlayJob?.cancel()
        // Cancel job pre-queue lagu berikutnya — akan dijadwalkan ulang setelah
        // lagu baru mulai play
        addNextJob?.cancel()

        currentPlayJob = serviceScope.launch {
            try {
                if (currentSong != null && currentSong?.id != song.id) {
                    recordCurrentPlay()
                }

                currentSong = song
                currentMoodHint = moodHint ?: queueManager.currentMoodHint.value
                currentSourceQuery = sourceQuery ?: queueManager.currentSourceQuery.value
                songStartTime = 0L
                accumulatedDuration = 0L
                hasRecordedForCurrentSong = false
                // Reset volume penuh saat user memilih lagu manual; fade-in lembut jika auto-advance + crossfade aktif
                if (!userInitiated && settingsRepository.crossfadeSeconds.value > 0) {
                    fadeInSongId = song.id
                    crossfadeVolumeMultiplier = 0.12f
                } else {
                    fadeInSongId = null
                    crossfadeVolumeMultiplier = 1.0f
                }
                applyEffectiveVolume()
                broadcastWidgetUpdate(song, false) // isPlaying akan update via onIsPlayingChanged

                // Reset playerQueue — kita mulai fresh dengan lagu ini
                playerQueue.clear()
                playerQueue.addLast(song)

                // Fetch URL dengan retry + cache
                val streamUrl = getCachedUrlOrFetch(song.id)

                val mediaItem = buildMediaItem(song, streamUrl)

                // player.setMediaItem() otomatis:
                //   1. Clear semua MediaItem yang ada (termasuk pre-queued next song)
                //   2. Reset player ke STATE_IDLE
                //   3. Set item baru sebagai satu-satunya item
                // Ini yang benar — tidak perlu clearMediaItems() terpisah.
                player.setMediaItem(mediaItem)
                player.prepare()
                player.play()
                Log.d(TAG, "playSong: playing ${song.title}")

                // Jadwalkan pre-queue lagu berikutnya untuk gapless
                scheduleAddNextToPlayer()

            } catch (e: CancellationException) {
                // Jangan hapus playerQueue jika playSong() baru sudah mengambil alih
                if (currentSong?.id == song.id) {
                    playerQueue.clear()
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "playSong GAGAL untuk ${song.title} (id=${song.id}) — skip ke lagu berikutnya", e)
                if (currentSong?.id == song.id) {
                    playerQueue.clear()
                }
                playNextAuto()
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // Navigation helpers
    // ════════════════════════════════════════════════════════════════════════

    private fun playNextAuto() {
        val next = queueManager.next()
        Log.d(TAG, "playNextAuto — next=${next?.title}, index=${queueManager.currentIndex.value}")
        if (next != null) {
            playSong(next, userInitiated = false)
        } else {
            Log.d(TAG, "playNextAuto — queue habis, stopSelf()")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // FIX BUG #3: recordCurrentPlay menggunakan recordingScope
    // ════════════════════════════════════════════════════════════════════════

    private fun recordCurrentPlay() {
        if (hasRecordedForCurrentSong) return
        val song = currentSong ?: return

        // FIX: Snapshot durasi SEBELUM reset apapun.
        // Sebelumnya totalDuration dihitung lalu di-check, tapi ada window race
        // di mana onIsPlayingChanged bisa reset songStartTime = 0L di antara
        // perhitungan dan reset manual — menyebabkan durasi hilang & play tidak
        // terecord. Dengan snapshot atomik ini, nilai terkunci dulu baru direset.
        val snapshot = accumulatedDuration +
            if (songStartTime > 0L) System.currentTimeMillis() - songStartTime else 0L

        if (snapshot < 10_000) return

        // Tandai sudah direcord dan reset state SETELAH snapshot diambil.
        hasRecordedForCurrentSong = true
        songStartTime = 0L
        accumulatedDuration = 0L

        val moodHint = currentMoodHint
        val sourceQuery = currentSourceQuery

        appScope.launch {
            try {
                repository.recordPlay(
                    song = song,
                    durationListened = snapshot,
                    moodScreenHint = moodHint,
                    sourceQuery = sourceQuery
                )
            } catch (e: Exception) {
                Log.w(TAG, "recordPlay gagal untuk ${song.id}", e)
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // FIX BUG LAG: onTaskRemoved — cegah service di-kill saat swipe dari Recents
    // ════════════════════════════════════════════════════════════════════════
    //
    // Tanpa override ini, beberapa ROM (Xiaomi, Samsung, Oppo, Vivo — populer di
    // Indonesia) akan stop MusicService saat user swipe app dari Recent Apps,
    // bahkan jika musik sedang dimainkan. Akibatnya:
    //   - Audio glitch / patah sesaat sebelum service di-kill
    //   - Musik berhenti mendadak
    //   - Notifikasi media hilang
    //
    // Fix: hanya stop service kalau memang tidak sedang playing atau queue kosong.
    // Kalau masih playing → biarkan service hidup sebagai foreground service.
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (!player.playWhenReady || player.mediaItemCount == 0) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        // Jika masih playing → tidak melakukan apapun.
        // Service tetap hidup karena sudah startForeground() di onCreate().
    }

    // ════════════════════════════════════════════════════════════════════════
    // MediaSessionService
    // ════════════════════════════════════════════════════════════════════════

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    // ════════════════════════════════════════════════════════════════════════
    // onDestroy
    // ════════════════════════════════════════════════════════════════════════

    override fun onDestroy() {
        // Safety net: record lagu yang sedang berjalan via appScope (non-blocking, bertahan setelah onDestroy)
        recordCurrentPlay()

        // ── Cleanup ─────────────────────────────────────────────────────────
        sleepTimerManager.cancel()
        equalizerManager.release()
        crossfadeMonitorJob?.cancel()
        releaseLoudnessEnhancer()
        addNextJob?.cancel()       // GAPLESS: cancel pre-queue job
        errorRetryJob?.cancel()
        prefetchCache.clear()
        playerQueue.clear()        // GAPLESS: cleanup playerQueue

        serviceScope.cancel()

        mediaSession.release()
        player.release()
        super.onDestroy()
    }

    // ════════════════════════════════════════════════════════════════════════
    // AUDIO ENHANCEMENTS: Volume Normalization & Crossfade
    // ════════════════════════════════════════════════════════════════════════

    private fun applyEffectiveVolume() {
        player.volume = (sleepVolumeMultiplier * crossfadeVolumeMultiplier).coerceIn(0f, 1f)
    }

    private fun applyVolumeNormalization(enabled: Boolean, sessionId: Int) {
        if (!enabled || sessionId <= 0) {
            releaseLoudnessEnhancer()
            return
        }
        try {
            if (loudnessEnhancer == null || loudnessSessionId != sessionId) {
                releaseLoudnessEnhancer()
                loudnessEnhancer = LoudnessEnhancer(sessionId).apply {
                    // +4.5 dB target gain dengan built-in dynamics compressor Android
                    // agar volume antar lagu YouTube terasa seragam tanpa clipping
                    setTargetGain(450)
                    setEnabled(true)
                }
                loudnessSessionId = sessionId
            } else {
                loudnessEnhancer?.setEnabled(true)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "LoudnessEnhancer tidak didukung di perangkat ini", t)
            releaseLoudnessEnhancer()
        }
    }

    private fun releaseLoudnessEnhancer() {
        try {
            loudnessEnhancer?.enabled = false
            loudnessEnhancer?.release()
        } catch (_: Throwable) {
        } finally {
            loudnessEnhancer = null
            loudnessSessionId = -1
        }
    }

    private fun restartCrossfadeMonitor(crossfadeSeconds: Int) {
        crossfadeMonitorJob?.cancel()
        if (crossfadeSeconds <= 0) {
            fadeInSongId = null
            crossfadeVolumeMultiplier = 1.0f
            applyEffectiveVolume()
            return
        }
        crossfadeMonitorJob = serviceScope.launch {
            val crossfadeMs = crossfadeSeconds * 1000L
            val fadeOutMs = (crossfadeMs * 0.55f).toLong().coerceAtLeast(800L)
            val fadeInMs  = (crossfadeMs * 0.45f).toLong().coerceAtLeast(800L)
            while (true) {
                delay(100L)
                if (!player.isPlaying) {
                    if (crossfadeVolumeMultiplier != 1.0f && fadeInSongId == null) {
                        crossfadeVolumeMultiplier = 1.0f
                        applyEffectiveVolume()
                    }
                    continue
                }
                val duration = player.duration
                val position = player.currentPosition
                if (duration <= crossfadeMs + 2_000L || position < 0L) {
                    if (crossfadeVolumeMultiplier != 1.0f) {
                        crossfadeVolumeMultiplier = 1.0f
                        applyEffectiveVolume()
                    }
                    continue
                }
                val remaining = duration - position
                val hasNextTrack = player.hasNextMediaItem() ||
                    queueManager.repeatMode.value != RepeatMode.OFF ||
                    queueManager.peekNext() != null

                val targetMultiplier = when {
                    fadeInSongId != null && fadeInSongId == currentSong?.id && position < fadeInMs -> {
                        val t = (position.toFloat() / fadeInMs).coerceIn(0f, 1f)
                        // Smooth ease-out curve agar naik volume natural
                        0.08f + 0.92f * (1f - (1f - t) * (1f - t))
                    }
                    hasNextTrack && remaining in 1L..fadeOutMs -> {
                        val t = (remaining.toFloat() / fadeOutMs).coerceIn(0f, 1f)
                        // Smooth ease-in curve agar turun volume lembut menjelang perpindahan
                        0.08f + 0.92f * (t * t)
                    }
                    else -> {
                        if (fadeInSongId == currentSong?.id && position >= fadeInMs) {
                            fadeInSongId = null
                        }
                        1.0f
                    }
                }
                if (kotlin.math.abs(targetMultiplier - crossfadeVolumeMultiplier) > 0.01f) {
                    crossfadeVolumeMultiplier = targetMultiplier
                    applyEffectiveVolume()
                }
            }
        }
    }
}
