/**
 * Unit tests for [BaseViewModel] (`core:ui`, P2.1): state updates and exactly-once effects.
 */
package com.paperloom.pdf.core.ui.state

import com.paperloom.pdf.core.testing.MainDispatcherRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BaseViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private data class CounterState(val count: Int = 0)

    private sealed interface CounterEvent {
        data object Increment : CounterEvent
        data object Finish : CounterEvent
    }

    private sealed interface CounterEffect {
        data class Done(val total: Int) : CounterEffect
    }

    private class CounterViewModel : BaseViewModel<CounterState, CounterEvent, CounterEffect>(CounterState()) {
        override fun onEvent(event: CounterEvent) = when (event) {
            CounterEvent.Increment -> setState { copy(count = count + 1) }
            CounterEvent.Finish -> sendEffect(CounterEffect.Done(currentState.count))
        }
    }

    @Test
    fun eventsUpdateState() {
        val vm = CounterViewModel()
        repeat(3) { vm.onEvent(CounterEvent.Increment) }
        assertEquals(CounterState(count = 3), vm.state.value)
    }

    @Test
    fun effectSentBeforeCollectionIsDeliveredOnce() = runTest {
        val vm = CounterViewModel()
        vm.onEvent(CounterEvent.Increment)
        vm.onEvent(CounterEvent.Finish)
        assertEquals(CounterEffect.Done(total = 1), vm.effects.first())
    }
}
