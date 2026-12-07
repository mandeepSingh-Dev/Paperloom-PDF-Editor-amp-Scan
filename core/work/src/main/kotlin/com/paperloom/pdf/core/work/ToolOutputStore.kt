/**
 * Where finished tool outputs wait for the Result step (`core:work`, P7.5).
 *
 * A tool writes into its temp job folder (P4.3), which is deleted when the job ends and on every
 * app start (`TempFileManager.cleanStaleFiles`). An output must outlive both: the user may come
 * back from the notification after Android killed the process. So on success `ToolWorker` moves
 * the outputs here: `<filesDir>/outputs/tool-results/<job id>/<display name>.pdf` (`.zip` for Split's
 * ZIP output, session 8A). The folder is
 * already shared through the app's FileProvider (`files-path outputs/`, core:data), so Open and
 * Share work on these files; "Save as" (P7.7) copies them to their final place.
 *
 * Unsaved results are deleted after [MAX_AGE_MILLIS] (checked whenever a new job starts).
 */
package com.paperloom.pdf.core.work

import android.content.Context
import android.net.Uri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.tool.ProcessedFile
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext

/** The private folder of finished, not yet saved tool outputs. */
@Singleton
class ToolOutputStore @Inject constructor(
    @ApplicationContext context: Context,
    private val dispatchers: DispatcherProvider,
    private val time: TimeSource,
    private val logger: Logger
) {

    private val root = File(context.filesDir, ROOT_PATH)

    /**
     * Moves a job's outputs out of its temp folder into this store.
     *
     * @param jobId the WorkManager id (a UUID: safe as a folder name, no user data).
     * @param files the outputs, in order. Names are cleaned with `FileNameValidator`; duplicates
     *   get " (2)", " (3)" … so two outputs never overwrite each other.
     * @return `file://` refs to the moved files, or E03 `StorageFull` / E05 `WriteFailed`. On
     *   failure nothing is left behind.
     */
    suspend fun keep(jobId: String, files: List<ProcessedFile>): AppResult<List<PdfDocumentRef>> =
        withContext(dispatchers.io) {
            val folder = File(root, jobId)
            val result = runCatchingApp {
                // A re-run after process death may find a half-moved folder from the dead attempt.
                folder.deleteRecursively()
                if (!folder.mkdirs()) throw IOException("Can't create the output folder")
                val used = mutableSetOf<String>()
                files.map { output ->
                    val target = File(folder, uniqueName(cleanName(output.displayName), used))
                    move(output.file, target)
                    PdfDocumentRef(Uri.fromFile(target).toString())
                }
            }
            if (result is AppResult.Failure) {
                folder.deleteRecursively()
                logger.w(TAG) { "keep failed: ${result.error.code.id}" }
            }
            result
        }

    /**
     * Deletes results older than [MAX_AGE_MILLIS] that were never saved. Never fails.
     *
     * @return how many result folders were deleted.
     */
    suspend fun deleteExpired(): Int = withContext(dispatchers.io) {
        val cutoff = time.nowMillis() - MAX_AGE_MILLIS
        val expired = root.listFiles().orEmpty().filter { it.lastModified() < cutoff }
        val deleted = expired.count { it.deleteRecursively() }
        if (deleted > 0) logger.i(TAG) { "deleted $deleted expired tool result(s)" }
        deleted
    }

    /**
     * Rename when possible (same partition: instant, no extra space); copy and delete otherwise.
     * `filesDir` and `cacheDir` are normally on the same partition, but adoptable storage and
     * some OEM setups put them apart, where `renameTo` returns false.
     */
    private fun move(source: File, target: File) {
        if (source.renameTo(target)) return
        source.copyTo(target, overwrite = true)
        source.delete()
    }

    /**
     * Validates the display name using the PDF naming rules while retaining supported archive and text suffixes.
     */
    private fun cleanName(raw: String): String {
        val extension = preservedExtension(raw)
        val asPdf = if (extension == null) raw else raw.dropLast(extension.length) + FileNameValidator.PDF_EXTENSION
        val cleaned = FileNameValidator.normalizePdfName(asPdf).getOrNull() ?: FALLBACK_NAME
        return if (extension == null) cleaned else cleaned.removeSuffix(FileNameValidator.PDF_EXTENSION) + extension
    }

    /** [name], or "name (2).pdf", "name (3).pdf" … when already in [used]. Adds the result to [used]. */
    private fun uniqueName(name: String, used: MutableSet<String>): String {
        val extension = preservedExtension(name) ?: FileNameValidator.PDF_EXTENSION
        val base = name.removeSuffix(extension)
        var candidate = name
        var counter = 2
        while (!used.add(candidate.lowercase())) {
            candidate = "$base ($counter)$extension"
            counter++
        }
        return candidate
    }

    /** Non-PDF formats produced by built-in processors that retain their own extension. */
    private fun preservedExtension(raw: String): String? = when {
        raw.endsWith(ZIP_EXTENSION, ignoreCase = true) -> ZIP_EXTENSION
        raw.endsWith(TEXT_EXTENSION, ignoreCase = true) -> TEXT_EXTENSION
        else -> null
    }

    /** Defaults. */
    private companion object {
        /** Inside `filesDir`; must stay under the FileProvider's `outputs/` path (core:data). */
        const val ROOT_PATH = "outputs/tool-results"

        /** Seven days: long enough to come back to a result, short enough not to fill the phone. */
        const val MAX_AGE_MILLIS = 7L * 24 * 60 * 60 * 1000

        const val FALLBACK_NAME = "document.pdf"

        /** Extensions retained for archives and exported text. */
        const val ZIP_EXTENSION = ".zip"
        const val TEXT_EXTENSION = ".txt"
        const val TAG = "ToolOutputs"
    }
}

