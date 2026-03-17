package com.example.secureselfievault.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Singleton that holds the lock state of the app.
 * Observed by Compose — any component can trigger a lock without needing navController.
 */
object AppLockState {
    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked

    fun lock() { _locked.value = true }
    fun unlock() { _locked.value = false }
    fun isLocked() = _locked.value
}
