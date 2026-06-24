package com.zaaam.Ztube.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zaaam.Ztube.data.VideoRepository
import com.zaaam.Ztube.model.Video
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Success(val videos: List<Video>) : SearchState
    data object Empty : SearchState
    data class Error(val message: String) : SearchState
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: VideoRepository
) : ViewModel() {

    private val _state = MutableStateFlow<SearchState>(SearchState.Idle)
    val state: StateFlow<SearchState> = _state.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    fun onQueryChange(q: String) {
        _query.value = q
    }

    fun search(q: String) {
        val trimmed = q.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _state.value = SearchState.Loading
            try {
                val results = repository.search(trimmed)
                _state.value = if (results.isEmpty()) SearchState.Empty
                               else SearchState.Success(results)
            } catch (e: Exception) {
                _state.value = SearchState.Error(e.message ?: "Pencarian gagal. Cek koneksi.")
            }
        }
    }

    fun clear() {
        _query.value = ""
        _state.value = SearchState.Idle
    }
}
