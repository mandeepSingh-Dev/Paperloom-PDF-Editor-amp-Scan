/**
 * What Fill & Sign's helpers share with `SignViewModel` (`feature:sign`, P12.2 signature placement).
 *
 * The ViewModel stays small by handing document loading (`SignDocumentLoader`), placement
 * (`SignPlacementFlow`) and saving (`SignSaveFlow`) to helpers that work through one [SignHost]:
 * the ViewModel's state, effects and scope (the same pattern as Annotate's `AnnotateHost`). The
 * repositories they need are injected as two groups, so no constructor grows past its limit.
 */
package com.paperloom.pdf.feature.sign

import com.paperloom.pdf.core.domain.annotation.AnnotationContentRepository
import com.paperloom.pdf.core.domain.annotation.AnnotationWriterRepository
import com.paperloom.pdf.core.domain.annotation.PageGeometryRepository
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.domain.viewer.RememberedPasswordRepository
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope

/** What the helpers need from `SignViewModel`. */
interface SignHost {
    /** The current screen state. */
    val state: SignUiState

    /** The ViewModel's scope (cancelled when the screen goes away). */
    val scope: CoroutineScope

    /**
     * Replaces the state.
     *
     * @param reducer builds the new state from the current one.
     */
    fun update(reducer: SignUiState.() -> SignUiState)

    /**
     * Sends a one-off effect to the screen.
     *
     * @param effect what the screen should do.
     */
    fun effect(effect: SignEffect)
}

/**
 * Changes the document part of the state; does nothing in the signatures-only mode.
 *
 * @param change builds the new document state from the current one.
 */
internal fun SignHost.updateDoc(change: SignDocumentState.() -> SignDocumentState) {
    update { doc?.let { copy(doc = it.change()) } ?: this }
}

/**
 * Repositories for opening and showing the document, injected as one.
 *
 * @property viewer render session and rendered page sizes.
 * @property geometries crop box and `/Rotate` per page (page space).
 * @property passwords the remembered password of a protected file.
 * @property secrets the viewer's password handle from the route (ADR-010).
 * @property content a signature PNG's pixel size (for its locked ratio).
 */
class SignDocumentRepositories @Inject constructor(
    val viewer: ViewerRepository,
    val geometries: PageGeometryRepository,
    val passwords: RememberedPasswordRepository,
    val secrets: ToolSecretStore,
    val content: AnnotationContentRepository
)

/**
 * Repositories for writing the signed PDF, injected as one.
 *
 * @property writer writes the signatures as pictures into a copy of the PDF (P11.5).
 * @property files saves that copy over the original or into Downloads.
 * @property tempFiles scratch folder for the written copy.
 */
class SignWriteRepositories @Inject constructor(
    val writer: AnnotationWriterRepository,
    val files: FileRepository,
    val tempFiles: TempFileManager
)
