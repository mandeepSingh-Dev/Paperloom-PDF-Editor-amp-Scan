/**
 * JUnit rule that replaces `Dispatchers.Main` with a test dispatcher (`core:testing`, P2.1/P2.4).
 *
 * ViewModels launch in `viewModelScope`, which uses `Dispatchers.Main`; that dispatcher doesn't
 * exist in local JVM tests. Add `@get:Rule val mainDispatcherRule = MainDispatcherRule()` to every
 * ViewModel test.
 */
package com.paperloom.pdf.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Sets [testDispatcher] as Main before each test and restores the real Main afterwards.
 *
 * @param testDispatcher defaults to unconfined, so launched coroutines run eagerly and state
 *   can be asserted right after calling a ViewModel method.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {

    override fun starting(description: Description) = Dispatchers.setMain(testDispatcher)

    override fun finished(description: Description) = Dispatchers.resetMain()
}
