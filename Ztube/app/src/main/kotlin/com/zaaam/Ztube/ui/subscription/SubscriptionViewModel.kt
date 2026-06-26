package com.zaaam.Ztube.ui.subscription

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.data.local.SubscriptionEntity
import com.zaaam.Ztube.model.Video
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SubFeedState {
    data object Loading : SubFeedState
    data object Empty : SubFeedState
    data class Success(val videos: List<Video>) : SubFeedState
}

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val repository: VideoRepository,
    private val library: LibraryRepository
) : ViewModel() {

    val channels: StateFlow<List<SubscriptionEntity>> =
        library.subscriptions().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _feed = MutableStateFlow<SubFeedState>(SubFeedState.Loading)
    val feed: StateFlow<SubFeedState> = _feed

    init { loadFeed() }

    fun loadFeed() {
        viewModelScope.launch {
            _feed.value = SubFeedState.Loading
            val subs = library.subscriptionsOnce()
            if (subs.isEmpty()) { _feed.value = SubFeedState.Empty; return@launch }
            val vids = mutableListOf<Video>()
            for (s in subs.take(10)) {
                vids += repository.getChannelVideos(s.channelUrl, 6)
            }
            val unique = vids.distinctBy { it.id }
            _feed.value = if (unique.isEmpty()) SubFeedState.Empty else SubFeedState.Success(unique)
        }
    }
}
