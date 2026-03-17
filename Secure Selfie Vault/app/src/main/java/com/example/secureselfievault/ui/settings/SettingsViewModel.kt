package com.example.secureselfievault.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secureselfievault.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(context: Context) : ViewModel() {

    private val repo = SettingsRepository(context)

    val lockTimeoutSeconds: StateFlow<Long> = repo.lockTimeoutSeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 30L)

    fun setLockTimeout(seconds: Long) {
        viewModelScope.launch { repo.setLockTimeout(seconds) }
    }
}
