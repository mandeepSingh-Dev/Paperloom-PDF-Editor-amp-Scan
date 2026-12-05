/**
 * Opens the document form fill works on (`feature:sign`, P12.3 form fill).
 *
 * Two reads, both on IO inside the repositories: `ViewerRepository.open` (a render session for the page images, and
 * each page's rendered size) and `FormRepository.readFields` (the fillable fields, or E23 for an XFA form). The
 * password comes from the route's `ToolSecretStore` handle (the viewer's open password) or the remembered one; it
 * stays in memory for the life of the screen and is never logged (ADR-007, ADR-010). Errors reach the screen as a
 * catalogue `UiMessage` (ADR-006). Same shape as Fill & Sign's `SignDocumentLoader`.
 */
package com.paperloom.pdf.feature.sign.form

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Loads one document's pages and fields into the host's state and closes its render session at the end.
 *
 * @param repositories the reading repositories.
 * @param document the PDF to fill.
 * @param passwordId the route's `ToolSecretStore` handle, or null.
 * @param host the ViewModel's state, effects and scope.
 */
class FormFillLoader(
    private val repositories: FormReadRepositories,
    private val document: PdfDocumentRef,
    private val passwordId: String?,
    private val host: FormFillHost
) {
    /** The document's password once known (memory only, never logged). */
    var password: String? = null
        private set

    /** True between a successful `viewer.open` and `viewer.close`. */
    private var isOpen = false

    /** Page sizes from the successful `viewer.open`, reused on Retry so opens and closes stay paired. */
    private var openedSizes: List<PageSize>? = null

    private var loadJob: Job? = null

    /** Opens the pages and reads the fields (or shows what went wrong). Called once at start and on Retry. */
    fun load() {
        loadJob?.cancel()
        host.update { copy(isLoading = true, error = null) }
        loadJob = host.scope.launch {
            val known = passwordId?.let(repositories.secrets::get)
                ?: repositories.passwords.get(document).getOrNull()
            password = known
            val sizes = pageSizes(known)
            val fields = if (sizes is AppResult.Success) repositories.forms.readFields(document, known) else null
            host.update {
                when {
                    sizes is AppResult.Failure -> copy(isLoading = false, error = sizes.error.toUiMessage())
                    fields is AppResult.Failure -> copy(isLoading = false, error = fields.error.toUiMessage())
                    else -> loaded(sizes.getOrNull().orEmpty(), fields?.getOrNull().orEmpty())
                }
            }
        }
    }

    /**
     * A button of the error view: Retry reopens, Report shares the code, every other one (OK, Open in viewer,
     * choose another file…) leaves.
     *
     * @param action the tapped button.
     */
    fun onErrorAction(action: UiAction) {
        when (action) {
            UiAction.Retry -> load()
            UiAction.Report -> host.state.error?.let { host.effect(FormFillEffect.ShareReport(it.code)) }
            else -> host.effect(FormFillEffect.Close)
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
     * @return the sizes, or the errors of `ViewerRepository.open` (E01, E02, E10, E20, E21, E22, E27, E03, E40).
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
 * The state once pages and fields are read: fields whose widgets point past the last page (the two reads disagree)
 * are dropped, so the page layers never index out of range.
 */
private fun FormFillUiState.loaded(pages: List<PageSize>, fields: List<FormField>): FormFillUiState = copy(
    isLoading = false,
    error = null,
    pages = pages,
    fields = fields.filter { field -> field.widgets.all { it.pageIndex in pages.indices } },
    values = emptyMap()
)
