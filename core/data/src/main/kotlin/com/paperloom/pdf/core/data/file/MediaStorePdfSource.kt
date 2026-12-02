/**
 * Option A listing: every PDF in shared storage through MediaStore (`core:data`, P4.4, ADR-002).
 *
 * Only complete when All files access is granted: on Android 11+ MediaStore hides other apps'
 * non-media files (WhatsApp, browser downloads) from apps without it.
 */
package com.paperloom.pdf.core.data.file

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Queries `MediaStore.Files` for PDFs. */
internal class MediaStorePdfSource @Inject constructor(@ApplicationContext private val context: Context) :
    FileSource {

    private val collection: Uri = MediaStore.Files.getContentUri(VOLUME_EXTERNAL)

    override fun listPdfs(): List<FileEntry> {
        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DATE_MODIFIED,
            folderColumn()
        )
        // MIME type alone misses PDFs some apps store as application/octet-stream, so the
        // extension is matched too (SQLite LIKE is case-insensitive for ASCII: ".PDF" matches).
        val selection = "${MediaStore.MediaColumns.MIME_TYPE} = ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
        val args = arrayOf(PDF_MIME, "%.pdf")
        val sort = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
        return context.contentResolver.query(collection, projection, selection, args, sort)
            ?.use(::readAll)
            .orEmpty()
    }

    private fun readAll(cursor: Cursor): List<FileEntry> {
        val id = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
        val name = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
        val size = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
        val modified = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_MODIFIED)
        val folder = cursor.getColumnIndexOrThrow(folderColumn())
        val entries = ArrayList<FileEntry>(cursor.count)
        while (cursor.moveToNext()) {
            val displayName = cursor.getString(name) ?: continue
            entries += FileEntry(
                ref = PdfDocumentRef(ContentUris.withAppendedId(collection, cursor.getLong(id)).toString()),
                displayName = displayName,
                sizeBytes = if (cursor.isNull(size)) FileEntry.UNKNOWN else cursor.getLong(size),
                // MediaStore stores DATE_MODIFIED in seconds.
                lastModifiedMillis = if (cursor.isNull(modified)) {
                    FileEntry.UNKNOWN
                } else {
                    cursor.getLong(modified) * MILLIS_PER_SECOND
                },
                folder = cursor.getString(folder)?.let(::toRelativeFolder)
            )
        }
        return entries
    }

    /**
     * `RELATIVE_PATH` (e.g. `Download/`) exists from API 29. On API 28 only the absolute `DATA`
     * path exists; it's deprecated but is the only way to know the folder there.
     */
    @Suppress("DEPRECATION")
    private fun folderColumn(): String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.MediaColumns.RELATIVE_PATH
    } else {
        MediaStore.MediaColumns.DATA
    }

    /**
     * Turns the folder column into a shared-storage relative folder ending in `/`.
     * API 29+: already relative. API 28: an absolute file path; strip the storage root and the
     * file name. Paths outside primary storage (SD cards) keep their parent folder path.
     */
    @Suppress("DEPRECATION") // getExternalStorageDirectory: API 28 path only, see folderColumn.
    private fun toRelativeFolder(value: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) return value
        val root = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/') + "/"
        val parent = value.substringBeforeLast('/', missingDelimiterValue = "") + "/"
        return parent.removePrefix(root)
    }

    private companion object {
        const val VOLUME_EXTERNAL = "external"
        const val PDF_MIME = "application/pdf"
        const val MILLIS_PER_SECOND = 1000L
    }
}
