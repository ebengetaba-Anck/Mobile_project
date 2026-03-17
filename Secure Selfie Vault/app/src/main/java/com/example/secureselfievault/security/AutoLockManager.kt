package com.example.secureselfievault.security

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AutoLockManager(private val onLock: () -> Unit) {

    private val scope = CoroutineScope(Dispatchers.Main)
    private var lockJob: Job? = null
    private var timeoutSeconds: Long = 30L

    fun setTimeoutSeconds(seconds: Long) {
        timeoutSeconds = seconds
    }

    /** Call on any user interaction to reset the inactivity timer. */
    fun resetTimer() {
        lockJob?.cancel()
        lockJob = scope.launch {
            delay(timeoutSeconds * 1000L)
            onLock()
        }
    }

    /** Stop the timer (e.g. when app is already locked). */
    fun stopTimer() {
        lockJob?.cancel()
        lockJob = null
    }

    fun lockApp() {
        stopTimer()
        onLock()
    }
}
