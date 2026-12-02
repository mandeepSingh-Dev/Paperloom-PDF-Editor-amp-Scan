/**
 * [DispatcherProvider] for tests: every dispatcher is the same test dispatcher
 * (`core:testing`, P2.1/P2.4).
 *
 * Pass it to repositories and use cases under test so "IO" work runs on the test scheduler and
 * `runTest` controls virtual time. Share the dispatcher with [MainDispatcherRule] when a test
 * covers both a ViewModel and what it calls.
 */
package com.paperloom.pdf.core.testing

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** Routes io/default/main to [testDispatcher]. */
@OptIn(ExperimentalCoroutinesApi::class)
class TestDispatcherProvider(val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()) : DispatcherProvider {
    override val io: CoroutineDispatcher get() = testDispatcher
    override val default: CoroutineDispatcher get() = testDispatcher
    override val main: CoroutineDispatcher get() = testDispatcher
}
