/**
 * State, events and effects of the Result screen (`feature:tools`, P7.6; canvas `Result`).
 *
 * The last of the four tool steps: what the tool made, with Open / Share, Save to / Print /
 * Delete, inline rename and "Continue with" chips. The outputs live in the app's private
 * `ToolOutputStore` folder (`core:work`) until the user saves them with the Save as sheet (P7.7).
 */
package com.paperloom.pdf.feature.tools.result

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.ui.system.PDF_MIME_TYPE
import com.paperloom.pdf.feature.tools.saveas.SaveAsRequest
import com.paperloom.pdf.feature.tools.saveas.SaveLocation
import java.io.OutputStream

/**
 * Where a result was saved by the Save as sheet (P7.7).
 *
 * @property ref the saved document.
 * @property location which kind of place, for the card's details and the Delete rules.
 */
data class SavedCopy(val ref: PdfDocumentRef, val location: SaveLocation) {
    /** Hides the ref (ADR-007). */
    override fun toString(): String = "SavedCopy($location)"
}

/**
 * One output of the run.
 *
 * @property ref the app-private working copy (`file://` in `ToolOutputStore`).
 * @property name display name with `.pdf`; empty until loaded. User data: never logged.
 * @property sizeBytes size in bytes, or -1 when unknown.
 * @property pageCount pages, or null when they couldn't be read.
 * @property saved where the user saved it, or null while only the working copy exists.
 */
data class ResultFile(
    val ref: PdfDocumentRef,
    val name: String = "",
    val sizeBytes: Long = -1,
    val pageCount: Int? = null,
    val saved: SavedCopy? = null
) {
    /** The file Open, Share, Print and Rename act on: the saved copy once there is one. */
    val current: PdfDocumentRef get() = saved?.ref ?: ref

    /**
     * True for a ZIP output (Split's "one ZIP", P8.3): it can only be shared or deleted, since the
     * viewer, printing, renaming and the Save as sheet handle PDFs only.
     */
    val isZip: Boolean get() = isZipUri(ref.uri)

    /** Hides the ref and name (ADR-007). */
    override fun toString(): String = "ResultFile(size=$sizeBytes, pages=$pageCount, saved=$saved)"
}

/**
 * "24.6 MB → 7.9 MB · 68% smaller" for a one-in, one-out run (canvas `Result`).
 *
 * @property beforeBytes the input's size.
 * @property afterBytes the output's size.
 */
data class SizeChange(val beforeBytes: Long, val afterBytes: Long) {
    /** Whole percent saved, or null when the output isn't smaller (no green pill then). */
    val percentSmaller: Int?
        get() = if (afterBytes in 0 until beforeBytes) {
            (((beforeBytes - afterBytes) * PERCENT) / beforeBytes).toInt().takeIf { it > 0 }
        } else {
            null
        }

    private companion object {
        const val PERCENT = 100L
    }
}

/**
 * The open rename dialog.
 *
 * @property index which output.
 * @property name the edited name without `.pdf`. User data: never logged.
 * @property error catalogue body (E06 / E07 …) under the field, or null.
 * @property shakeTrigger bumped on every rejected name.
 * @property isRenaming the rename is running (dialog disabled).
 */
data class RenameDialog(
    val index: Int,
    val name: String,
    val error: UiText? = null,
    val shakeTrigger: Int = 0,
    val isRenaming: Boolean = false
) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "RenameDialog($index, renaming=$isRenaming)"
}

/**
 * Everything the Result screen shows.
 *
 * @property tool the tool that ran.
 * @property inputs the files the tool started from (for "Replace original" and the size line).
 * @property files the outputs, in order; the screen closes when the last one is deleted.
 * @property sizeChange the before → after sizes, only for one input and one smaller output.
 * @property continueWith next-tool chips; tapping one hands the outputs to that tool.
 * @property renameDialog the open rename dialog, or null.
 * @property deleteIndex the output whose delete confirmation is open, or null.
 * @property saveAs the output the Save as sheet is open for, or null (P7.7).
 * @property isBusy a file action (delete) is running; buttons ignore taps.
 */
data class ResultUiState(
    val tool: Tool,
    val inputs: List<PdfDocumentRef>,
    val files: List<ResultFile>,
    val sizeChange: SizeChange? = null,
    val continueWith: List<ToolId> = emptyList(),
    val renameDialog: RenameDialog? = null,
    val deleteIndex: Int? = null,
    val saveAs: SaveAsRequest? = null,
    val isBusy: Boolean = false
) {
    /** True for a run with several outputs (e.g. Split): a list of cards and "3 files ready". */
    val isMultiFile: Boolean get() = files.size > 1

    /** The file whose delete confirmation is open. */
    val fileToDelete: ResultFile? get() = deleteIndex?.let(files::getOrNull)

    /** Hides the refs (ADR-007). */
    override fun toString(): String = "ResultUiState(${tool.id}, ${inputs.size} in, ${files.size} out)"
}

/** What a button on an output card does. */
enum class FileAction { Open, Share, SaveTo, Print, Rename, Delete }

/** User actions on the Result screen. */
sealed interface ResultEvent {
    /** ✕ or system back: leaves the result (outputs stay in the app's folder for 7 days). */
    data object Close : ResultEvent

    /** "Back to home". */
    data object BackToHome : ResultEvent

    /** A button on the card of output [index]. */
    data class OnFile(val index: Int, val action: FileAction) : ResultEvent

    /** Typing in the rename dialog. */
    data class RenameChanged(val name: String) : ResultEvent {
        /** Hides the name (ADR-007). */
        override fun toString(): String = "RenameChanged(<redacted>)"
    }

    /** "Rename" in the dialog or the keyboard's Done key. */
    data object RenameConfirmed : ResultEvent

    /** Cancel, back or outside tap on the rename dialog. */
    data object RenameDismissed : ResultEvent

    /** "Delete" in the confirmation. */
    data object DeleteConfirmed : ResultEvent

    /** Cancel on the delete confirmation. */
    data object DeleteDismissed : ResultEvent

    /** The Save as sheet saved output [source] (P7.7). */
    data class Saved(val source: PdfDocumentRef, val savedCopy: SavedCopy, val name: String) : ResultEvent {
        /** Hides the ref and name (ADR-007). */
        override fun toString(): String = "Saved(${savedCopy.location})"
    }

    /** The Save as sheet closed without saving. */
    data object SaveAsDismissed : ResultEvent

    /** A "Continue with" chip. */
    data class ContinueWith(val tool: ToolId) : ResultEvent
}

/** One-off effects of the Result screen. */
sealed interface ResultEffect {
    /** Leave the result through its explicit close action. */
    data object Close : ResultEffect

    /** Leave automatically when there are no accessible outputs left. */
    data object NoOutputs : ResultEffect

    /** Go to the Home tab. */
    data object BackToHome : ResultEffect

    /** Open [ref] in the viewer. */
    data class Open(val ref: PdfDocumentRef) : ResultEffect {
        /** Hides the ref (ADR-007). */
        override fun toString(): String = "Open(<redacted>)"
    }

    /**
     * Open the share sheet for [uri] (already a shareable URI) as [mimeType] (`application/zip`
     * for a ZIP output).
     */
    data class Share(val uri: String, val mimeType: String = PDF_MIME_TYPE) : ResultEffect {
        /** Hides the URI (ADR-007). */
        override fun toString(): String = "Share(<redacted>)"
    }

    /** Start a print job named [jobName]; [write] streams the PDF through the repository. */
    class Print(val jobName: String, val write: suspend (OutputStream) -> AppResult<Unit>) : ResultEffect {
        /** Hides the name (ADR-007). */
        override fun toString(): String = "Print(<redacted>)"
    }

    /** Show a snackbar. */
    data class ShowMessage(val message: UiText) : ResultEffect

    /**
     * Hand [files] to [tool]: `:app` opens its configure step (one file) or its picker with them
     * preselected (multi-select tools such as Merge).
     */
    data class ContinueWith(val tool: ToolId, val files: List<PdfDocumentRef>) : ResultEffect {
        /** Hides the refs (ADR-007). */
        override fun toString(): String = "ContinueWith($tool, ${files.size} files)"
    }
}

/** File-name extension of Split's ZIP output (`ToolOutputStore` keeps it, session 8A). */
private const val ZIP_EXTENSION = ".zip"

/** True when [uri] (an app-private output, `file://…/name.zip`) is a ZIP. */
internal fun isZipUri(uri: String): Boolean = uri.endsWith(ZIP_EXTENSION, ignoreCase = true)
