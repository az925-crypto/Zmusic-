package com.zaaam.Zmusic.util

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SleepTimerManager — Countdown timer otomatis untuk menghentikan pemutaran musik.
 *
 * Cara kerja:
 * - Singleton, diakses PlayerViewModel (UI) dan MusicService (pause).
 * - [timerFinished] SharedFlow di-collect MusicService → player.pause().
 * - [remainingMs] StateFlow dipakai PlayerScreen untuk tampilkan sisa waktu.
 * - [isActive] StateFlow untuk state toggle button di UI.
 */
@Singleton
class SleepTimerManager @Inject constructor() {

    // ── State flows ───────────────────────────────────────────────────────

    private val _remainingMs = MutableStateFlow<Long?>(null)
    /** Sisa waktu dalam milidetik. null = timer tidak aktif. */
    val remainingMs: StateFlow<Long?> = _remainingMs.asStateFlow()

    private val _isActive = MutableStateFlow(false)
    /** true jika timer sedang berjalan. */
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    private val _stopAtEndOfSong = MutableStateFlow(false)
    /** true jika mode berhenti di akhir lagu sedang aktif. */
    val stopAtEndOfSong: StateFlow<Boolean> = _stopAtEndOfSong.asStateFlow()

    private val _timerFinished = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Emit saat timer habis — diobserve MusicService untuk pause player. */
    val timerFinished: SharedFlow<Unit> = _timerFinished.asSharedFlow()

    private val _volumeMultiplier = MutableStateFlow(1.0f)
    /** Multiplier volume (1.0f -> 0.0f) saat memasuki detik-detik terakhir timer. */
    val volumeMultiplier: StateFlow<Float> = _volumeMultiplier.asStateFlow()

    // ── Internal ──────────────────────────────────────────────────────────

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var timerJob: Job? = null

    companion object {
        private const val FADE_OUT_DURATION_MS = 15_000L
    }

    // ── Public API ────────────────────────────────────────────────────────

    /**
     * Mulai sleep timer berbasis durasi menit.
     * @param minutes Durasi dalam menit (5, 10, 15, 20, 30, 45, 60).
     */
    fun start(minutes: Int) {
        if (minutes <= 0) return
        cancel() // batalkan timer sebelumnya jika ada

        val totalMs = minutes * 60_000L
        val endTimeMs = SystemClock.elapsedRealtime() + totalMs
        _remainingMs.value = totalMs
        _stopAtEndOfSong.value = false
        _isActive.value = true
        _volumeMultiplier.value = 1.0f

        timerJob = scope.launch {
            while (true) {
                val remaining = (endTimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                _remainingMs.value = remaining

                if (remaining <= 0L) break

                if (remaining <= FADE_OUT_DURATION_MS) {
                    val progress = (remaining.toFloat() / FADE_OUT_DURATION_MS).coerceIn(0f, 1f)
                    _volumeMultiplier.value = progress
                } else {
                    _volumeMultiplier.value = 1.0f
                }

                delay(minOf(1_000L, remaining))
            }
            // Waktu habis → emit signal ke MusicService.
            // Jangan langsung reset _volumeMultiplier ke 1.0f di sini (race: bisa
            // menaikkan volume ke 100% sesaat sebelum player.pause()).
            // MusicService akan memanggil resetVolumeMultiplier() setelah pause.
            _volumeMultiplier.value = 0f
            _isActive.value = false
            _remainingMs.value = null
            _timerFinished.tryEmit(Unit)
        }
    }

    /** Dipanggil MusicService setelah player.pause() selesai agar volume pulih untuk play berikutnya. */
    fun resetVolumeMultiplier() {
        _volumeMultiplier.value = 1.0f
    }

    /**
     * Mulai sleep timer yang otomatis berhenti tepat saat lagu saat ini selesai diputar.
     */
    fun startEndOfSong() {
        cancel()
        _stopAtEndOfSong.value = true
        _isActive.value = true
    }

    /** Batalkan timer yang sedang berjalan. */
    fun cancel() {
        timerJob?.cancel()
        timerJob = null
        _isActive.value = false
        _stopAtEndOfSong.value = false
        _remainingMs.value = null
        _volumeMultiplier.value = 1.0f
    }
}

// ── Extension ─────────────────────────────────────────────────────────────

/** Format sisa waktu menjadi "MM:SS" untuk ditampilkan di UI. */
fun Long.toTimerString(): String {
    val minutes = this / 60_000L
    val seconds = (this % 60_000L) / 1_000L
    return "%d:%02d".format(minutes, seconds)
}
