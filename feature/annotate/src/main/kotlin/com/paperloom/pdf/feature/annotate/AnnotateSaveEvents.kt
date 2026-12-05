/**
 * Save-flow state and events of Annotate (`feature:annotate`, P11.6, canvas `SaveOptions`,
 * `DiscardDialog`).
 *
 * [AnnotateSaveEvent] is one more branch of the sealed [AnnotateEvent] (like P11.4's
 * `AnnotateObjectEvent`), handed as a whole to `AnnotateSaveFlow` (the Save pill, the save options
 * sheet, the Save button of the discard dialog) or `AnnotateDrafts` (the restore dialog).
 * [SaveSheet] is what the save options sheet shows while it is open.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.annotation.StampKind

/** Where "Save" writes. */
enum class SaveMode {
    /** Replace the original file. */
    Overwrite,

    /** Write a new file to `Download/Paperloom` and keep the original unchanged (canvas default). */
    Copy
}

/**
 * The save options sheet (canvas `SaveOptions`).
 *
 * @property mode overwrite the original or save a copy.
 * @property name the copy's file name without `.pdf`.
 * @property flatten draw the annotations into the pages (permanent, no longer editable).
 * @property nameError why the name can't be used, or null.
 * @property shakeTrigger bumped when the name is rejected, so the name field shakes.
 * @property closeAfterSave the sheet was opened from the discard dialog's "Save": leave after saving.
 */
data class SaveSheet(
    val mode: SaveMode = SaveMode.Copy,
    val name: String = "",
    val flatten: Boolean = false,
    val nameError: UiText? = null,
    val shakeTrigger: Int = 0,
    val closeAfterSave: Boolean = false
) {
    /** Hides the file name (ADR-007). */
    override fun toString(): String = "SaveSheet(mode=$mode, flatten=$flatten, closeAfterSave=$closeAfterSave)"
}

/** Every P11.6 event; `AnnotateViewModel` hands them all to the save flow. */
sealed interface AnnotateSaveEvent : AnnotateEvent {
    /** The Save pill in the top bar. */
    data object SaveTapped : AnnotateSaveEvent

    /** "Save" in the discard dialog: the sheet opens, and the screen closes after saving. */
    data object SaveFromDiscard : AnnotateSaveEvent

    /** The sheet was swiped away or its ✕ tapped. */
    data object SheetDismissed : AnnotateSaveEvent

    /** An option card ("Save" / "Save as copy") was tapped. */
    data class ModeSelected(val mode: SaveMode) : AnnotateSaveEvent

    /** The file name was edited. */
    data class NameChanged(val name: String) : AnnotateSaveEvent

    /** The "Flatten annotations" switch. */
    data class FlattenChanged(val flatten: Boolean) : AnnotateSaveEvent

    /**
     * The sheet's save button.
     *
     * @property stampLabels each stamp's printed label, read from `strings.xml` by the screen.
     */
    data class SaveConfirmed(val stampLabels: Map<StampKind, String>) : AnnotateSaveEvent

    /** Android 9's storage permission answer (needed to write Downloads there). */
    data class StoragePermissionResult(val granted: Boolean) : AnnotateSaveEvent

    /** "Restore" in the restore dialog: the draft becomes the annotations. */
    data object RestoreDraft : AnnotateSaveEvent

    /** "Discard" in the restore dialog: the draft is deleted. */
    data object DiscardDraft : AnnotateSaveEvent
}
