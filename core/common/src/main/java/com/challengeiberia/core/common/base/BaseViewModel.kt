package com.challengeiberia.core.common.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Base ViewModel implementing the MVI-style contract used by all features:
 * an immutable [State] exposed as [StateFlow], incoming [Event]s, and one-shot
 * [Effect]s exposed as a [SharedFlow].
 *
 * Subclasses handle events via [onEvent] and emit effects with [emitEffect].
 *
 * @param State the UI state type.
 * @param Event the incoming UI event type.
 * @param Effect the one-shot side-effect type.
 */
abstract class BaseViewModel<State : Any, Event, Effect>(
    initialState: State,
) : ViewModel() {

    private val _uiState = MutableStateFlow(initialState)
    val uiState: StateFlow<State> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<Effect>(extraBufferCapacity = 64)
    val effects: SharedFlow<Effect> = _effects.asSharedFlow()

    protected val currentState: State
        get() = _uiState.value

    protected fun setState(reduce: State.() -> State) {
        _uiState.value = _uiState.value.reduce()
    }

    /**
     * Emits a one-shot effect. Suspends only if the buffer is full; normally
     * returns immediately thanks to [extraBufferCapacity].
     */
    protected suspend fun emitEffect(effect: Effect) {
        _effects.emit(effect)
    }

    /** Entry point for the UI to dispatch events. */
    fun onEvent(event: Event) {
        handleEvent(event)
    }

    protected abstract fun handleEvent(event: Event)

    /** Convenience helper to launch coroutines bound to the ViewModel scope. */
    protected fun launch(block: suspend () -> Unit) = viewModelScope.launch {
        runCatching { block() }
    }
}
