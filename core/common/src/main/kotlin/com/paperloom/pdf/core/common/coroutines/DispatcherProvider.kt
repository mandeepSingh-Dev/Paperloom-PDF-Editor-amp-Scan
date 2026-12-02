/**
 * Injectable coroutine dispatchers (`core:common`, P2.1).
 *
 * Code never references `Dispatchers.IO` / `Dispatchers.Main` directly; it receives a
 * [DispatcherProvider] so unit tests can swap in a test dispatcher (`TestDispatcherProvider` in
 * `core:testing`) and run deterministically. The app binds [DefaultDispatcherProvider] with Hilt.
 */
package com.paperloom.pdf.core.common.coroutines

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** The dispatchers the app uses. */
interface DispatcherProvider {

    /** File and PDF work (blocking I/O). All repository work runs here (CLAUDE.md). */
    val io: CoroutineDispatcher

    /** CPU-heavy work such as image downscaling or text search over many pages. */
    val default: CoroutineDispatcher

    /** UI updates. Requires the Android main looper at runtime. */
    val main: CoroutineDispatcher
}

/** Production dispatchers backed by [Dispatchers]. */
object DefaultDispatcherProvider : DispatcherProvider {
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
    override val main: CoroutineDispatcher get() = Dispatchers.Main
}
