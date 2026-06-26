package com.zaaam.Ztube.ui.channel

import android.util.Base64
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.model.Channel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ChannelState {
    data object Loading : ChannelState
    data class Success(val channel: Channel) : ChannelState
    data class Error(val message: String) : ChannelState
}

@HiltViewModel
class ChannelViewModel @Inject constructor(
    private val repository: VideoRepository,
    private val library: LibraryRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val channelUrl: String =
        runCatching { String(Base64.decode(savedStateHandle.get<String>("channelB64").orEmpty(), Base64.URL_SAFE or Base64.NO_WRAP)) }
            .getOrDefault("")

    private val _state = MutableStateFlow<ChannelState>(ChannelState.Loading)
    val state: StateFlow<ChannelState> = _state

    val isSubscribed: StateFlow<Boolean> =
        library.isSubscribed(channelUrl).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.value = ChannelState.Loading
            try {
                _state.value = ChannelState.Success(repository.getChannel(channelUrl))
            } catch (e: Exception) {
                _state.value = ChannelState.Error(e.message ?: "Gagal memuat channel")
            }
        }
    }

    fun toggleSubscribe() {
        val s = _state.value as? ChannelState.Success ?: return
        viewModelScope.launch {
            if (isSubscribed.value) library.unsubscribe(channelUrl)
            else library.subscribe(channelUrl, s.channel.name, s.channel.avatarUrl)
        }
    }
}
