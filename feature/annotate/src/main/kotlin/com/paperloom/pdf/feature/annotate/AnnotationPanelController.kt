/**
 * Coordinates annotation panels and local presets through the feature:annotate state host.
 */
package com.paperloom.pdf.feature.annotate

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.annotation.AnnotationListRepository
import com.paperloom.pdf.core.domain.annotation.recolorSelected
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.settings.AnnotationPresets
import com.paperloom.pdf.core.ui.error.toUiMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Loads stored annotations and manages user-selected presets in the screen scope.
 * @param annotationList reads embedded PDF annotations.
 * @param settings stores reusable annotation choices.
 * @param host owns screen state, effects and coroutine scope.
 * @param document open PDF.
 * @param password provides the in-memory PDF password at read time.
 * @param sessionTag provides the writer session used to skip annotations already in the editor.
 */
internal class AnnotationPanelController(
    private val annotationList: AnnotationListRepository,
    private val settings: SettingsRepository,
    private val host: AnnotateHost,
    private val document: PdfDocumentRef,
    private val password: () -> String?,
    private val sessionTag: () -> String
) {
    private var listJob: Job? = null
    private val presetWrites = Mutex()

    /** Observes settings in the screen scope. */
    fun start() {
        host.scope.launch {
            settings.settings.collect { stored ->
                host.update { copy(panels = panels.copy(presets = stored.annotationPresets)) }
            }
        }
    }

    /** Routes an [event] from the annotation list, stamp picker or colour picker. */
    fun onEvent(event: AnnotatePanelEvent) {
        when (event) {
            is AnnotatePanelEvent.Open -> {
                host.update { copy(panels = panels.copy(open = event.panel)) }
                if (event.panel == AnnotationPanel.List) readList()
            }
            AnnotatePanelEvent.Close -> host.update { copy(panels = panels.copy(open = null)) }
            is AnnotatePanelEvent.Filter -> host.update { copy(panels = panels.copy(filter = event.filter)) }
            is AnnotatePanelEvent.Jump -> host.update {
                val annotation = event.id?.let(editor.document::find)
                copy(
                    tool = AnnotateTool.Hand,
                    editor = editor.copy(selection = annotation?.id?.let(::setOf).orEmpty()),
                    panels = panels.copy(open = null, jumpPage = event.page)
                )
            }
            AnnotatePanelEvent.JumpHandled -> host.update { copy(panels = panels.copy(jumpPage = null)) }
            is AnnotatePanelEvent.ChooseStamp -> chooseStamp(event.stamp)
            is AnnotatePanelEvent.CreateStamp -> {
                val label = event.label.trim().replace(WHITESPACE, " ").take(MAX_STAMP_LABEL)
                if (label.isNotBlank()) {
                    chooseStamp(StampSelection(StampKind.Custom, label))
                    savePresets { copy(stamps = (listOf(label) + stamps).distinct().take(MAX_CUSTOM_STAMPS)) }
                }
            }
            is AnnotatePanelEvent.ChooseColour -> {
                val argb = event.argb
                host.update {
                    val updated = if (tool == AnnotateTool.Hand) editor.recolorSelected(argb) else editor
                    copy(editor = updated, panels = panels.copy(open = null, customArgb = argb))
                }
                rememberColour(argb)
            }
        }
    }

    private fun chooseStamp(stamp: StampSelection) = host.update {
        withTool(AnnotateTool.Note).copy(panels = panels.copy(stamp = stamp, open = null))
    }

    private fun readList() {
        listJob?.cancel()
        host.update { copy(panels = panels.copy(stored = null, error = null)) }
        listJob = host.scope.launch {
            when (val result = annotationList.list(document, password(), sessionTag())) {
                is AppResult.Success -> host.update { copy(panels = panels.copy(stored = result.value)) }
                is AppResult.Failure -> host.update { copy(panels = panels.copy(error = result.error.toUiMessage())) }
            }
        }
    }

    /** Remembers [argb] as the most recent ink. */
    fun rememberColour(argb: Int) = savePresets {
        copy(recentColors = (listOf(argb) + recentColors).distinct().take(MAX_RECENT_COLOURS))
    }

    private fun savePresets(change: AnnotationPresets.() -> AnnotationPresets) {
        host.scope.launch {
            presetWrites.withLock {
                val result = settings.update { it.copy(annotationPresets = it.annotationPresets.change()) }
                if (result is AppResult.Failure) {
                    host.effect(AnnotateEffect.ShowMessage(result.error.toUiMessage().title))
                }
            }
        }
    }
}

private val WHITESPACE = Regex("\\s+")
private const val MAX_CUSTOM_STAMPS = 24
private const val MAX_RECENT_COLOURS = 8
