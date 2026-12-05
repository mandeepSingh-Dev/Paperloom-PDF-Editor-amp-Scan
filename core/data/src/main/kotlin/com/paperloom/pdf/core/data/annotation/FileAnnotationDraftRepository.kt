/**
 * Annotate's auto-saved draft in app-private storage (`core:data`, P11.6 save flow).
 *
 * Implements `core:domain`'s [AnnotationDraftRepository]. Layout, under `filesDir`:
 * `annotation-drafts/<sha-256 of the document URI>/` holds `draft.json` (the
 * `AnnotationDraftCodec` text) and `pic-<sha-256 of the source URI>` copies of placed pictures.
 * Folder and file names are hashes, so no URI or file name ever reaches the disk in clear
 * (ADR-007). Everything runs on the IO dispatcher behind one mutex, so the 10-second auto-save
 * and a save or delete can never interleave on the same files.
 */
package com.paperloom.pdf.core.data.annotation

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.data.file.WriteThrowableMapper
import com.paperloom.pdf.core.domain.annotation.AnnotationDraftRepository
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationDraft
import com.paperloom.pdf.core.model.annotation.AnnotationDraftCodec
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Stores one draft folder per document under `filesDir/annotation-drafts`. */
@Singleton
internal class FileAnnotationDraftRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : AnnotationDraftRepository {

    private val mutex = Mutex()

    /** Parent of every document's draft folder. */
    private val root: File get() = File(context.filesDir, ROOT_DIR)

    override suspend fun save(document: PdfDocumentRef, draft: AnnotationDraft): AppResult<Unit> =
        withContext(dispatchers.io) {
            mutex.withLock {
                runCatchingApp(WriteThrowableMapper) {
                    val folder = folderOf(document).apply { mkdirs() }
                    val stored = draft.copy(document = draft.document.copy(annotations = withCopies(draft, folder)))
                    writeAtomically(File(folder, DRAFT_FILE), AnnotationDraftCodec.encode(stored))
                }.onFailure { logger.w(TAG) { "save failed: ${it.code}" } }
            }
        }

    override suspend fun load(document: PdfDocumentRef): AppResult<AnnotationDraft?> = withContext(dispatchers.io) {
        mutex.withLock {
            runCatchingApp {
                pruneOld()
                val file = File(folderOf(document), DRAFT_FILE)
                // A damaged draft can't be restored; delete it so it isn't offered again.
                val draft = if (file.isFile) AnnotationDraftCodec.decode(file.readText()) else null
                if (draft == null) file.delete()
                draft
            }.onFailure { logger.w(TAG) { "load failed: ${it.code}" } }
        }
    }

    override suspend fun clear(document: PdfDocumentRef): AppResult<Unit> = withContext(dispatchers.io) {
        mutex.withLock {
            runCatchingApp(WriteThrowableMapper) {
                File(folderOf(document), DRAFT_FILE).delete()
                Unit
            }
        }
    }

    override suspend fun delete(document: PdfDocumentRef): AppResult<Unit> = withContext(dispatchers.io) {
        mutex.withLock {
            runCatchingApp(WriteThrowableMapper) {
                folderOf(document).deleteRecursively()
                Unit
            }
        }
    }

    /**
     * [draft]'s annotations with every picture pointing at a copy inside [folder]. Copies already
     * made (same source URI) are reused; a picture that can't be read keeps its URI, so restoring
     * it later may show it missing rather than failing the whole draft.
     */
    private fun withCopies(draft: AnnotationDraft, folder: File): List<Annotation> {
        val folderPrefix = Uri.fromFile(folder).toString()
        return draft.document.annotations.map { annotation ->
            if (annotation is Annotation.Image && !annotation.uri.startsWith(folderPrefix)) {
                copyPicture(annotation.uri, folder)?.let { annotation.copy(uri = it) } ?: annotation
            } else {
                annotation
            }
        }
    }

    /** Copies the picture at [uri] into [folder] (once); returns the copy's `file://` URI, or null. */
    @Suppress("SwallowedException") // An unreadable picture only means it is not in the draft.
    private fun copyPicture(uri: String, folder: File): String? {
        val target = File(folder, PICTURE_PREFIX + sha256(uri))
        return try {
            if (!target.isFile) {
                val input = context.contentResolver.openInputStream(uri.toUri())
                    ?: throw FileNotFoundException("No picture stream")
                val partial = File(folder, target.name + PARTIAL_SUFFIX)
                input.use { source -> partial.outputStream().use { source.copyTo(it) } }
                if (!partial.renameTo(target)) throw IOException("rename failed")
            }
            Uri.fromFile(target).toString()
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    /**
     * Writes [text] to [file] through a temporary file and a rename, so a crash mid-write leaves
     * the previous draft, never half a draft.
     */
    private fun writeAtomically(file: File, text: String) {
        val partial = File(file.parentFile, file.name + PARTIAL_SUFFIX)
        partial.writeText(text)
        if (!partial.renameTo(file)) {
            partial.delete()
            throw IOException("rename failed")
        }
    }

    /** Deletes draft folders not touched for [MAX_AGE_DAYS] (a crash nobody came back to). */
    private fun pruneOld() {
        val cutoff = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(MAX_AGE_DAYS)
        root.listFiles()?.filter { it.isDirectory && it.lastModified() < cutoff }?.forEach { it.deleteRecursively() }
    }

    /** [document]'s draft folder (named by a hash of its URI; not created here). */
    private fun folderOf(document: PdfDocumentRef): File = File(root, sha256(document.uri))

    private companion object {
        const val TAG = "AnnotationDrafts"
        const val ROOT_DIR = "annotation-drafts"
        const val DRAFT_FILE = "draft.json"
        const val PICTURE_PREFIX = "pic-"
        const val PARTIAL_SUFFIX = ".part"

        /** Drafts older than a week are deleted on the next load. */
        const val MAX_AGE_DAYS = 7L
    }
}

/** Lower-case hex SHA-256 of [text]: a stable, private file name for a URI. */
private fun sha256(text: String): String = MessageDigest.getInstance("SHA-256")
    .digest(text.toByteArray(Charsets.UTF_8))
    .joinToString("") { "%02x".format(it) }
