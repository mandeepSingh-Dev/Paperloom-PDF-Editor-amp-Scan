/**
 * Opening a document, with or without a password (`feature:viewer`, P6.3; password for search P6.5).
 *
 * Kept out of `ViewerViewModel` so the ViewModel only turns outcomes into screen state. The order:
 * 1. Try the password that already worked in this screen (a Retry), else the one remembered for
 *    this file (`RememberedPasswordRepository`), else none.
 * 2. E21 `PasswordRequired` → ask ([OpenOutcome.NeedsPassword]). A remembered password that no
 *    longer works (the file was re-protected) is forgotten, and the user is asked as if fresh.
 * 3. A typed password that works is remembered only when the user ticked "Remember for this file".
 *
 * Passwords stay in memory for the life of the screen only and are never logged (ADR-007). All
 * file and crypto work happens on IO inside the repositories.
 */
package com.paperloom.pdf.feature.viewer

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.viewer.RememberedPasswordRepository
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.model.pdf.DocumentPages
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import javax.inject.Inject

/** What happened when the viewer tried to open its document. */
sealed interface OpenOutcome {
    /** Open; each success must later be matched by `ViewerRepository.close`. */
    data class Opened(val pages: DocumentPages) : OpenOutcome

    /**
     * The file is protected and needs a password.
     *
     * @property wrongPassword true when the password the user just typed was rejected (E22).
     */
    data class NeedsPassword(val wrongPassword: Boolean) : OpenOutcome

    /** Any other failure, for the error view. */
    data class Failed(val error: AppError) : OpenOutcome
}

/** Opens one document for the viewer, handling passwords. Not thread-safe: use from one coroutine at a time. */
class DocumentUnlocker @Inject constructor(
    private val viewer: ViewerRepository,
    private val passwords: RememberedPasswordRepository
) {
    /** Password that opened the document in this screen; reused by Retry. Never logged. */
    private var knownPassword: String? = null

    /**
     * The password that opened the document, or null for an unprotected file (or before it is
     * open). Search (P6.5) opens the file again with it. Never logged.
     */
    val openPassword: String? get() = knownPassword

    /**
     * Opens [document] with the best password available (see the file header).
     *
     * @return [OpenOutcome.Opened], [OpenOutcome.NeedsPassword] (never with `wrongPassword` here)
     *   or [OpenOutcome.Failed] with the errors of `ViewerRepository.open`.
     */
    suspend fun open(document: PdfDocumentRef): OpenOutcome {
        val candidate = knownPassword ?: passwords.get(document).getOrNull()
        val result = viewer.open(document, candidate)
        val staleRemembered = candidate != null && (result as? AppResult.Failure)?.error is AppError.WrongPassword
        if (staleRemembered) {
            knownPassword = null
            // A failed delete only means asking again next time too; nothing to report.
            passwords.forget(document)
        }
        if (result is AppResult.Success) knownPassword = candidate
        // A stale password is not the user's typing mistake: ask without the "wrong password" line.
        return if (staleRemembered) OpenOutcome.NeedsPassword(wrongPassword = false) else result.toOutcome()
    }

    /**
     * Opens [document] with the password the user typed.
     *
     * @param remember true when "Remember for this file" is ticked: a working password is then
     *   stored encrypted. A failed store only loses the convenience, so it isn't reported.
     * @return [OpenOutcome.Opened], [OpenOutcome.NeedsPassword] with `wrongPassword = true` (E22)
     *   or [OpenOutcome.Failed].
     */
    suspend fun unlock(document: PdfDocumentRef, password: String, remember: Boolean): OpenOutcome {
        val result = viewer.open(document, password)
        if (result is AppResult.Success) {
            knownPassword = password
            if (remember) passwords.remember(document, password)
        }
        return result.toOutcome()
    }

    private fun AppResult<DocumentPages>.toOutcome(): OpenOutcome = when (this) {
        is AppResult.Success -> OpenOutcome.Opened(value)
        is AppResult.Failure -> when (error) {
            is AppError.PasswordRequired -> OpenOutcome.NeedsPassword(wrongPassword = false)
            is AppError.WrongPassword -> OpenOutcome.NeedsPassword(wrongPassword = true)
            else -> OpenOutcome.Failed(error)
        }
    }
}
