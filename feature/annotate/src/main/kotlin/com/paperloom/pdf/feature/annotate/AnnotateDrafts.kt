/**
 * Annotate's auto-saved draft (`feature:annotate`, P11.6: "auto-save draft every 10 s, restore
 * after crash").
 *
 * [AnnotateDrafts] works for `AnnotateViewModel` through [AnnotateHost]:
 * - every [AUTO_SAVE_MS] it saves the annotations as the draft when they are unsaved and changed
 *   since the last tick, and clears the draft when there is nothing unsaved any more (undone back
 *   to the saved state);
 * - once the pages are open it looks for a draft left by a crash or a killed app and, if one has
 *   annotations on pages the file still has, shows the restore dialog. Until that check is done
 *   (and while the dialog is up) nothing is auto-saved, so the old draft is never overwritten
 *   before the user chose;
 * - leaving the screen (✕ with nothing unsaved, "Discard", or after a save that closes) deletes the
 *   draft and its picture copies, then closes. Only a crash or a killed app leaves a draft behind.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.domain.annotation.AnnotationEditor
import com.paperloom.pdf.core.model.annotation.AnnotationDocument
import com.paperloom.pdf.core.model.annotation.AnnotationDraft
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Saves, offers and deletes the draft of one Annotate screen.
 *
 * @param saver the draft repository calls.
 * @param host the ViewModel's state and effects.
 */
class AnnotateDrafts(private val saver: AnnotateSaver, private val host: AnnotateHost) {

    /** The annotations the last tick stored, or null when no draft of this visit is stored. */
    private var lastSaved: AnnotationDocument? = null

    /** The draft shown in the restore dialog, until the user chose. */
    private var offered: AnnotationDraft? = null

    /** The look for an old draft has started (only once per screen). */
    private var checkStarted = false
    private var completeRestore: (() -> Unit)? = null

    /** The look for an old draft is done; auto-saving may begin. */
    private var checked = false

    /** The screen is closing; no more auto-saves. */
    private var leaving = false

    /** Starts the auto-save loop on the ViewModel's scope (it stops with the screen). */
    fun start() {
        host.scope.launch {
            while (isActive) {
                delay(AUTO_SAVE_MS)
                tick()
            }
        }
    }

    /** One auto-save: store changed unsaved annotations, or clear a draft nothing needs any more. */
    private suspend fun tick() {
        val state = host.state
        val annotations = state.editor.document
        when {
            !checked || leaving || state.showRestore -> Unit

            state.hasChanges && annotations != lastSaved -> {
                saver.saveDraft(annotations)
                lastSaved = annotations
            }

            !state.hasChanges && lastSaved != null -> {
                saver.clearDraft()
                lastSaved = null
            }
        }
    }

    /**
     * Looks for a draft left by a crash (once, after the pages opened) and offers it when it has
     * annotations on pages the file still has.
     * @param onReady runs an incoming edit after any previous draft is resolved.
     */
    fun offerRestore(onReady: () -> Unit = {}) {
        if (checkStarted) return
        checkStarted = true
        host.scope.launch {
            val pageCount = host.state.pageCount
            val draft = saver.loadDraft()?.takeIf { found ->
                found.document.annotations.any { it.pageIndex < pageCount }
            }
            checked = true
            if (draft != null && !host.state.hasChanges) {
                offered = draft
                completeRestore = onReady
                host.update { copy(showRestore = true) }
            } else {
                onReady()
            }
        }
    }

    /**
     * "Restore": the draft's annotations (on pages the file still has) become the annotations,
     * unsaved, and the draft's session tag comes back, so saving replaces what that session
     * already saved into the file.
     */
    fun restore() {
        val draft = offered
        offered = null
        host.update {
            if (draft == null) {
                copy(showRestore = false)
            } else {
                val kept = draft.document.annotations.filter { it.pageIndex < pageCount }
                copy(showRestore = false, editor = AnnotationEditor.restored(draft.document.copy(annotations = kept)))
            }
        }
        draft?.let { saver.sessionTag = it.sessionTag }
        finishRestore()
    }

    /** "Discard": deletes the old draft and its pictures. */
    fun discard() {
        offered = null
        host.update { copy(showRestore = false) }
        host.scope.launch {
            saver.deleteDraft()
            finishRestore()
        }
    }

    private fun finishRestore() {
        val callback = completeRestore
        completeRestore = null
        callback?.invoke()
    }

    /** After a save: the draft is no longer needed (its picture copies stay for the screen). */
    fun onSaved() {
        lastSaved = null
        host.scope.launch { saver.clearDraft() }
    }

    /** Deletes the draft, then closes the screen. */
    fun leave() {
        leaving = true
        host.scope.launch {
            saver.deleteDraft()
            host.effect(AnnotateEffect.Close)
        }
    }

    private companion object {
        /** The plan's auto-save interval: 10 seconds. */
        const val AUTO_SAVE_MS = 10_000L
    }
}
