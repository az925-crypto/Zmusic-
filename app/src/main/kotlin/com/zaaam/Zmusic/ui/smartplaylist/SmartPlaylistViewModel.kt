package com.zaaam.Zmusic.ui.smartplaylist

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaaam.Zmusic.data.MusicRepository
import com.zaaam.Zmusic.model.Song
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SmartPlaylist(
    val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val songs: List<Song>,
    val isLoading: Boolean = false
)

@HiltViewModel
class SmartPlaylistViewModel @Inject constructor(
    private val repository: MusicRepository
) : ViewModel() {

    private val _playlists = MutableStateFlow<List<SmartPlaylist>>(emptyList())
    val playlists: StateFlow<List<SmartPlaylist>> = _playlists.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadAll()
    }

    fun loadAll() {
        loadJob?.cancel()
        _isLoading.value = true
        loadJob = viewModelScope.launch {
            try {
                val topPicksDeferred = async {
                    try { repository.generateTopPicksPlaylist() }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { Log.w("ZmusicSmartPL", "topPicks gagal", e); emptyList() }
                }
                val moodMixDeferred = async {
                    try { repository.generateMoodMixPlaylist() }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { Log.w("ZmusicSmartPL", "moodMix gagal", e); emptyList() }
                }
                val recentFavesDeferred = async {
                    try { repository.generateRecentFavesPlaylist() }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) { Log.w("ZmusicSmartPL", "recentFaves gagal", e); emptyList() }
                }

                val topPicks    = topPicksDeferred.await()
                val moodMix     = moodMixDeferred.await()
                val recentFaves = recentFavesDeferred.await()

                _playlists.value = buildList {
                    if (topPicks.isNotEmpty()) add(SmartPlaylist(
                        id          = "top_picks",
                        name        = "Top Picks",
                        description = "Lagu-lagu yang paling sering kamu putar",
                        iconKey     = "fire",
                        songs       = topPicks
                    ))
                    if (moodMix.isNotEmpty()) add(SmartPlaylist(
                        id          = "mood_mix",
                        name        = "Mood Mix",
                        description = "Sesuai mood pendengaranmu belakangan ini",
                        iconKey     = "sparkles",
                        songs       = moodMix
                    ))
                    if (recentFaves.isNotEmpty()) add(SmartPlaylist(
                        id          = "recent_faves",
                        name        = "Recent Faves",
                        description = "Lagu baru yang sudah kamu putar berkali-kali",
                        iconKey     = "favorite",
                        songs       = recentFaves
                    ))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("ZmusicSmartPL", "loadAll gagal", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}
