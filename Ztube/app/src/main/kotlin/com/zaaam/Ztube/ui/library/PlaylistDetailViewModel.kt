package com.zaaam.Ztube.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.model.Video
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    private val library: LibraryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val playlistId: Long = savedStateHandle.get<String>("playlistId")?.toLongOrNull() ?: 0L

    val items: StateFlow<List<Video>> =
        library.playlistItems(playlistId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun remove(videoId: String) = viewModelScope.launch { library.removeFromPlaylist(playlistId, videoId) }
}
