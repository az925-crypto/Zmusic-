package com.zaaam.Zmusic.data

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences("zmusic_settings", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_FLOATING_BUBBLE      = "floating_bubble_enabled"
        private const val KEY_MAX_CACHE_MB         = "max_cache_mb"
        private const val KEY_CROSSFADE_SECONDS    = "crossfade_seconds"
        private const val KEY_VOLUME_NORMALIZATION = "volume_normalization_enabled"
        const val DEFAULT_MAX_CACHE_MB             = 512   // 512 MB default
        val CACHE_SIZE_OPTIONS                     = listOf(256, 512, 1024, 2048) // MB
        val CROSSFADE_OPTIONS                      = listOf(0, 3, 5, 8, 12)       // detik
    }

    // ── Floating Bubble ───────────────────────────────────────────────────

    private val _floatingBubbleEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_FLOATING_BUBBLE, false)
    )
    val floatingBubbleEnabled: StateFlow<Boolean> = _floatingBubbleEnabled.asStateFlow()

    fun setFloatingBubbleEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_FLOATING_BUBBLE, enabled) }
        _floatingBubbleEnabled.value = enabled
    }

    fun isFloatingBubbleEnabled(): Boolean =
        prefs.getBoolean(KEY_FLOATING_BUBBLE, false)

    // ── Cache Size Limit ──────────────────────────────────────────────────

    private val _maxCacheMb = MutableStateFlow(
        prefs.getInt(KEY_MAX_CACHE_MB, DEFAULT_MAX_CACHE_MB)
    )
    val maxCacheMb: StateFlow<Int> = _maxCacheMb.asStateFlow()

    fun setMaxCacheMb(mb: Int) {
        prefs.edit { putInt(KEY_MAX_CACHE_MB, mb) }
        _maxCacheMb.value = mb
    }

    fun getMaxCacheMb(): Int = prefs.getInt(KEY_MAX_CACHE_MB, DEFAULT_MAX_CACHE_MB)

    // ── Crossfade (0 = mati, 3/5/8/12 detik) ──────────────────────────────

    private val _crossfadeSeconds = MutableStateFlow(
        prefs.getInt(KEY_CROSSFADE_SECONDS, 0)
    )
    val crossfadeSeconds: StateFlow<Int> = _crossfadeSeconds.asStateFlow()

    fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 12)
        prefs.edit { putInt(KEY_CROSSFADE_SECONDS, clamped) }
        _crossfadeSeconds.value = clamped
    }

    // ── Normalisasi Volume (LoudnessEnhancer) ─────────────────────────────

    private val _volumeNormalizationEnabled = MutableStateFlow(
        prefs.getBoolean(KEY_VOLUME_NORMALIZATION, false)
    )
    val volumeNormalizationEnabled: StateFlow<Boolean> = _volumeNormalizationEnabled.asStateFlow()

    fun setVolumeNormalizationEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_VOLUME_NORMALIZATION, enabled) }
        _volumeNormalizationEnabled.value = enabled
    }
}

