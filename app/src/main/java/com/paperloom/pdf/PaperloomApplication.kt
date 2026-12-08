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
 * - P5.1: the singleton Coil `ImageLoader` knows how to load PDF thumbnails (`PdfThumbnailFetcher`).
 * - P6.1: ... and full viewer pages (`PdfPageFetcher`, on the viewer's shared render session).
 * - P7.5: WorkManager configuration with Hilt's worker factory ([Configuration.Provider]), so
 *   `ToolWorker` (core:work) gets its dependencies. WorkManager's own start-up initializer is
 *   removed in the manifest; it initialises on first use with [workManagerConfiguration].
 */
package com.paperloom.pdf

import android.app.Application
import android.os.StrictMode
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.pdf.PdfEngine
import com.paperloom.pdf.core.pdf.cache.BitmapMemoryCache
import com.paperloom.pdf.core.pdf.render.PageRenderer
import com.paperloom.pdf.core.pdf.render.RenderSessionCache
import com.paperloom.pdf.di.ApplicationScope
import com.paperloom.pdf.firebase.PaperloomFirebase
import com.paperloom.pdf.logging.ReleaseTree
import com.paperloom.pdf.thumbnail.PdfPageFetcher
import com.paperloom.pdf.thumbnail.PdfPageKeyer
import com.paperloom.pdf.thumbnail.PdfThumbnailFetcher
import com.paperloom.pdf.thumbnail.PdfThumbnailKeyer
import com.paperloom.pdf.core.work.scheduleTrashPruning
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import javax.inject.Provider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import timber.log.Timber

/** Process-wide entry point; hosts the Hilt component for the whole app. */
@HiltAndroidApp
class PaperloomApplication :
    Application(),
    SingletonImageLoader.Factory,
    Configuration.Provider {

    /** Creates `@HiltWorker` workers (P7.5). Injected in `super.onCreate()`, before WorkManager's first use. */
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    /** WorkManager's configuration (P7.5); read once, when WorkManager initialises on first use. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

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

    /** Starts Firebase services when enabled for this release. */
    @Inject
    internal lateinit var paperloomFirebase: PaperloomFirebase

    override fun onCreate() {
        super.onCreate()
        // Logging first, so anything that fails later in startup can be logged.
        Timber.plant(if (BuildConfig.DEBUG) Timber.DebugTree() else ReleaseTree())
        if (BuildConfig.DEBUG) enableStrictMode()
        // Before any PdfBox use (ADR-004). Cheap: assets load lazily.
        PdfEngine.initialize(this)
        paperloomFirebase.start()
        // Disk work off the main thread: delete temp folders left by a killed process, and purge
        // caches if storage is low. Nothing waits for it.
        applicationScope.launch {
            tempFileManager.cleanStaleFiles()
            tempFileManager.freeSpaceIfLow()
            scheduleTrashPruning(this@PaperloomApplication)
        }
    }

    /** Page renderer for thumbnails; a provider so it's only created on the first thumbnail. */
    @Inject
    lateinit var pageRenderer: Provider<PageRenderer>

    /** Shared viewer render sessions for full pages (P6.1); a provider for the same reason. */
    @Inject
    lateinit var renderSessions: Provider<RenderSessionCache>

    /**
     * Coil's app-wide loader (called lazily on the first image load, after `onCreate`, so the
     * injected fields are set). Adds the PDF thumbnail and viewer-page keyers and fetchers to
     * Coil's defaults.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(PdfThumbnailKeyer())
            add(PdfThumbnailFetcher.Factory(pageRenderer))
            add(PdfPageKeyer())
            add(PdfPageFetcher.Factory(renderSessions))
        }
        .build()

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
