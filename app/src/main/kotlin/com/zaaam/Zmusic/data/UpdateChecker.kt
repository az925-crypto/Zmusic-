package com.zaaam.Zmusic.data

import android.util.Log
import com.zaaam.Zmusic.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class UpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val releasePageUrl: String
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpdateAvailable(val info: UpdateInfo) : UpdateCheckState
    data object UpToDate : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

@Singleton
class UpdateChecker @Inject constructor() {

    companion object {
        private const val TAG = "ZmusicUpdateChecker"
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/az925-crypto/Zmusic-/releases/latest"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val state: StateFlow<UpdateCheckState> = _state.asStateFlow()

    private var hasCheckedThisSession = false

    suspend fun checkForUpdate(force: Boolean = false): UpdateCheckState {
        if (!force && hasCheckedThisSession) return _state.value
        _state.value = UpdateCheckState.Checking

        val result = withContext(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url(LATEST_RELEASE_API)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Zmusic-Android/${BuildConfig.VERSION_NAME}")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext UpdateCheckState.Error("Gagal memeriksa pembaruan (HTTP ${response.code})")
                    }
                    val body = response.body?.string().orEmpty()
                    if (body.isBlank()) {
                        return@withContext UpdateCheckState.Error("Respons kosong dari GitHub")
                    }

                    val json = JSONObject(body)
                    val tagName = json.optString("tag_name", "").trim()
                    val remoteVersion = tagName.removePrefix("v").removePrefix("V").trim()
                    val htmlUrl = json.optString("html_url", "https://github.com/az925-crypto/Zmusic-/releases")
                    val notes = json.optString("body", "").trim()

                    // Cari asset .apk langsung jika tersedia; fallback ke halaman release
                    var apkUrl = htmlUrl
                    val assets = json.optJSONArray("assets")
                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.optJSONObject(i) ?: continue
                            val name = asset.optString("name", "")
                            val dl = asset.optString("browser_download_url", "")
                            if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                                apkUrl = dl
                                break
                            }
                        }
                    }

                    hasCheckedThisSession = true
                    if (remoteVersion.isNotBlank() && isNewerVersion(remoteVersion, BuildConfig.VERSION_NAME)) {
                        UpdateCheckState.UpdateAvailable(
                            UpdateInfo(
                                versionName = remoteVersion,
                                tagName = tagName.ifBlank { "v$remoteVersion" },
                                releaseNotes = notes.ifBlank { "Pembaruan terbaru Zmusic sudah tersedia." },
                                downloadUrl = apkUrl,
                                releasePageUrl = htmlUrl
                            )
                        )
                    } else {
                        UpdateCheckState.UpToDate
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gagal cek update dari GitHub Releases", e)
                UpdateCheckState.Error("Tidak dapat terhubung ke GitHub")
            }
        }

        _state.value = result
        return result
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.removePrefix("v").removePrefix("V")
            .substringBefore('+')
            .split(".", "-")
            .mapNotNull { it.toIntOrNull() }
        val cParts = current.removePrefix("v").removePrefix("V")
            .substringBefore('+')
            .split(".", "-")
            .mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }
}
