package com.zaaam.Ztube.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.model.Video
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    library: LibraryRepository
) : ViewModel() {

    val history: StateFlow<List<Video>> =
        library.history(20).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Tracker lokal: video yang paling sering kamu buka.
    val mostWatched: StateFlow<List<Video>> =
        library.mostWatched(12).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val saved: StateFlow<List<Video>> =
        library.saved().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
