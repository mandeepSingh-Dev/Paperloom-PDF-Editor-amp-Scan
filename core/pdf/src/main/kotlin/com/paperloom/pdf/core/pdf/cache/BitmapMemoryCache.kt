/**
 * In-memory LRU cache of rendered page bitmaps (`core:pdf`, P4.2).
 *
 * Sized from the app's heap limit (1/8, or 1/16 on low-RAM devices) so scrolling back to a page
 * is instant without risking OOM. Singleton from `di/PdfModule`; `PaperloomApplication` forwards
 * `onTrimMemory` so the cache shrinks when the app goes to the background.
 *
 * Evicted bitmaps are **not** recycled: a composable may still be drawing one. The GC frees them
 * once nothing references them.
 */
package com.paperloom.pdf.core.pdf.cache

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.util.LruCache

/**
 * Thread-safe (backed by [LruCache]) bitmap cache.
 *
 * @param maxSizeBytes budget in bytes; see [sizeFor].
 */
class BitmapMemoryCache(maxSizeBytes: Int) {

    private val cache = object : LruCache<String, Bitmap>(maxSizeBytes) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    /** Current total size of cached bitmaps in bytes. */
    val sizeBytes: Int get() = cache.size()

    /** Budget in bytes. */
    val maxSizeBytes: Int get() = cache.maxSize()

    /** The cached bitmap for [key], or null. Marks it most recently used. */
    operator fun get(key: String): Bitmap? = cache.get(key)

    /** Stores [bitmap] under [key]; a bitmap larger than the whole budget is not kept. */
    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }

    /** Drops everything. */
    fun clear() = cache.evictAll()

    /**
     * Reacts to `ComponentCallbacks2.onTrimMemory`: halves the cache when the UI is hidden and
     * empties it when the app is in the background list (likely to be killed next). Only the two
     * levels not deprecated in API 34 are used.
     */
    fun onTrimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> cache.evictAll()
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> cache.trimToSize(cache.maxSize() / 2)
        }
    }

    /** Cache sizing. */
    companion object {
        private const val HEAP_FRACTION = 8
        private const val LOW_RAM_HEAP_FRACTION = 16
        private const val MIN_BYTES = 4L * 1024 * 1024
        private const val MAX_BYTES = 96L * 1024 * 1024

        /**
         * Budget for a heap of [maxHeapBytes] (`Runtime.maxMemory()`): 1/8 of it (Android's usual
         * advice for bitmap caches), 1/16 on low-RAM devices, clamped to 4–96 MB. The cap keeps
         * large-heap devices from hoarding bitmaps that would be cheap to re-render.
         */
        fun sizeFor(maxHeapBytes: Long, isLowRamDevice: Boolean): Int {
            val fraction = if (isLowRamDevice) LOW_RAM_HEAP_FRACTION else HEAP_FRACTION
            return (maxHeapBytes / fraction).coerceIn(MIN_BYTES, MAX_BYTES).toInt()
        }
    }
}
