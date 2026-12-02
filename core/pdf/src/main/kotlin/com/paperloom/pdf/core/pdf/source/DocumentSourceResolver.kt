/**
 * Turns a [PdfDocumentRef] into something the engines can read (`core:pdf`, P4.1/P4.2).
 *
 * `file://` refs (app-private files, temp copies) are opened directly; everything else goes
 * through the `ContentResolver` (SAF, MediaStore). The full file layer (persisted permissions,
 * copying non-seekable content to cache, `PermissionLost` recovery) arrives in P4.4; this class
 * only does what the engine needs to open bytes. All functions block: call them on IO.
 */
package com.paperloom.pdf.core.pdf.source

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import javax.inject.Inject

/** Opens document bytes. Exceptions propagate to the caller's `pdfCatching`. */
internal class DocumentSourceResolver @Inject constructor(@ApplicationContext private val context: Context) {

    /**
     * The local file behind [ref] if it is a `file://` URI, else null.
     */
    fun localFile(ref: PdfDocumentRef): File? {
        val uri = ref.uri.toUri()
        return if (uri.scheme == ContentResolver.SCHEME_FILE) uri.path?.let(::File) else null
    }

    /**
     * A new stream over the whole document; the caller closes it.
     *
     * @throws FileNotFoundException if the file is gone (E01).
     * @throws SecurityException if access was revoked (E02).
     */
    fun openInputStream(ref: PdfDocumentRef): InputStream {
        localFile(ref)?.let { return FileInputStream(it) }
        return context.contentResolver.openInputStream(ref.uri.toUri())
            ?: throw FileNotFoundException("Provider returned no stream")
    }

    /**
     * A read-only descriptor for `PdfRenderer` (which needs a seekable descriptor); the caller
     * closes it.
     *
     * @throws FileNotFoundException if the file is gone (E01).
     * @throws SecurityException if access was revoked (E02).
     */
    fun openFileDescriptor(ref: PdfDocumentRef): ParcelFileDescriptor {
        localFile(ref)?.let { return ParcelFileDescriptor.open(it, ParcelFileDescriptor.MODE_READ_ONLY) }
        return context.contentResolver.openFileDescriptor(ref.uri.toUri(), READ_MODE)
            ?: throw FileNotFoundException("Provider returned no descriptor")
    }

    /**
     * A string that changes when the document's content probably changed: URI + size + last
     * modified time (when the provider reports them). Used as the cache key prefix, so an edited
     * file never shows stale page bitmaps. Kept in memory or hashed before it touches disk,
     * because it contains the URI (ADR-007).
     */
    fun fingerprint(ref: PdfDocumentRef): String {
        val file = localFile(ref)
        if (file != null) return "${ref.uri}|${file.length()}|${file.lastModified()}"
        val (size, modified) = queryContentStats(ref.uri.toUri())
        return "${ref.uri}|$size|$modified"
    }

    /**
     * Size and last-modified of a content URI. Not every provider supports every column, and
     * some throw on unknown projections, so failures fall back to "unknown" (-1).
     */
    @Suppress("SwallowedException") // Missing metadata only makes the cache key less precise.
    private fun queryContentStats(uri: Uri): Pair<Long, Long> = try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@use UNKNOWN to UNKNOWN
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            val modifiedIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            val size = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) cursor.getLong(sizeIndex) else UNKNOWN
            val modified =
                if (modifiedIndex >= 0 && !cursor.isNull(modifiedIndex)) cursor.getLong(modifiedIndex) else UNKNOWN
            size to modified
        } ?: (UNKNOWN to UNKNOWN)
    } catch (e: IllegalArgumentException) {
        UNKNOWN to UNKNOWN
    } catch (e: UnsupportedOperationException) {
        UNKNOWN to UNKNOWN
    }

    private companion object {
        const val READ_MODE = "r"
        const val UNKNOWN = -1L
    }
}
