/**
 * Renames and deletes documents in shared storage (`core:data`, P5.3, ADR-002, BUILD_PLAN §9.2).
 *
 * Used only by `ContentFileRepository`. Each kind of ref needs its own API:
 * - **MediaStore** rows (listed under All files access): `ContentResolver.update`/`delete` on
 *   Android 10+; on Android 9 the file itself is renamed and the row updated, because MediaStore
 *   there doesn't move files when `DISPLAY_NAME` changes. When Android refuses because the app
 *   doesn't own the file (no All files access, or Android 10 without legacy write access), the
 *   system confirmation request is handed back as [FileChange.NeedsConsent].
 * - **Picker documents** (scoped mode): `DocumentsContract.renameDocument` / `deleteDocument`.
 * - **`file://`** refs (app-private outputs): plain `java.io.File`.
 * Other `content://` refs (mail attachments, one-off shares) can't be changed → E05.
 */
package com.paperloom.pdf.core.data.file

import android.app.RecoverableSecurityException
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.net.toUri
import com.paperloom.pdf.core.model.file.FileChange
import com.paperloom.pdf.core.model.file.SystemConsent
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import javax.inject.Inject

/**
 * Thrown when the target name is already used in the same folder; `ContentFileRepository`
 * maps it to E07 `NameExists`.
 */
internal class NameTakenException : IOException("Name already used")

/** Thrown when the document's provider can't rename or delete it; mapped to E05 `WriteFailed`. */
internal class UnsupportedChangeException : IOException("Provider does not support this change")

/** File changes. Blocking: call on IO inside `runCatchingApp(WriteThrowableMapper)`. */
internal class DocumentEditor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val metadata: ContentMetadata
) {

    private val resolver: ContentResolver get() = context.contentResolver

    /**
     * Renames [ref] to [newName].
     *
     * @param newName already validated and ending in `.pdf`.
     * @return the ref after the rename, or a consent request.
     * @throws NameTakenException when a sibling already has [newName] (where that can be checked).
     * @throws UnsupportedChangeException for providers that can't rename.
     * @throws FileNotFoundException / SecurityException / IOException from the platform.
     */
    fun rename(ref: PdfDocumentRef, newName: String): FileChange<PdfDocumentRef> {
        metadata.localFile(ref)?.let { file -> return FileChange.Done(renameLocal(ref, file, newName)) }
        val uri = ref.uri.toUri()
        return when {
            uri.isMediaStore() -> consentOnRefusal(uri, forDelete = false) {
                FileChange.Done(renameMediaStore(ref, uri, newName))
            }

            DocumentsContract.isDocumentUri(context, uri) -> {
                // Providers that derive the id from the name (e.g. ExternalStorageProvider) return
                // a new URI and grant us access to it for this session; null = same URI.
                val renamed = DocumentsContract.renameDocument(resolver, uri, newName) ?: uri
                FileChange.Done(PdfDocumentRef(renamed.toString()))
            }

            else -> unsupported()
        }
    }

    /**
     * Deletes [ref]. A document that is already gone counts as deleted.
     *
     * @return done, or a consent request.
     * @throws UnsupportedChangeException for providers that can't delete.
     * @throws SecurityException / IOException from the platform.
     */
    fun delete(ref: PdfDocumentRef): FileChange<Unit> {
        metadata.localFile(ref)?.let { file ->
            if (file.exists() && !file.delete()) failed("Local delete failed")
            return FileChange.Done(Unit)
        }
        val uri = ref.uri.toUri()
        return when {
            // 0 rows = already gone; nothing more to do.
            uri.isMediaStore() -> consentOnRefusal(uri, forDelete = true) {
                resolver.delete(uri, null, null)
                FileChange.Done(Unit)
            }

            DocumentsContract.isDocumentUri(context, uri) -> {
                try {
                    if (!DocumentsContract.deleteDocument(resolver, uri)) unsupported()
                } catch (_: FileNotFoundException) {
                    // Already deleted elsewhere: the goal is reached.
                }
                FileChange.Done(Unit)
            }

            else -> unsupported()
        }
    }

    private fun renameLocal(ref: PdfDocumentRef, file: File, newName: String): PdfDocumentRef {
        if (!file.isFile) missing("Local file missing")
        val target = File(file.parentFile, newName)
        if (target.exists() && !target.samePathIgnoringCase(file)) nameTaken()
        if (!file.renameTo(target)) failed("Local rename failed")
        return if (target == file) ref else PdfDocumentRef(Uri.fromFile(target).toString())
    }

    private fun renameMediaStore(ref: PdfDocumentRef, uri: Uri, newName: String): PdfDocumentRef {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (nameTakenInMediaStore(uri, newName)) nameTaken()
            // Android 10+: MediaStore moves the file on disk when DISPLAY_NAME changes; the row id
            // (and so the URI) stays the same.
            val values = ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, newName) }
            if (resolver.update(uri, values, null, null) == 0) missing("No row updated")
        } else {
            renameLegacy(uri, newName)
        }
        return ref
    }

    /**
     * Android 9: rename the file through its path (needs `WRITE_EXTERNAL_STORAGE`), then point the
     * MediaStore row at the new path so the same URI keeps working.
     */
    @Suppress("DEPRECATION") // MediaColumns.DATA is the only path source on API 28.
    private fun renameLegacy(uri: Uri, newName: String) {
        val path = resolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.stringOrNull(0) else null
        } ?: missing("No path for row")
        val file = File(path)
        if (!file.isFile) missing("File missing")
        val target = File(file.parentFile, newName)
        if (target.exists() && !target.samePathIgnoringCase(file)) nameTaken()
        if (!file.renameTo(target)) failed("Rename failed")
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DATA, target.absolutePath)
            put(MediaStore.MediaColumns.DISPLAY_NAME, newName)
        }
        resolver.update(uri, values, null, null)
    }

    /** True when another row in the same folder already has [newName] (case-insensitive, like FAT/sdcardfs). */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun nameTakenInMediaStore(uri: Uri, newName: String): Boolean {
        val folder = resolver.query(uri, arrayOf(MediaStore.MediaColumns.RELATIVE_PATH), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.stringOrNull(0) else null }
            ?: return false
        val id = ContentUris.parseId(uri)
        val selection = "${MediaStore.MediaColumns.RELATIVE_PATH} = ? AND " +
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? COLLATE NOCASE AND ${MediaStore.MediaColumns._ID} != ?"
        val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
        return resolver.query(
            collection,
            arrayOf(MediaStore.MediaColumns._ID),
            selection,
            arrayOf(folder, newName, id.toString()),
            null
        )?.use { it.count > 0 } ?: false
    }

    /**
     * Runs [block]; if Android refuses because the app doesn't own the file, returns the matching
     * system confirmation instead of failing.
     *
     * - Android 11+: `createDeleteRequest` (the system deletes on approval → no retry) or
     *   `createWriteRequest` (grants write → retry).
     * - Android 10: the `RecoverableSecurityException`'s own action grants write to this URI
     *   once → retry.
     * Any other `SecurityException` propagates (E02).
     */
    private fun <T> consentOnRefusal(uri: Uri, forDelete: Boolean, block: () -> FileChange<T>): FileChange<T> = try {
        block()
    } catch (e: SecurityException) {
        // The class only exists from API 29; the version check keeps API 28 from touching it.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || e !is RecoverableSecurityException) throw e
        FileChange.NeedsConsent(consentFor(uri, forDelete, e))
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun consentFor(uri: Uri, forDelete: Boolean, e: RecoverableSecurityException): SystemConsent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pending = if (forDelete) {
                MediaStore.createDeleteRequest(resolver, listOf(uri))
            } else {
                MediaStore.createWriteRequest(resolver, listOf(uri))
            }
            SystemConsent(pending.intentSender, retryAfterGrant = !forDelete)
        } else {
            SystemConsent(e.userAction.actionIntent.intentSender, retryAfterGrant = true)
        }

    private fun Uri.isMediaStore(): Boolean = authority == MediaStore.AUTHORITY

    /** Same file, possibly typed with different case ("a.pdf" → "A.pdf" on a case-insensitive volume). */
    private fun File.samePathIgnoringCase(other: File): Boolean =
        absolutePath.equals(other.absolutePath, ignoreCase = true)
}

// Throw helpers: keep each function's own throw count low (Detekt ThrowsCount) and the messages
// free of user data (ADR-007). The messages only reach logs as exception class names anyway.
private fun missing(message: String): Nothing = throw FileNotFoundException(message)

private fun failed(message: String): Nothing = throw IOException(message)

private fun nameTaken(): Nothing = throw NameTakenException()

private fun unsupported(): Nothing = throw UnsupportedChangeException()
