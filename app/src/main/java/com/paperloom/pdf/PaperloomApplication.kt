/**
 * Application class for Paperloom (`:app` module, composition root).
 *
 * `@HiltAndroidApp` makes Hilt generate the app-wide dependency graph; every `@AndroidEntryPoint`
 * activity and `@HiltViewModel` gets its dependencies from it. It is registered in
 * `AndroidManifest.xml` via `android:name`.
 *
 * Startup work added in later steps (keep `onCreate` fast; target cold start < 1.5 s):
 * - P1.6: StrictMode in debug builds.
 * - P1.7: plant the Timber tree behind the `Logger` facade.
 * - P4.1: `PDFBoxResourceLoader.init()` before any PdfBox call.
 * - P4.3: clean stale temp files (in the background, not on the main thread).
 * - P7.5: provide the Hilt-aware WorkManager configuration.
 */
package com.paperloom.pdf

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Process-wide entry point; hosts the Hilt component for the whole app. */
@HiltAndroidApp
class PaperloomApplication : Application()
