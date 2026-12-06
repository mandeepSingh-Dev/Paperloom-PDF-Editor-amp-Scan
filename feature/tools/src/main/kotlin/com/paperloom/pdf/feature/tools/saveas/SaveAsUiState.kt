/**
 * State, events and effects of the Save as sheet (`feature:tools`, P7.7; canvas `SaveAs`).
 *
 * Opened from a Result card's "Save to" (P7.6). It saves one tool output either as a new copy
 * (name field, default `{name}_{tool}` = the output's own name; folder row = `Download/Paperloom`
 * or any place through the system "Save to…" picker) or over the original input ("Replace
 * original", one-in one-out runs on a writable document). A name already used in
 * `Download/Paperloom` shows "A file with this name already exists" with Keep both / Replace.
 */
package com.paperloom.pdf.feature.tools.saveas

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.settings.SaveLocation as DefaultSaveLocation

/** Where a result ends up. */
enum class SaveLocation {
    /** `Download/Paperloom` (the folder row's default). */
    Downloads,

    /** A place the user picked with the system "Save to…" picker. */
    ChosenPlace,

    /** Written over the tool's input file. */
    ReplacedOriginal
}

/** New copy or Replace original (segmented control). */
enum class SaveMode { NewCopy, ReplaceOriginal }

/**
 * What to save; built by the Result screen when "Save to" is tapped.
 *
 * @property source the app-private output (`file://` in `ToolOutputStore`).
 * @property suggestedName the name to start with, without `.pdf` (the output's own name, which
 *   tools build as `{name}_{tool}`). User data: never logged.
 * @property original the input to overwrite with "Replace original", or null when that isn't
 *   offered (several inputs or outputs, or an input the app can't write to).
 */
data class SaveAsRequest(val source: PdfDocumentRef, val suggestedName: String, val original: PdfDocumentRef?) {
    /** Hides the refs and name (ADR-007). */
    override fun toString(): String = "SaveAsRequest(canReplace=${original != null})"
}

/**
 * Everything the sheet shows.
 *
 * @property request what is being saved; null before the sheet is opened.
 * @property name the edited name without `.pdf`. User data: never logged.
 * @property mode new copy or replace original.
 * @property originalName the original's display name for the replace note, once read.
 * @property conflict an existing `Download/Paperloom` file with [name]; shows Keep both / Replace.
 * @property error catalogue text under the field (or under the replace note), or null.
 * @property shakeTrigger bumped on every failed try, so the field shakes (ADR-009).
 * @property isSaving the copy is running (sheet disabled, button spinner).
 * @property defaultLocation preference used for new copies.
 */
data class SaveAsUiState(
    val request: SaveAsRequest? = null,
    val name: String = "",
    val mode: SaveMode = SaveMode.NewCopy,
    val originalName: String? = null,
    val conflict: PdfDocumentRef? = null,
    val error: UiText? = null,
    val shakeTrigger: Int = 0,
    val isSaving: Boolean = false,
    val defaultLocation: DefaultSaveLocation = DefaultSaveLocation.DOWNLOADS
) {
    /** "Replace original" is offered for this output. */
    val canReplaceOriginal: Boolean get() = request?.original != null

    /** Hides the name and refs (ADR-007). */
    override fun toString(): String =
        "SaveAsUiState($mode, conflict=${conflict != null}, error=${error != null}, saving=$isSaving)"
}

/** User actions in the sheet. */
sealed interface SaveAsEvent {
    /** The sheet opened for [request]; resets everything. */
    data class Open(val request: SaveAsRequest) : SaveAsEvent

    /** Typing in the name field; clears a conflict or error. */
    data class NameChanged(val name: String) : SaveAsEvent {
        /** Hides the name (ADR-007). */
        override fun toString(): String = "NameChanged(<redacted>)"
    }

    /** New copy / Replace original. */
    data class ModeChanged(val mode: SaveMode) : SaveAsEvent

    /** The Save (or "Replace original") button, or the keyboard's Done key. */
    data object Save : SaveAsEvent

    /** "Keep both" after a conflict: save next to the existing file under a free name. */
    data object KeepBoth : SaveAsEvent

    /** "Replace" after a conflict: overwrite the existing `Download/Paperloom` file. */
    data object ReplaceExisting : SaveAsEvent

    /** The folder row: pick another place with the system "Save to…" picker. */
    data object ChooseFolder : SaveAsEvent

    /** The system picker returned [uri] (a new writable document), or null when cancelled. */
    data class FolderChosen(val uri: String?) : SaveAsEvent {
        /** Hides the URI (ADR-007). */
        override fun toString(): String = "FolderChosen(${uri != null})"
    }

    /** Android 9 only: the answer to the storage permission needed for Downloads. */
    data class StoragePermissionResult(val granted: Boolean) : SaveAsEvent
}

/** One-off effects of the sheet. */
sealed interface SaveAsEffect {
    /**
     * Saved: the Result screen updates the card and closes the sheet.
     *
     * @property source the output that was saved.
     * @property saved where it is now.
     * @property location which kind of place.
     * @property name its display name there (may differ from the typed one, e.g. "name (1).pdf").
     */
    data class Saved(
        val source: PdfDocumentRef,
        val saved: PdfDocumentRef,
        val location: SaveLocation,
        val name: String
    ) : SaveAsEffect {
        /** Hides the refs and name (ADR-007). */
        override fun toString(): String = "Saved($location)"
    }

    /** Open the system "Save to…" picker with [suggestedName] (with `.pdf`). */
    data class CreateDocument(val suggestedName: String) : SaveAsEffect {
        /** Hides the name (ADR-007). */
        override fun toString(): String = "CreateDocument(<redacted>)"
    }

    /** Android 9: ask for `WRITE_EXTERNAL_STORAGE` before saving to Downloads. */
    data object RequestStoragePermission : SaveAsEffect
}
