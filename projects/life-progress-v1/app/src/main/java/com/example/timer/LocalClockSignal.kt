package com.example.timer

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight in-process signal emitted whenever system date, clock, or timezone changes
 * so active ViewModels immediately recalculate current-day elapsed and unallocated time.
 */
object LocalClockSignal {
    private val _clockEpochMillis = MutableStateFlow(System.currentTimeMillis())
    val clockEpochMillis: StateFlow<Long> = _clockEpochMillis.asStateFlow()

    fun notifyClockChanged(nowMillis: Long = System.currentTimeMillis()) {
        _clockEpochMillis.value = nowMillis
    }
}
