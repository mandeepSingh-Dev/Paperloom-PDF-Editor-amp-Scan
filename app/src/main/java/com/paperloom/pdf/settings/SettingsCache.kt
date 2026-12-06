/**
 * Rebuildable preview cache access (:app). Settings delegates to the caches that already own rendered previews.
 */
package com.paperloom.pdf.settings

import android.content.Context
import coil3.SingletonImageLoader
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.ThrowableMapper
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.pdf.cache.BitmapMemoryCache
import com.paperloom.pdf.core.pdf.cache.ThumbnailDiskCache
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.withContext

/**
 * Measures and clears rebuildable previews.
 *
 * @param context application context for the shared image loader.
 * @param disk disk thumbnail cache.
 * @param pages rendered-page memory cache.
 * @param dispatchers IO dispatcher for disk access.
 */
internal class SettingsCache @Inject constructor(
    @ApplicationContext private val context: Context,
    private val disk: ThumbnailDiskCache,
    private val pages: BitmapMemoryCache,
    private val dispatchers: DispatcherProvider
) {
    /** @return bytes occupied by disk thumbnails, or a catalogue error if measurement throws. */
    suspend fun size(): AppResult<Long> = withContext(dispatchers.io) {
        runCatchingApp { disk.sizeBytes() }
    }

    /** @return success after clearing previews, or E05 if clearing fails. */
    suspend fun clear(): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingApp(ThrowableMapper { AppError.WriteFailed(it) }) {
            val diskCleared = disk.clearChecked()
            pages.clear()
            SingletonImageLoader.get(context).memoryCache?.clear()
            check(diskCleared)
        }
    }
}
