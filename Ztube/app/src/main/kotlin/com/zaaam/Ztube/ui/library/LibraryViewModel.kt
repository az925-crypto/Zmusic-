package com.zaaam.Ztube.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.data.local.PlaylistEntity
import com.zaaam.Ztube.model.Video
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val library: LibraryRepository
) : ViewModel() {

    val history: StateFlow<List<Video>> =
        library.history(200).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saved: StateFlow<List<Video>> =
        library.saved().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liked: StateFlow<List<Video>> =
        library.liked().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> =
        library.playlists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun clearHistory() = viewModelScope.launch { library.clearHistory() }
    fun deletePlaylist(id: Long) = viewModelScope.launch { library.deletePlaylist(id) }
}
