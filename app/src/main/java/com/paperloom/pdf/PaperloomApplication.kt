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
 * - P4.1: `PdfEngine.initialize()` (PdfBox resources) before anything can use PdfBox.
 * - P4.3: stale temp-file cleanup and low-storage check, on a background coroutine.
 * - P4.2: `onTrimMemory` shrinks the page bitmap cache.
 * - Later: P7.5 Hilt-aware WorkManager configuration.
 */
package com.paperloom.pdf

import android.app.Application
import android.os.StrictMode
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.pdf.PdfEngine
import com.paperloom.pdf.core.pdf.cache.BitmapMemoryCache
import com.paperloom.pdf.di.ApplicationScope
import com.paperloom.pdf.logging.ReleaseTree
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber

/** Process-wide entry point; hosts the Hilt component for the whole app. */
@HiltAndroidApp
class PaperloomApplication : Application() {

    /** Scratch-folder manager; cleaned on startup (P4.3). Injected in `super.onCreate()`. */
    @Inject
    lateinit var tempFileManager: TempFileManager

    /** Page bitmap cache; trimmed on memory pressure (P4.2). */
    @Inject
    lateinit var bitmapMemoryCache: BitmapMemoryCache

    /** Process-lifetime scope for startup work that must not block the main thread. */
    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        // Logging first, so anything that fails later in startup can be logged.
        Timber.plant(if (BuildConfig.DEBUG) Timber.DebugTree() else ReleaseTree())
        if (BuildConfig.DEBUG) enableStrictMode()
        // Before any PdfBox use (ADR-004). Cheap: assets load lazily.
        PdfEngine.initialize(this)
        // Disk work off the main thread: delete temp folders left by a killed process, and purge
        // caches if storage is low. Nothing waits for it.
        applicationScope.launch {
            tempFileManager.cleanStaleFiles()
            tempFileManager.freeSpaceIfLow()
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        bitmapMemoryCache.onTrimMemory(level)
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
