package com.kvrae.easykitchen.presentation.miscellaneous.kit

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Long enough for the spinner to be seen when the answer is immediate. */
private const val MIN_VISIBLE_MILLIS = 600L

/** Pull to refresh for a ViewModel: [isRefreshing] stays true until the work is really finished. */
class Refresher(private val scope: CoroutineScope) {
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Runs [work], which returns when the data has been loaded. Does nothing while a refresh is running. */
    fun refresh(work: suspend () -> Unit) {
        if (!_isRefreshing.compareAndSet(expect = false, update = true)) return
        scope.launch {
            try {
                coroutineScope {
                    launch { delay(MIN_VISIBLE_MILLIS) }
                    work()
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }
}
