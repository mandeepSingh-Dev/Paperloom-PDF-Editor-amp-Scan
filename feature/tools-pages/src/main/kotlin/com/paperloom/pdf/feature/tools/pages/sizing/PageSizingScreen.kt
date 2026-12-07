/**
 * Shared tool scaffold for Crop and Resize, including normal Processing navigation.
 */
package com.paperloom.pdf.feature.tools.pages.sizing

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.geometry.PageRotation
import com.paperloom.pdf.core.model.geometry.PdfRect
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.pages.R
import com.paperloom.pdf.feature.tools.pages.common.PagesToolFile

/**
 * Opens a sizing tool for the picked PDF.
 *
 * @param onBack returns to the picker.
 * @param onStart sends the selected tool, file and options to Processing.
 * @param viewModel supplies the configure state and effects.
 */
@Composable
internal fun PageSizingScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: PageSizingViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SizingEffect.Back -> onBack()
            is SizingEffect.Run -> onStart(state.tool.id, listOf(state.ref), effect.options)
        }
    }
    PageSizingContent(state, viewModel::onEvent, onBack)
}

/** Draws the loaded controls, loading skeleton or catalogue error. */
@Composable
private fun PageSizingContent(
    state: PageSizingState,
    onEvent: (SizingEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val crop = state.tool.id == ToolId.Crop
    val targets = if (crop) state.crop.count(state.count) else state.count
    val label = if (crop) R.plurals.sizing_crop_count else R.plurals.sizing_resize_count
    val resizeError = if (!crop && state.file != null && state.options == null) {
        stringResource(R.string.sizing_resize_invalid)
    } else {
        null
    }
    ToolScaffold(
        title = stringResource(if (crop) R.string.sizing_crop_title else R.string.sizing_resize_title),
        onBack = onBack,
        cta = ToolCta(
            text = pluralStringResource(label, targets, targets),
            enabled = state.options != null,
            loading = state.crop.detecting
        ),
        onCta = { onEvent(SizingEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        validationError = state.message?.asString() ?: resizeError
    ) {
        val error = state.loadError
        when {
            error != null -> ErrorView(error, { onEvent(SizingEvent.Error(it)) }, Modifier.fillMaxWidth())
            state.file == null -> SkeletonLoader()
            crop -> CropControls(state, onEvent)
            else -> ResizeControls(state, onEvent, onBack)
        }
    }
}

/** Shows the Crop controls in both themes. */
@PreviewLightDark
@Composable
private fun CropPreview() {
    PaperloomTheme { PageSizingContent(previewState(ToolId.Crop), {}, {}) }
}

/** Shows the Resize controls in both themes. */
@PreviewLightDark
@Composable
private fun ResizePreview() {
    PaperloomTheme { PageSizingContent(previewState(ToolId.Resize), {}, {}) }
}

/** Sample configuration for either [tool], used only in previews. */
@Suppress("MagicNumber") // Fixed dimensions and file details for IDE previews.
private fun previewState(tool: ToolId): PageSizingState {
    val ref = PdfDocumentRef("file:///preview.pdf")
    val geometry = PageGeometry(PdfRect(0f, 0f, 595f, 842f), PageRotation.None)
    return PageSizingState(
        tool = ToolRegistry[tool],
        ref = ref,
        file = PagesToolFile(ref, "Preview.pdf", 512_000L, 3),
        geometries = List(3) { geometry }
    )
}
