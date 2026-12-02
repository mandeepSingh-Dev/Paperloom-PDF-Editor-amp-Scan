/**
 * Free-space probe for low-storage cleanup (`core:pdf`, P4.3).
 *
 * An interface so `CacheTempFileManager` can be tested on the JVM with a fake amount of free
 * space; production uses [StatFsStorageSpace].
 */
package com.paperloom.pdf.core.pdf.temp

import android.os.StatFs
import java.io.File

/** Reports how many bytes can still be written. */
fun interface StorageSpace {

    /** Free bytes available to this app; [Long.MAX_VALUE] if unknown. */
    fun availableBytes(): Long
}

/**
 * [StorageSpace] backed by [StatFs] on the volume holding [directory] (the cache dir).
 *
 * The `ACTION_DEVICE_STORAGE_LOW` broadcast is no longer delivered to apps targeting Android 8+,
 * so the app checks free space itself (on start and before each job) instead of listening for it.
 */
class StatFsStorageSpace(private val directory: File) : StorageSpace {

    @Suppress("SwallowedException") // Unknown free space must never block work; treat it as plenty.
    override fun availableBytes(): Long = try {
        StatFs(directory.path).availableBytes
    } catch (e: IllegalArgumentException) {
        // StatFs throws if the path doesn't exist (cache dir not created yet).
        Long.MAX_VALUE
    }
}
