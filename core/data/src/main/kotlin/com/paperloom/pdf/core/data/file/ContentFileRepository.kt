/**
 * Android implementation of [FileRepository] (`core:data`, P4.4, ADR-002).
 *
 * Picks the listing strategy per call ([AccessModeChecker] → [MediaStorePdfSource] or
 * [ScopedPdfSource]); everything else (grants, access checks, local copies, saving, sharing)
 * works the same under both. Rename and delete (P5.3) go through [DocumentEditor]. Every call
 * switches to IO and returns `AppResult`; only cancellation propagates. Bound by Hilt in `di/DataModule`.
 */
package com.paperloom.pdf.core.data.file

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.common.result.onSuccess
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.model.file.FileAccessMode
import com.paperloom.pdf.core.model.file.FileChange
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.OutputStream
import javax.inject.Inject
import kotlinx.coroutines.withContext

/** Shared-storage file layer. */
@Suppress("TooManyFunctions") // Implements the FileRepository contract one function each.
internal class ContentFileRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val accessModeChecker: AccessModeChecker,
    private val mediaStoreSource: MediaStorePdfSource,
    private val scopedSource: ScopedPdfSource,
    private val metadata: ContentMetadata,
    private val downloads: DownloadsWriter,
    private val editor: DocumentEditor,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : FileRepository {

    private val resolver: ContentResolver get() = context.contentResolver

    override fun accessMode(): FileAccessMode = accessModeChecker.current()

    override suspend fun listPdfs(): AppResult<List<FileEntry>> = io("listPdfs") {
        val source = if (accessMode() == FileAccessMode.ALL_FILES) mediaStoreSource else scopedSource
        source.listPdfs()
    }

    override suspend fun describe(ref: PdfDocumentRef): AppResult<FileEntry> = io("describe") { metadata.describe(ref) }

    override suspend fun keepAccess(ref: PdfDocumentRef): Boolean = withContext(dispatchers.io) {
        val uri = ref.uri.toUri()
        if (uri.scheme != ContentResolver.SCHEME_CONTENT) return@withContext false
        // Ask for read + write first (lets "Replace original" work later); providers that only
        // granted read throw, so retry with read alone.
        takePersistable(uri, READ_WRITE) || takePersistable(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    override suspend fun keepFolderAccess(treeUri: String): AppResult<Unit> = io("keepFolderAccess") {
        resolver.takePersistableUriPermission(treeUri.toUri(), Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    override suspend fun releaseAccess(ref: PdfDocumentRef) {
        withContext(dispatchers.io) {
            val uri = ref.uri.toUri()
            resolver.persistedUriPermissions
                .filter { it.uri == uri }
                .forEach { grant ->
                    val flags = (if (grant.isReadPermission) Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or
                        (if (grant.isWritePermission) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0)
                    resolver.releasePersistableUriPermission(uri, flags)
                }
        }
    }

    override suspend fun checkAccess(ref: PdfDocumentRef): AppResult<Unit> = io("checkAccess") {
        val local = metadata.localFile(ref)
        if (local != null) {
            if (!local.canRead()) throw FileNotFoundException("Local file missing")
        } else {
            // Opening a descriptor is the cheapest call that fails exactly like a real open does:
            // FileNotFoundException when the document is gone, SecurityException when revoked.
            (resolver.openFileDescriptor(ref.uri.toUri(), "r") ?: throw FileNotFoundException("No descriptor"))
                .close()
        }
    }

    override suspend fun copyToLocal(ref: PdfDocumentRef, job: TempJob): AppResult<PdfDocumentRef> = io("copyToLocal") {
        if (metadata.localFile(ref) != null) return@io ref
        // Neutral name: the user's file name never reaches the cache folder (ADR-007).
        val target = job.file(LOCAL_COPY_NAME)
        val input = resolver.openInputStream(ref.uri.toUri()) ?: throw FileNotFoundException("No stream")
        input.use { stream -> target.outputStream().use { stream.copyTo(it) } }
        PdfDocumentRef(Uri.fromFile(target).toString())
    }

    override suspend fun saveCopy(source: File, target: SaveTarget): AppResult<PdfDocumentRef> = when (target) {
        is SaveTarget.Downloads -> FileNameValidator.normalizePdfName(target.displayName).flatMap { name ->
            io("saveCopy", write = true) { downloads.save(source, name) }
        }

        is SaveTarget.Document -> io("saveCopy", write = true) {
            val uri = target.ref.uri.toUri()
            // "wt" truncates an existing document (Replace original); some providers only know "w".
            val output = openOutput(uri, "wt") ?: openOutput(uri, "w") ?: throw FileNotFoundException("No output")
            output.use { out -> source.inputStream().use { it.copyTo(out) } }
            target.ref
        }
    }

    /** Creates and closes a complete destination before any caller can delete the source. */
    override suspend fun copyIntoFolder(source: FileEntry, treeUri: String): AppResult<PdfDocumentRef> =
        io("copyIntoFolder", write = true) {
            copyPdfIntoTree(resolver, source, treeUri.toUri())
        }

    /** Streams an open PDF into the new document returned by the system save picker. */
    override suspend fun copyDocument(source: PdfDocumentRef, target: PdfDocumentRef): AppResult<Unit> =
        io("copyDocument", write = true) {
            require(source != target)
            val input = resolver.openInputStream(source.uri.toUri()) ?: throw FileNotFoundException("No input")
            input.use { stream ->
                val output = openOutput(target.uri.toUri(), "wt") ?: openOutput(target.uri.toUri(), "w")
                    ?: throw FileNotFoundException("No output")
                output.use { stream.copyTo(it) }
            }
            Unit
        }

    override suspend fun findInDownloads(displayName: String): AppResult<PdfDocumentRef?> =
        FileNameValidator.normalizePdfName(displayName).flatMap { name ->
            io("findInDownloads") { downloads.find(name) }
        }

    override suspend fun shareableUri(ref: PdfDocumentRef): AppResult<String> = withContext(dispatchers.io) {
        val local = metadata.localFile(ref) ?: return@withContext AppResult.Success(ref.uri)
        try {
            AppResult.Success(
                FileProvider.getUriForFile(context, "${context.packageName}$AUTHORITY_SUFFIX", local).toString()
            )
        } catch (e: IllegalArgumentException) {
            // The file is outside res/xml/file_paths.xml: sharing it would expose private data.
            AppResult.Failure(AppError.AccessDenied(e))
        }
    }

    override suspend fun copyTo(ref: PdfDocumentRef, output: OutputStream): AppResult<Unit> = io("copyTo") {
        val input = resolver.openInputStream(ref.uri.toUri()) ?: throw FileNotFoundException("No stream")
        input.use { it.copyTo(output) }
        Unit
    }

    override suspend fun rename(ref: PdfDocumentRef, newName: String): AppResult<FileChange<PdfDocumentRef>> =
        FileNameValidator.normalizePdfName(newName).flatMap { name ->
            io("rename", write = true) { editor.rename(ref, name) }
        }.onSuccess { change ->
            // A picker document whose id changed comes back with a session-only grant; try to keep
            // it across restarts (fails quietly for providers that don't allow it).
            if (change is FileChange.Done && change.value != ref) keepAccess(change.value)
        }

    override suspend fun delete(ref: PdfDocumentRef): AppResult<FileChange<Unit>> =
        io("delete", write = true) { editor.delete(ref) }.onSuccess { change ->
            if (change is FileChange.Done) releaseAccess(ref)
        }

    @Suppress("SwallowedException") // Refusal is the expected answer from many providers.
    private fun takePersistable(uri: Uri, flags: Int): Boolean = try {
        resolver.takePersistableUriPermission(uri, flags)
        true
    } catch (e: SecurityException) {
        false
    }

    @Suppress("SwallowedException") // Unsupported mode → caller tries the next one.
    private fun openOutput(uri: Uri, mode: String) = try {
        resolver.openOutputStream(uri, mode)
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: UnsupportedOperationException) {
        null
    }

    /**
     * Runs [block] on IO with the right error mapping and logs failures by code only (ADR-007).
     *
     * @param operation short name for the log line; never contains user data.
     * @param write true for saves, so a generic `IOException` becomes E05 instead of E04.
     */
    private suspend inline fun <T> io(
        operation: String,
        write: Boolean = false,
        crossinline block: () -> T
    ): AppResult<T> = withContext(dispatchers.io) {
        if (write) runCatchingApp(WriteThrowableMapper) { block() } else runCatchingApp { block() }
    }.onFailure { error ->
        logger.w(TAG) { "$operation failed: ${error.code} (${error.cause?.javaClass?.simpleName})" }
    }

    private companion object {
        const val TAG = "FileRepository"
        const val LOCAL_COPY_NAME = "source.pdf"

        /** Must match the provider declared in core:data's AndroidManifest.xml. */
        const val AUTHORITY_SUFFIX = ".fileprovider"
        const val READ_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
