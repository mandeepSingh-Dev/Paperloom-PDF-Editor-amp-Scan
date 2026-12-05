/**
 * Writing the signed PDF (`feature:sign`, P12.2 signature placement).
 *
 * [SignSaver] chains the repositories one save needs, like Annotate's `AnnotateSaver`; it does no
 * file work itself (all of it runs on IO inside the repositories):
 * 1. a temp job from `TempFileManager`;
 * 2. `AnnotationWriterRepository.write` (P11.5) of the signatures as transparent pictures
 *    (`Annotation.Image.transparent`), flattened into the pages by default, into a file of that job;
 * 3. `FileRepository.saveCopy` to the original (overwrite) or to `Download/Paperloom` (copy);
 * 4. after an overwrite, `ViewerRepository.refresh`, so the open render session rereads the file;
 * 5. the temp job ends, also when the save fails or is cancelled.
 */
package com.paperloom.pdf.feature.sign

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.annotation.AnnotationWriteRequest
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.File
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * What a finished save produced.
 *
 * @property displayName the saved file's name as the system reports it, or null when unknown.
 * @property skippedPictures signatures whose PNG could no longer be read and were left out.
 */
data class SignSaveOutcome(val displayName: String?, val skippedPictures: Int)

/**
 * Saves one document's placed signatures. One instance per Fill & Sign screen with a document.
 *
 * @param repositories the writing repositories.
 * @param viewer reopens the render session after an overwrite.
 * @param document the PDF being signed.
 * @param password the document's password once known (read at save time; never logged).
 */
class SignSaver(
    private val repositories: SignWriteRepositories,
    private val viewer: ViewerRepository,
    private val document: PdfDocumentRef,
    private val password: () -> String?
) {
    /**
     * The default name of a copy: the original's name without `.pdf`, plus "_signed" (a file name
     * part, like the tools' "_compressed", so not translated).
     *
     * @return the name, or "signed" when the original's name is unknown.
     */
    suspend fun suggestedName(): String {
        val original = repositories.files.describe(document).getOrNull()?.displayName
        return original?.substringBeforeLast('.')?.plus("_$NAME_SUFFIX") ?: NAME_SUFFIX
    }

    /**
     * Writes [pictures] to [target] (steps 1–5 in the file header).
     *
     * @param flatten draw them into the pages (the default) instead of writing stamp annotations.
     * @return the outcome, or the errors of `AnnotationWriterRepository.write` (E01, E02, E04, E10,
     *   E20, E21, E22, E25, E41, E03, E40) and `FileRepository.saveCopy` (E02, E03, E05, E06, E09).
     */
    suspend fun save(
        pictures: List<Annotation.Image>,
        flatten: Boolean,
        target: SaveTarget
    ): AppResult<SignSaveOutcome> {
        val temp = when (val created = repositories.tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return created
        }
        return try {
            val request = AnnotationWriteRequest(
                document = document,
                password = password(),
                annotations = pictures,
                stampLabels = emptyMap(),
                flatten = flatten
            )
            when (val written = repositories.writer.write(request, temp.file(OUTPUT_NAME))) {
                is AppResult.Failure -> written
                is AppResult.Success -> copyOut(temp.file(OUTPUT_NAME), target, written.value.skippedPictures)
            }
        } finally {
            // Runs even when the save is cancelled, so the written copy never outlives it.
            withContext(NonCancellable) { repositories.tempFiles.endJob(temp) }
        }
    }

    /** Steps 3–4: copy the written file to its target, then reread an overwritten original. */
    private suspend fun copyOut(written: File, target: SaveTarget, skipped: Int): AppResult<SignSaveOutcome> =
        when (val saved = repositories.files.saveCopy(written, target)) {
            is AppResult.Failure -> saved
            is AppResult.Success -> {
                // A failed reopen leaves the old session in use; the file itself is saved.
                if (target is SaveTarget.Document) viewer.refresh(document, password())
                val name = repositories.files.describe(saved.value).getOrNull()?.displayName
                AppResult.Success(SignSaveOutcome(name, skipped))
            }
        }

    private companion object {
        /** Added to the original's name for a copy. */
        const val NAME_SUFFIX = "signed"

        /** Name of the written PDF inside the temp job. */
        const val OUTPUT_NAME = "signed.pdf"
    }
}
