/**
 * Base class for every screen's ViewModel (`core:ui`, P2.1; pattern from CLAUDE.md / ADR-005).
 *
 * The pattern, in one picture:
 * ```
 * Screen ──onEvent(Event)──▶ ViewModel ──state: StateFlow<State>──▶ Screen renders it
 *                               └──effects: Flow<Effect>──▶ collected once (navigate, snackbar)
 * ```
 * - `State` is one immutable data class per screen; the screen only renders it.
 * - `Event` is a sealed interface of user actions; `onEvent` is the single entry point.
 * - `Effect` is a sealed interface of one-off actions that must not repeat on recomposition or
 *   rotation (navigation, showing a snackbar, opening the share sheet).
 *
 * Example:
 * ```
 * @HiltViewModel
 * class FilesViewModel @Inject constructor(...) :
 *     BaseViewModel<FilesState, FilesEvent, FilesEffect>(FilesState()) {
 *     override fun onEvent(event: FilesEvent) = when (event) {
 *         is FilesEvent.Open -> sendEffect(FilesEffect.OpenViewer(event.uri))
 *         FilesEvent.Refresh -> setState { copy(isLoading = true) }
 *     }
 * }
 * ```
 */
package com.paperloom.pdf.core.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Holds a screen's [State], receives its [Event]s and emits one-off [Effect]s.
 *
 * @param initialState the state shown before any event is handled.
 */
abstract class BaseViewModel<State : Any, Event : Any, Effect : Any>(initialState: State) : ViewModel() {

    private val mutableState = MutableStateFlow(initialState)

    /** Current screen state; collect with `collectAsStateWithLifecycle()`. */
    val state: StateFlow<State> = mutableState.asStateFlow()

    // A Channel (not a SharedFlow) so an effect sent while the screen is in the background is
    // kept and delivered once when it comes back, instead of being lost or replayed.
    private val effectChannel = Channel<Effect>(Channel.BUFFERED)

    /** One-off effects; collect with [CollectEffects]. Each effect is delivered exactly once. */
    val effects: Flow<Effect> = effectChannel.receiveAsFlow()

    /** The latest state, for reading inside event handlers. */
    protected val currentState: State get() = mutableState.value

    /** Handles a user action from the screen. The only way the UI talks to the ViewModel. */
    abstract fun onEvent(event: Event)

    /** Atomically replaces the state with the result of [reducer] applied to the current state. */
    protected fun setState(reducer: State.() -> State) = mutableState.update(reducer)

    /** Queues a one-off [effect] for the screen. */
    protected fun sendEffect(effect: Effect) {
        viewModelScope.launch { effectChannel.send(effect) }
    }
}
