/**
 * Reads name, size and date of a single document (`core:data`, P4.4).
 *
 * Shared by `ContentFileRepository.describe` and [ScopedPdfSource]. Works for `file://` refs and
 * any `content://` provider (SAF, MediaStore, FileProvider, mail and chat apps).
 */
package com.paperloom.pdf.core.data.file

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.core.net.toUri
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import javax.inject.Inject

/** Document metadata lookups. Blocking: call on IO. */
internal class ContentMetadata @Inject constructor(@ApplicationContext private val context: Context) {

    /**
     * The local file behind a `file://` ref, else null.
     */
    fun localFile(ref: PdfDocumentRef): File? {
        val uri = ref.uri.toUri()
        return if (uri.scheme == ContentResolver.SCHEME_FILE) uri.path?.let(::File) else null
    }

    /**
     * @return the entry for [ref]; `folder` is null because providers don't expose it.
     * @throws FileNotFoundException if the document no longer exists (E01).
     * @throws SecurityException if access was revoked (E02).
     */
    fun describe(ref: PdfDocumentRef): FileEntry {
        localFile(ref)?.let { file ->
            if (!file.isFile) throw FileNotFoundException("Local file missing")
            return FileEntry(ref, file.name, file.length(), file.lastModified(), folder = null)
        }
        return queryContent(ref, ref.uri.toUri())
    }

    // A null projection asks for every column: some providers throw on columns they don't know
    // (e.g. COLUMN_LAST_MODIFIED on non-SAF providers), so we can't name them up front.
    private fun queryContent(ref: PdfDocumentRef, uri: Uri): FileEntry =
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) throw FileNotFoundException("Provider returned no row")
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            val modifiedIndex = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            FileEntry(
                ref = ref,
                displayName = cursor.stringOrNull(nameIndex) ?: uri.lastPathSegment.orEmpty(),
                sizeBytes = cursor.longOrUnknown(sizeIndex),
                lastModifiedMillis = cursor.longOrUnknown(modifiedIndex),
                folder = null
            )
        } ?: throw FileNotFoundException("Provider returned no cursor")
}

/** The string at [index], or null for a missing column or null value. */
internal fun android.database.Cursor.stringOrNull(index: Int): String? =
    if (index >= 0 && !isNull(index)) getString(index) else null

/** The long at [index], or [FileEntry.UNKNOWN] for a missing column or null value. */
internal fun android.database.Cursor.longOrUnknown(index: Int): Long =
    if (index >= 0 && !isNull(index)) getLong(index) else FileEntry.UNKNOWN
