/**
 * Writing the filled PDF (`feature:sign`, P12.3 form fill).
 *
 * [FormSaver] chains the repositories one save needs, like Fill & Sign's `SignSaver`; it does no file work itself
 * (all of it runs on IO inside the repositories):
 * 1. a temp job from `TempFileManager`;
 * 2. `FormRepository.fill` of the changed values (flattened when asked) into a file of that job;
 * 3. `FileRepository.saveCopy` to the original (overwrite) or to `Download/Paperloom` (copy);
 * 4. after an overwrite, `ViewerRepository.refresh`, so the open render session rereads the file;
 * 5. the temp job ends, also when the save fails or is cancelled.
 */
package com.paperloom.pdf.feature.sign.form

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.form.FormFillRequest
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.File
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * What a finished save produced.
 *
 * @property displayName the saved file's name as the system reports it, or null when unknown.
 * @property skipped values that couldn't be written (see `FormRepository.fill`).
 */
data class FormSaveOutcome(val displayName: String?, val skipped: Int)

/**
 * Saves one document's form values. One instance per form fill screen.
 *
 * @param repositories the writing repositories.
 * @param viewer reopens the render session after an overwrite.
 * @param document the PDF being filled.
 * @param password the document's password once known (read at save time; never logged).
 */
class FormSaver(
    private val repositories: FormWriteRepositories,
    private val viewer: ViewerRepository,
    private val document: PdfDocumentRef,
    private val password: () -> String?
) {
    /**
     * The default name of a copy: the original's name without `.pdf`, plus "_filled" (a file name part, like the
     * tools' "_compressed", so not translated).
     *
     * @return the name, or "filled" when the original's name is unknown.
     */
    suspend fun suggestedName(): String {
        val original = repositories.files.describe(document).getOrNull()?.displayName
        return original?.substringBeforeLast('.')?.plus("_$NAME_SUFFIX") ?: NAME_SUFFIX
    }

    /**
     * Writes [values] to [target] (steps 1–5 in the file header).
     *
     * @param values the changed values by field id. Never logged.
     * @param flatten draw the fields into the pages instead of keeping the form fillable.
     * @return the outcome, or the errors of `FormRepository.fill` (E01, E02, E04, E10, E20, E21, E22, E25, E41, E03,
     *   E40) and `FileRepository.saveCopy` (E02, E03, E05, E06, E09).
     */
    suspend fun save(values: Map<String, String>, flatten: Boolean, target: SaveTarget): AppResult<FormSaveOutcome> {
        val temp = when (val created = repositories.tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return created
        }
        return try {
            val request = FormFillRequest(document, password(), values, flatten)
            when (val written = repositories.forms.fill(request, temp.file(OUTPUT_NAME))) {
                is AppResult.Failure -> written
                is AppResult.Success -> copyOut(temp.file(OUTPUT_NAME), target, written.value.skipped)
            }
        } finally {
            // Runs even when the save is cancelled, so the written copy never outlives it.
            withContext(NonCancellable) { repositories.tempFiles.endJob(temp) }
        }
    }

    /** Steps 3–4: copy the written file to its target, then reread an overwritten original. */
    private suspend fun copyOut(written: File, target: SaveTarget, skipped: Int): AppResult<FormSaveOutcome> =
        when (val saved = repositories.files.saveCopy(written, target)) {
            is AppResult.Failure -> saved
            is AppResult.Success -> {
                // A failed reopen leaves the old session in use; the file itself is saved.
                if (target is SaveTarget.Document) viewer.refresh(document, password())
                val name = repositories.files.describe(saved.value).getOrNull()?.displayName
                AppResult.Success(FormSaveOutcome(name, skipped))
            }
        }

    private companion object {
        /** Added to the original's name for a copy. */
        const val NAME_SUFFIX = "filled"

        /** Name of the written PDF inside the temp job. */
        const val OUTPUT_NAME = "filled.pdf"
    }
}
