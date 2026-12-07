/**
 * Saves a finished file into the public `Download/Paperloom` folder (`core:data`, P4.4).
 *
 * Android 10+ (API 29): through `MediaStore.Downloads`, no permission needed; the row is
 * inserted as pending so other apps never see a half-written file. Android 9 (API 28): a plain
 * file in the public Downloads folder, which needs `WRITE_EXTERNAL_STORAGE` (declared with
 * `maxSdkVersion="28"`); the UI must request it before saving there.
 */
package com.paperloom.pdf.core.data.file

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import javax.inject.Inject

/** Writes into public Downloads. Blocking: call on IO inside `runCatchingApp(WriteThrowableMapper)`. */
internal class DownloadsWriter @Inject constructor(@ApplicationContext private val context: Context) {

    /**
     * Copies [source] to `Download/Paperloom/[displayName]`. When the name is taken, MediaStore
     * (API 29+) or [uniqueFile] (API 28) picks "name (1).pdf".
     *
     * @param displayName an already validated name ending in `.pdf`.
     * @return the saved document.
     * @throws java.io.IOException / SecurityException on failure (mapped to E02/E03/E05).
     */
    fun save(source: File, displayName: String): PdfDocumentRef = if (Build.VERSION.SDK_INT >=
        Build.VERSION_CODES.Q
    ) {
        saveViaMediaStore(source, displayName)
    } else {
        saveAsFile(source, displayName)
    }

    /**
     * Finds `Download/Paperloom/[displayName]` for "Save as" conflict checks (P7.7).
     *
     * Android 10+: a MediaStore query on that folder; without All files access MediaStore only
     * returns rows this app inserted, which is exactly what [save] could collide with on purpose
     * ("Replace"). Android 9: a plain `File.exists` check.
     *
     * @param displayName an already validated name ending in `.pdf`.
     * @return the existing document (a MediaStore URI on 10+, a `file://` URI on 9), or null.
     * @throws SecurityException / IllegalArgumentException from the platform (mapped by the caller).
     */
    fun find(displayName: String): PdfDocumentRef? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        findInMediaStore(displayName)
    } else {
        @Suppress("DEPRECATION") // getExternalStoragePublicDirectory is the API 28 way.
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), SUB_FOLDER)
        File(folder, displayName).takeIf { it.isFile }?.let { PdfDocumentRef(Uri.fromFile(it).toString()) }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun findInMediaStore(displayName: String): PdfDocumentRef? {
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        // RELATIVE_PATH is stored with a trailing slash; names compare case-insensitively like the
        // FAT-style volume underneath, so "A.pdf" and "a.pdf" count as the same file.
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND " +
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? COLLATE NOCASE"
        val args = arrayOf("${Environment.DIRECTORY_DOWNLOADS}/$SUB_FOLDER/", displayName)
        return context.contentResolver
            .query(collection, arrayOf(MediaStore.MediaColumns._ID), selection, args, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    PdfDocumentRef(ContentUris.withAppendedId(collection, cursor.getLong(0)).toString())
                } else {
                    null
                }
            }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveViaMediaStore(source: File, displayName: String): PdfDocumentRef {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, PDF_MIME)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$SUB_FOLDER")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri: Uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: missing("MediaStore refused the insert")
        try {
            val output = resolver.openOutputStream(uri) ?: missing("No output stream")
            output.use { out -> source.inputStream().use { it.copyTo(out) } }
            val published = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            if (resolver.update(uri, published, null, null) != 1) {
                throw java.io.IOException("Download could not be published")
            }
        } catch (e: java.io.IOException) {
            // Remove the half-written pending row so it never appears in Downloads.
            resolver.delete(uri, null, null)
            throw e
        }
        return PdfDocumentRef(uri.toString())
    }

    @Suppress("DEPRECATION") // getExternalStoragePublicDirectory is the API 28 way; Q+ uses MediaStore.
    private fun saveAsFile(source: File, displayName: String): PdfDocumentRef {
        val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), SUB_FOLDER)
        if (!folder.isDirectory && !folder.mkdirs()) missing("Cannot create Downloads folder")
        val target = uniqueFile(folder, displayName)
        source.copyTo(target)
        // Lets other apps (and MediaStore queries) see the new file right away.
        MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(PDF_MIME), null)
        return PdfDocumentRef(Uri.fromFile(target).toString())
    }

    /** Signals a missing target or stream; mapped to E01/E05 by the caller's `runCatchingApp`. */
    private fun missing(reason: String): Nothing = throw FileNotFoundException(reason)

    /** `name.pdf`, else `name (1).pdf`, `name (2).pdf`, … — the first that doesn't exist yet. */
    private fun uniqueFile(folder: File, displayName: String): File {
        val base = displayName.substringBeforeLast('.')
        val extension = displayName.substringAfterLast('.', missingDelimiterValue = "")
        return generateSequence(0) { it + 1 }
            .map { n -> if (n == 0) displayName else "$base ($n).$extension" }
            .map { File(folder, it) }
            .first { !it.exists() }
    }

    /** Shared names. */
    companion object {
        /** Sub-folder of Downloads that holds everything the app saves. */
        const val SUB_FOLDER = "Paperloom"
        private const val PDF_MIME = "application/pdf"
    }
}
