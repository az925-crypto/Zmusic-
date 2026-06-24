package com.zaaam.Ztube.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.model.Video
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FeedState {
    data object Loading : FeedState
    data class Success(val videos: List<Video>) : FeedState
    data class Error(val message: String) : FeedState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: VideoRepository,
    library: LibraryRepository
) : ViewModel() {

    // Riwayat buat baris "Lanjut nonton" (kalau ada).
    val history: StateFlow<List<Video>> =
        library.history(10).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories = listOf("Semua", "Musik", "Game", "Berita", "Olahraga", "Film", "Live")

    private val _category = MutableStateFlow("Semua")
    val category: StateFlow<String> = _category.asStateFlow()

    private val _feed = MutableStateFlow<FeedState>(FeedState.Loading)
    val feed: StateFlow<FeedState> = _feed.asStateFlow()

    init { loadFeed("Semua") }

    fun selectCategory(cat: String) {
        if (cat == _category.value) return
        _category.value = cat
        loadFeed(cat)
    }

    fun refresh() = loadFeed(_category.value)

    private fun loadFeed(cat: String) {
        viewModelScope.launch {
            _feed.value = FeedState.Loading
            try {
                val vids = if (cat == "Semua") repository.getTrending()
                           else repository.search("$cat trending")
                _feed.value = if (vids.isEmpty()) FeedState.Error("Feed kosong. Coba lagi.")
                              else FeedState.Success(vids)
            } catch (e: Exception) {
                _feed.value = FeedState.Error(e.message ?: "Gagal memuat feed. Cek koneksi.")
            }
        }
    }
}
