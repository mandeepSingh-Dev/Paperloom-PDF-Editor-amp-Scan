/**
 * What form fill's helpers share with `FormFillViewModel` (`feature:sign`, P12.3 form fill).
 *
 * Same pattern as Fill & Sign's `SignHost`: loading (`FormFillLoader`) and saving (`FormSaveFlow`) are helpers that
 * work through one [FormFillHost] (the ViewModel's state, effects and scope), so the ViewModel stays small. The
 * repositories come in two injected groups so no constructor grows past its limit.
 */
package com.paperloom.pdf.feature.sign.form

import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.form.FormRepository
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.domain.viewer.RememberedPasswordRepository
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/** What the helpers need from `FormFillViewModel`. */
interface FormFillHost {
    /** The current screen state. */
    val state: FormFillUiState

    /** The ViewModel's scope (cancelled when the screen goes away). */
    val scope: CoroutineScope

    /**
     * Replaces the state.
     *
     * @param reducer builds the new state from the current one.
     */
    fun update(reducer: FormFillUiState.() -> FormFillUiState)

    /**
     * Sends a one-off effect to the screen.
     *
     * @param effect what the screen should do.
     */
    fun effect(effect: FormFillEffect)
}

/**
 * Repositories for opening the document and reading its form, injected as one.
 *
 * @property viewer render session and rendered page sizes (also reread after an overwrite).
 * @property passwords the remembered password of a protected file.
 * @property secrets the viewer's password handle from the route (ADR-010).
 * @property forms reads the fields.
 */
class FormReadRepositories @Inject constructor(
    val viewer: ViewerRepository,
    val passwords: RememberedPasswordRepository,
    val secrets: ToolSecretStore,
    val forms: FormRepository
)

/**
 * Repositories for writing the filled PDF, injected as one.
 *
 * @property forms writes the values into a copy of the PDF.
 * @property files saves that copy over the original or into Downloads.
 * @property tempFiles scratch folder for the written copy.
 */
class FormWriteRepositories @Inject constructor(
    val forms: FormRepository,
    val files: FileRepository,
    val tempFiles: TempFileManager
)
