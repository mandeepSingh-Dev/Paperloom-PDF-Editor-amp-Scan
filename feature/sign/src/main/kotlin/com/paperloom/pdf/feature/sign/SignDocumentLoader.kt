/**
 * Opens the document Fill & Sign places signatures on (`feature:sign`, P12.2 signature placement).
 *
 * The same two reads as Annotate, both on IO inside the repositories: `ViewerRepository.open` (a
 * render session for the page images, and each page's rendered size) and
 * `PageGeometryRepository.pageGeometries` (crop box and `/Rotate`, for page space and the writer).
 * The password comes from the route's `ToolSecretStore` handle (the viewer's open password) or the
 * remembered one; it stays in memory for the life of the screen and is never logged (ADR-007,
 * ADR-010). Errors reach the screen as a catalogue `UiMessage` (ADR-006).
 */
package com.paperloom.pdf.feature.sign

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Loads one document's pages into the host's state and closes its render session at the end.
 *
 * @param repositories the reading repositories.
 * @param document the PDF to sign.
 * @param passwordId the route's `ToolSecretStore` handle, or null.
 * @param host the ViewModel's state, effects and scope.
 */
class SignDocumentLoader(
    private val repositories: SignDocumentRepositories,
    private val document: PdfDocumentRef,
    private val passwordId: String?,
    private val host: SignHost
) {
    /** The document's password once known (memory only, never logged). */
    var password: String? = null
        private set

    /** True between a successful `viewer.open` and `viewer.close`. */
    private var isOpen = false

    /** Page sizes from the successful `viewer.open`, reused on Retry so opens and closes stay paired. */
    private var openedSizes: List<PageSize>? = null

    private var loadJob: Job? = null

    /** Opens the pages (or shows what went wrong). Called once at start and on Retry. */
    fun load() {
        loadJob?.cancel()
        host.updateDoc { copy(isLoading = true, error = null) }
        loadJob = host.scope.launch {
            val known = passwordId?.let(repositories.secrets::get)
                ?: repositories.passwords.get(document).getOrNull()
            password = known
            val result = when (val sizes = pageSizes(known)) {
                is AppResult.Failure -> sizes
                is AppResult.Success ->
                    combinePages(sizes.value, repositories.geometries.pageGeometries(document, known))
            }
            host.updateDoc {
                when (result) {
                    is AppResult.Success -> copy(isLoading = false, pages = result.value, error = null)
                    is AppResult.Failure -> copy(isLoading = false, error = result.error.toUiMessage())
                }
            }
        }
    }

    /**
     * A button of the error view: Retry reopens, Report shares the code, every other one (OK,
     * choose another file…) leaves.
     *
     * @param action the tapped button.
     */
    fun onErrorAction(action: UiAction) {
        when (action) {
            UiAction.Retry -> load()
            UiAction.Report -> host.state.doc?.error?.let { host.effect(SignEffect.ShareReport(it.code)) }
            else -> host.effect(SignEffect.Close)
        }
    }

    /** Releases the render session (returns at once; for a protected file it also deletes the temp copy). */
    fun close() {
        if (isOpen) repositories.viewer.close(document)
        isOpen = false
    }

    /**
     * The rendered page sizes: opens the document the first time and reuses that open on Retry.
     *
     * @return the sizes, or the errors of `ViewerRepository.open` (E01, E02, E10, E20, E21, E22,
     *   E27, E03, E40).
     */
    private suspend fun pageSizes(password: String?): AppResult<List<PageSize>> {
        openedSizes?.let { return AppResult.Success(it) }
        return when (val opened = repositories.viewer.open(document, password)) {
            is AppResult.Failure -> opened
            is AppResult.Success -> {
                isOpen = true
                openedSizes = opened.value.pageSizes
                AppResult.Success(opened.value.pageSizes)
            }
        }
    }
}

/**
 * Pairs each rendered size with its geometry.
 *
 * @return the pages, the geometry read's error, or E20 `Corrupt` when the two reads disagree on
 *   the page count.
 */
private fun combinePages(sizes: List<PageSize>, geometry: AppResult<List<PageGeometry>>): AppResult<List<SignPage>> =
    when (geometry) {
        is AppResult.Failure -> geometry
        is AppResult.Success -> if (geometry.value.size == sizes.size) {
            AppResult.Success(sizes.zip(geometry.value) { size, page -> SignPage(size, page) })
        } else {
            AppResult.Failure(AppError.Corrupt())
        }
    }
