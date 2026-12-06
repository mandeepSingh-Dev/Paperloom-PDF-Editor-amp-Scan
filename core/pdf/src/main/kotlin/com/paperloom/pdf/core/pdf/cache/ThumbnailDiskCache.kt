/**
 * Disk cache of page thumbnails (`core:pdf`, P4.2).
 *
 * Thumbnails (library grid, page strips) are re-requested often and are cheap to store, so they
 * survive process death in `<cacheDir>/paperloom-thumbs/`. File names are SHA-256 hashes of the
 * cache key, so no file name or URI ever appears on disk (ADR-007). Oldest-used files are deleted
 * once the folder exceeds its budget; on low storage `CacheTempFileManager` empties the folder.
 * All functions block: call them on IO.
 */
package com.paperloom.pdf.core.pdf.cache

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.security.MessageDigest

/**
 * Hash-named JPEG files in [directory].
 *
 * @property directory the cache folder; created on first write.
 * @param maxSizeBytes folder budget; least recently used files are deleted beyond it.
 */
class ThumbnailDiskCache(val directory: File, private val maxSizeBytes: Long = DEFAULT_MAX_BYTES) {

    /** The thumbnail for [key], or null if missing or unreadable. Marks it recently used. */
    fun get(key: String): Bitmap? {
        val file = fileFor(key)
        val bitmap = if (file.isFile) BitmapFactory.decodeFile(file.path) else null
        // lastModified doubles as "last used" for the LRU trim.
        if (bitmap != null) file.setLastModified(System.currentTimeMillis())
        return bitmap
    }

    /**
     * Stores [bitmap] under [key], then trims the folder to its budget. Failures (disk full,
     * folder purged meanwhile) are ignored: the thumbnail is simply re-rendered next time.
     */
    @Synchronized
    fun put(key: String, bitmap: Bitmap) {
        if (!directory.isDirectory && !directory.mkdirs()) return
        val target = fileFor(key)
        // Write to a temp name and rename, so a reader never decodes a half-written file.
        val partial = File(directory, target.name + PARTIAL_SUFFIX)
        val written = partial.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        if (written && partial.renameTo(target)) {
            DiskCacheTrimmer.trim(directory, maxSizeBytes)
        } else {
            partial.delete()
        }
    }

    /** @return bytes held by cached thumbnails. Call on IO. */
    @Synchronized
    fun sizeBytes(): Long = directory.listFiles().orEmpty().sumOf { it.length() }

    /** Attempts to delete every cached thumbnail. */
    fun clear() {
        clearChecked()
    }

    /**
     * Deletes cached thumbnails after any active encode finishes.
     *
     * @return true if the listed thumbnails were removed or were already absent.
     */
    @Synchronized
    fun clearChecked(): Boolean {
        val files = directory.listFiles()
        var cleared = files != null || !directory.exists()
        files?.forEach { file ->
            if (!file.delete() && file.exists()) cleared = false
        }
        return cleared
    }

    /** The file a [key] maps to (whether or not it exists). Visible for tests. */
    internal fun fileFor(key: String): File = File(directory, sha256Hex(key) + EXTENSION)

    private fun sha256Hex(text: String): String = MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

    /** Defaults. */
    companion object {
        /** Name of the folder inside the cache dir. */
        const val DIR_NAME = "paperloom-thumbs"

        /** 50 MB ≈ 2,500 thumbnails at ~20 KB each. */
        const val DEFAULT_MAX_BYTES = 50L * 1024 * 1024

        // Pages are rendered onto white, so no alpha is lost; JPEG is ~5x smaller than PNG here.
        private const val JPEG_QUALITY = 85
        private const val EXTENSION = ".jpg"
        private const val PARTIAL_SUFFIX = ".partial"
    }
}

/** Size-bounded LRU deletion for a flat cache folder (pure `java.io`, JVM-tested). */
internal object DiskCacheTrimmer {

    /**
     * Deletes the least recently modified files in [directory] until their total size is at most
     * [maxSizeBytes].
     *
     * @return the number of files deleted.
     */
    fun trim(directory: File, maxSizeBytes: Long): Int {
        val files = directory.listFiles()?.filter { it.isFile }.orEmpty()
        var total = files.sumOf { it.length() }
        if (total <= maxSizeBytes) return 0
        var deleted = 0
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= maxSizeBytes) break
            val size = file.length()
            if (file.delete()) {
                total -= size
                deleted++
            }
        }
        return deleted
    }
}
