/**
 * Saving and auto-saving Annotate's annotations (`feature:annotate`, P11.6 save flow).
 *
 * [AnnotateSaver] chains the repositories one save needs; it does no file work itself (all of it
 * runs on IO inside the repositories):
 * 1. a temp job from `TempFileManager`;
 * 2. `AnnotationWriterRepository.write` into a file of that job (P11.5);
 * 3. `FileRepository.saveCopy` to the original (overwrite) or to `Download/Paperloom` (copy);
 * 4. after an overwrite, `ViewerRepository.refresh`, so the open render session rereads the new
 *    file (the viewer underneath keeps working);
 * 5. the temp job ends, also when the save fails or is cancelled.
 *
 * It also wraps the draft repository with this document and the session tag. The session tag
 * names every annotation the writer adds (`paperloom-<tag>-<id>`), so saving the same session
 * again replaces what the last save wrote instead of doubling it.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.analytics.EditorSaveReporter
import com.paperloom.pdf.core.domain.annotation.AnnotationContentRepository
import com.paperloom.pdf.core.domain.annotation.AnnotationDraftRepository
import com.paperloom.pdf.core.domain.annotation.AnnotationWriteRequest
import com.paperloom.pdf.core.domain.annotation.AnnotationWriterRepository
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.annotation.AnnotationDocument
import com.paperloom.pdf.core.model.annotation.AnnotationDraft
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.File
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * The repositories Annotate reads and writes through, injected as one, so the ViewModel's
 * constructor stays short.
 *
 * @property content character boxes and picture sizes (P11.4).
 * @property writer writes annotations into a PDF (P11.5).
 * @property files saves the written PDF over the original or into Downloads.
 * @property tempFiles scratch folder for the written PDF.
 * @property drafts the auto-saved draft (P11.6).
 * @property saveReporter reports completed annotation writes.
 */
class AnnotateRepositories @Inject constructor(
    val content: AnnotationContentRepository,
    val writer: AnnotationWriterRepository,
    val files: FileRepository,
    val tempFiles: TempFileManager,
    val drafts: AnnotationDraftRepository,
    val saveReporter: EditorSaveReporter
)

/**
 * What one save writes and where.
 *
 * @property annotations the annotations, in drawing order.
 * @property stampLabels each stamp's printed label, from `strings.xml`.
 * @property flatten draw them into the pages instead of writing annotations.
 * @property target the original (overwrite) or a new file in Downloads.
 */
data class SaveJob(
    val annotations: List<Annotation>,
    val stampLabels: Map<StampKind, String>,
    val flatten: Boolean,
    val target: SaveTarget
) {
    /** True when the original file is replaced. */
    val overwrites: Boolean get() = target is SaveTarget.Document

    /** Counts only (ADR-007). */
    override fun toString(): String = "SaveJob(${annotations.size}, flatten=$flatten, overwrites=$overwrites)"
}

/**
 * What a finished save produced.
 *
 * @property displayName the saved file's name as the system reports it, or null when unknown.
 * @property skippedPictures pictures that could no longer be read and were left out.
 */
data class SaveOutcome(val displayName: String?, val skippedPictures: Int)

/**
 * Saves one document's annotations and keeps its draft. One instance per Annotate screen.
 *
 * @param repositories the repositories it calls.
 * @param viewer reopens the render session after an overwrite.
 * @param document the PDF being annotated.
 */
class AnnotateSaver(
    private val repositories: AnnotateRepositories,
    private val viewer: ViewerRepository,
    private val document: PdfDocumentRef
) {
    /** The document's password once known (memory only, never logged; ADR-007 / ADR-010). */
    var password: String? = null

    /** This editing session's tag; a restored draft brings back its own (see the file header). */
    var sessionTag: String = UUID.randomUUID().toString().take(SESSION_TAG_LENGTH)

    /**
     * The default name of a copy: the original's name without `.pdf`, plus "_annotated" (a file
     * name part, like the tools' "_compressed", so not translated).
     *
     * @return the name, or "annotated" when the original's name is unknown.
     */
    suspend fun suggestedName(): String {
        val original = repositories.files.describe(document).getOrNull()?.displayName
        return original?.substringBeforeLast('.')?.plus("_$NAME_SUFFIX") ?: NAME_SUFFIX
    }

    /**
     * Writes [job] (steps 1–5 in the file header).
     *
     * @return the outcome, or the errors of `AnnotationWriterRepository.write` (E01, E02, E04,
     *   E10, E20, E21, E22, E25, E41, E03, E40) and `FileRepository.saveCopy` (E02, E03, E05,
     *   E06, E09).
     */
    suspend fun save(job: SaveJob): AppResult<SaveOutcome> {
        val temp = when (val created = repositories.tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return created
        }
        return try {
            val request = AnnotationWriteRequest(
                document = document,
                password = password,
                annotations = job.annotations,
                stampLabels = job.stampLabels,
                flatten = job.flatten,
                sessionTag = sessionTag
            )
            when (val written = repositories.writer.write(request, temp.file(OUTPUT_NAME))) {
                is AppResult.Failure -> written
                is AppResult.Success -> copyOut(temp.file(OUTPUT_NAME), job, written.value.skippedPictures)
            }
        } finally {
            // Runs even when the save is cancelled, so the written copy never outlives it.
            withContext(NonCancellable) { repositories.tempFiles.endJob(temp) }
        }
    }

    /** Steps 3–4: copy the written file to its target, then reread an overwritten original. */
    private suspend fun copyOut(written: File, job: SaveJob, skipped: Int): AppResult<SaveOutcome> =
        when (val saved = repositories.files.saveCopy(written, job.target)) {
            is AppResult.Failure -> saved
            is AppResult.Success -> {
                // A failed reopen leaves the old session in use; the file itself is saved.
                if (job.overwrites) viewer.refresh(document, password)
                val name = repositories.files.describe(saved.value).getOrNull()?.displayName
                AppResult.Success(SaveOutcome(name, skipped))
            }
        }

    /**
     * Auto-saves [annotations] as the draft (failures are logged by the repository; the next
     * tick tries again).
     */
    suspend fun saveDraft(annotations: AnnotationDocument) {
        repositories.drafts.save(document, AnnotationDraft(sessionTag, annotations))
    }

    /** @return the draft left by a crash or a killed app, or null. */
    suspend fun loadDraft(): AnnotationDraft? = repositories.drafts.load(document).getOrNull()

    /** Forgets the draft after a save (picture copies stay; the screen may still show them). */
    suspend fun clearDraft() {
        repositories.drafts.clear(document)
    }

    /** Deletes the draft and its picture copies (leaving the screen, or "Discard" on restore). */
    suspend fun deleteDraft() {
        repositories.drafts.delete(document)
    }

    private companion object {
        /** Characters of a random UUID used as the session tag: unique enough per file. */
        const val SESSION_TAG_LENGTH = 8

        /** Added to the original's name for a copy. */
        const val NAME_SUFFIX = "annotated"

        /** Name of the written PDF inside the temp job. */
        const val OUTPUT_NAME = "annotated.pdf"
    }
}
