/**
 * Looks inside files for tools with file rules (`feature:tools`, P7.3).
 *
 * Unlock takes only protected PDFs and Protect only unprotected ones (`AcceptedFiles`), so the
 * picker has to know each file's encryption. It asks `PdfRepository.inspect` (which opens and
 * closes the file on the IO dispatcher inside `core:pdf`) and caches the answer per file for the
 * picker's lifetime. Tools that accept any PDF never use this, so their picker opens no files.
 */
package com.paperloom.pdf.feature.tools.picker

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.FileState
import javax.inject.Inject

/**
 * Per-picker cache of [FileState]s. Not thread-safe by design: the ViewModel calls it from the
 * main thread only (the suspending inspect hops to IO inside the repository).
 */
class FileEligibility @Inject constructor(private val pdf: PdfRepository) {

    private val states = mutableMapOf<PdfDocumentRef, FileState>()

    /** @return what a check found for [ref], or null if it wasn't checked or couldn't tell. */
    fun stateOf(ref: PdfDocumentRef): FileState? = states[ref]

    /**
     * Checks [ref] once (cached afterwards).
     *
     * @return [FileState.Encrypted] when a password is needed (E21) or the file carries
     *   encryption; [FileState.Unreadable] for damaged, empty or non-PDF files (E20, E10, E27);
     *   [FileState.Plain] otherwise; null when the check itself failed for another reason (moved,
     *   permission lost, out of memory). Such files stay pickable; the tool reports the problem
     *   with its catalogue message later.
     */
    suspend fun check(ref: PdfDocumentRef): FileState? {
        val known = states[ref]
        val state = known ?: when (val result = pdf.inspect(ref)) {
            is AppResult.Success -> if (result.value.isEncrypted) FileState.Encrypted else FileState.Plain
            is AppResult.Failure -> stateFor(result.error)
        }
        if (known == null && state != null) states[ref] = state
        return state
    }

    /**
     * Checks the first [limit] unchecked files of [refs] one by one (one open file at a time keeps
     * memory low on big lists), calling [onChecked] after each so rows grey out as answers arrive.
     * Cancelling the calling coroutine stops it between files.
     */
    suspend fun checkAll(refs: List<PdfDocumentRef>, limit: Int, onChecked: () -> Unit) {
        refs.asSequence().filter { it !in states }.take(limit).forEach { ref ->
            if (check(ref) != null) onChecked()
        }
    }

    private fun stateFor(error: AppError): FileState? = when (error) {
        is AppError.PasswordRequired, is AppError.WrongPassword -> FileState.Encrypted
        is AppError.Corrupt, is AppError.NotAPdf, is AppError.EmptyDocument -> FileState.Unreadable
        else -> null
    }
}
