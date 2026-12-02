/**
 * Application class for Paperloom (`:app` module, composition root).
 *
 * `@HiltAndroidApp` makes Hilt generate the app-wide dependency graph; every `@AndroidEntryPoint`
 * activity and `@HiltViewModel` gets its dependencies from it. It is registered in
 * `AndroidManifest.xml` via `android:name`.
 *
 * Startup (keep `onCreate` fast; target cold start < 1.5 s):
 * - P1.6: StrictMode in debug builds (LeakCanary installs itself; nothing to call).
 * - P1.7: plant the Timber tree behind the `Logger` facade.
 * - Later: P4.1 `PDFBoxResourceLoader.init()`, P4.3 stale temp-file cleanup (background),
 *   P7.5 Hilt-aware WorkManager configuration.
 */
package com.paperloom.pdf

import android.app.Application
import android.os.StrictMode
import com.paperloom.pdf.logging.ReleaseTree
import dagger.hilt.android.HiltAndroidApp
import timber.log.Timber

/** Process-wide entry point; hosts the Hilt component for the whole app. */
@HiltAndroidApp
class PaperloomApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Logging first, so anything that fails later in startup can be logged.
        Timber.plant(if (BuildConfig.DEBUG) Timber.DebugTree() else ReleaseTree())
        if (BuildConfig.DEBUG) enableStrictMode()
    }

    /**
     * Debug-only StrictMode: logs disk/network access on the main thread and leaked closeables
     * (unclosed PDF streams, cursors). `penaltyLog` rather than `penaltyDeath`, because some
     * androidx/Play services libraries trip it during startup and crashing on those would block
     * development. Check logcat for "StrictMode" when working on file or PDF code.
     */
    private fun enableStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .detectCustomSlowCalls()
                .penaltyLog()
                .build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects()
                .detectLeakedSqlLiteObjects()
                .detectActivityLeaks()
                .detectLeakedRegistrationObjects()
                .penaltyLog()
                .build()
        )
    }
}
