/**
 * Lifecycle-aware collection of a ViewModel's one-off effects (`core:ui`, P2.1).
 *
 * Use once per screen: `CollectEffects(viewModel.effects) { effect -> ... }`. Effects are only
 * collected while the screen is at least STARTED, so navigation never fires from a backgrounded
 * screen; effects sent meanwhile wait in the ViewModel's channel.
 */
package com.paperloom.pdf.core.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.Flow

/**
 * Collects [effects] while the lifecycle is STARTED and passes each one to [onEffect].
 *
 * @param effects the ViewModel's `effects` flow.
 * @param onEffect handles one effect; the latest lambda is always used, without restarting
 *   collection on recomposition.
 */
@Composable
fun <Effect> CollectEffects(effects: Flow<Effect>, onEffect: suspend (Effect) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnEffect by rememberUpdatedState(onEffect)
    LaunchedEffect(effects, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            effects.collect { currentOnEffect(it) }
        }
    }
}
