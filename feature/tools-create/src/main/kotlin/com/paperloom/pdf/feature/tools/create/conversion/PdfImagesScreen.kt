/**
 * PDF to images settings from the Canvas. The worker writes a compressed page archive.
 */
package com.paperloom.pdf.feature.tools.create.conversion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.ImageExportTarget
import com.paperloom.pdf.core.model.tool.PdfImageFormat
import com.paperloom.pdf.core.model.tool.PdfImageResolution
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.SelectedFileCard
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.error.UiAction
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.create.R
import kotlin.math.roundToInt

/**
 * Configures page image format, DPI and the preferred Result destination.
 *
 * @param onBack returns to the picker.
 * @param onStart queues Processing.
 * @param viewModel supplies the source and current options.
 */
@Composable
internal fun PdfImagesScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: PdfImagesViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PdfImagesContent(
        state = state,
        onBack = onBack,
        onRetry = viewModel::load,
        onOptions = viewModel::setOptions,
        onConvert = { onStart(ToolId.PdfToImages, listOf(state.ref), state.options) }
    )
}

/** Draws the image settings, loading state and Convert button. */
@Composable
private fun PdfImagesContent(
    state: PdfImagesState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOptions: (ToolOptions.PdfToImages) -> Unit,
    onConvert: () -> Unit,
    modifier: Modifier = Modifier
) {
    val count = state.pages.size
    val ready = state.file != null && count > 0 && !state.needsLowerResolution
    ToolScaffold(
        title = stringResource(R.string.pdf_convert_images),
        cta = ToolCta(pluralStringResource(R.plurals.pdf_convert_pages, count, count), enabled = ready),
        onBack = onBack,
        onCta = onConvert,
        modifier = modifier,
        validationError = if (state.needsLowerResolution) stringResource(R.string.pdf_convert_large_raster) else null
    ) {
        val error = state.error
        when {
            error != null -> ErrorView(error, { if (it == UiAction.Retry) onRetry() else onBack() })
            state.file == null -> SkeletonLoader()
            else -> ImageOptions(state, onOptions, onBack)
        }
    }
}

/** Source card and individual output controls. */
@Composable
private fun ImageOptions(state: PdfImagesState, onOptions: (ToolOptions.PdfToImages) -> Unit, onBack: () -> Unit) {
    val file = state.file ?: return
    val count = state.pages.size
    val options = state.options
    val pages = pluralStringResource(R.plurals.pdf_convert_source_pages, count, count)
    val size = UiText.FileSize(file.sizeBytes).asString()
    val style = PaperloomTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        SelectedFileCard(
            name = file.displayName,
            details = if (file.sizeBytes >= 0) {
                stringResource(R.string.pdf_convert_file_details, pages, size)
            } else {
                pages
            },
            thumbnail = PdfThumbnailRequest(state.ref),
            changeLabel = stringResource(R.string.pdf_convert_change),
            onChange = onBack
        )
        Text(stringResource(R.string.pdf_convert_format), style = style.labelLarge)
        ChipRow(
            labels = PdfImageFormat.entries.map { stringResource(it.label()) },
            selectedIndex = options.format.ordinal,
            onSelect = { onOptions(options.copy(format = PdfImageFormat.entries[it])) }
        )
        if (options.format != PdfImageFormat.Png) {
            Text(stringResource(R.string.pdf_convert_quality, options.quality), style = style.labelLarge)
            Slider(
                value = options.quality.toFloat(),
                valueRange = 1f..100f,
                onValueChange = { onOptions(options.copy(quality = it.roundToInt())) }
            )
        }
        ResolutionOptions(state, onOptions)
        Text(stringResource(R.string.pdf_convert_save_to), style = style.labelLarge)
        ChipRow(
            labels = ImageExportTarget.entries.map { stringResource(it.label()) },
            selectedIndex = options.destination.ordinal,
            onSelect = { onOptions(options.copy(destination = ImageExportTarget.entries[it])) }
        )
        val estimate = UiText.FileSize(state.approximateBytes).asString()
        Text(stringResource(R.string.pdf_convert_estimate, estimate), style = style.bodySmall)
    }
}

/** Shows the presets and the first page's expected dimensions at each DPI. */
@Composable
private fun ResolutionOptions(state: PdfImagesState, onOptions: (ToolOptions.PdfToImages) -> Unit) {
    Text(stringResource(R.string.pdf_convert_resolution), style = PaperloomTheme.typography.labelLarge)
    PdfImageResolution.entries.forEach { resolution ->
        val pixels = state.firstPixels(resolution)
        OptionCard(
            title = stringResource(resolution.label(), resolution.dpi),
            description = pixels?.let { stringResource(R.string.pdf_convert_pixels, it.first, it.second) },
            selected = resolution == state.options.resolution,
            onClick = { onOptions(state.options.copy(resolution = resolution)) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Localized format label. */
private fun PdfImageFormat.label(): Int = when (this) {
    PdfImageFormat.Jpg -> R.string.pdf_convert_jpg
    PdfImageFormat.Png -> R.string.pdf_convert_png
    PdfImageFormat.Webp -> R.string.pdf_convert_webp
}

/** Localized DPI preset label. */
private fun PdfImageResolution.label(): Int = when (this) {
    PdfImageResolution.Screen -> R.string.pdf_convert_screen
    PdfImageResolution.Standard -> R.string.pdf_convert_standard
    PdfImageResolution.Print -> R.string.pdf_convert_print
}

/** Localized preferred export destination. */
private fun ImageExportTarget.label(): Int = when (this) {
    ImageExportTarget.Gallery -> R.string.pdf_convert_gallery
    ImageExportTarget.Folder -> R.string.pdf_convert_folder
    ImageExportTarget.Zip -> R.string.pdf_convert_zip
}

/** The loading state with the standard tool chrome in both themes. */
@PreviewLightDark
@Composable
private fun PdfImagesPreview() {
    PaperloomTheme {
        PdfImagesContent(PdfImagesState(PdfDocumentRef("file:///preview.pdf")), {}, {}, {}, {})
    }
}
