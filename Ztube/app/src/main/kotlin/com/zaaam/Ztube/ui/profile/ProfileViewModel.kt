package com.zaaam.Ztube.ui.profile

import androidx.lifecycle.ViewModel
import com.zaaam.Ztube.data.AppPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val prefs: AppPrefs
) : ViewModel() {
    val name: StateFlow<String> = prefs.displayName
    val incognito: StateFlow<Boolean> = prefs.incognito

    fun setName(n: String) = prefs.setDisplayName(n)
    fun setIncognito(on: Boolean) = prefs.setIncognito(on)
}
