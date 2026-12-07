/** Configures the Batch B image extraction and grayscale workers. */
package com.paperloom.pdf.batch

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.pagerange.PageRangeFormatter
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.EmbeddedImage
import com.paperloom.pdf.core.domain.tool.EmbeddedImages
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.model.tool.OcrScript
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Selects drawn images by page and dimensions before exporting them. */
@Composable
internal fun ExtractImagesScreen(
    ref: PdfDocumentRef,
    onBack: () -> Unit,
    onStart: (ToolOptions.ExtractImages) -> Unit,
    modifier: Modifier = Modifier,
    model: BatchBViewModel = hiltViewModel()
) {
    val result by produceState<AppResult<EmbeddedImages>?>(null, ref) { value = model.images(ref) }
    val inventory = (result as? AppResult.Success)?.value
    var hideTiny by rememberSaveable(ref.uri) { mutableStateOf(false) }
    var selected by rememberSaveable(ref.uri) { mutableStateOf(intArrayOf()) }
    val visible = remember(inventory, hideTiny) {
        inventory?.images.orEmpty().filter { !hideTiny || minOf(it.width, it.height) >= TINY_EDGE }
    }
    val chosen = remember(visible, selected) {
        val ids = selected.toSet()
        visible.mapNotNull { it.number.takeIf(ids::contains) }
    }
    val encoded = remember(chosen) { PageRangeFormatter.format(chosen) }
    val spacing = PaperloomTheme.spacing
    Scaffold(
        modifier = modifier,
        containerColor = PaperloomTheme.colors.background,
        topBar = { AppTopBar(stringResource(R.string.batch_b_extract), onBack = onBack) },
        bottomBar = {
            if (inventory != null && inventory.images.isNotEmpty()) {
                PrimaryButton(
                    text = pluralStringResource(R.plurals.batch_b_save_images, chosen.size, chosen.size),
                    onClick = { onStart(ToolOptions.ExtractImages(inventory.images.size, encoded)) },
                    enabled = chosen.isNotEmpty() && encoded.length <= MAX_SELECTION,
                    modifier = Modifier.fillMaxWidth().padding(spacing.lg)
                )
            }
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(GRID_COLUMNS),
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                when (val loaded = result) {
                    null -> SkeletonLoader()
                    is AppResult.Failure -> BatchBError(loaded.error)
                    is AppResult.Success -> ImageFilters(loaded.value, visible.size, chosen.size, hideTiny, {
                        hideTiny = it
                    }, {
                        selected = if (chosen.size == visible.size) intArrayOf()
                        else visible.map(EmbeddedImage::number).toIntArray()
                    })
                }
            }
            items(visible, key = { it.number }) { image ->
                ImageChoice(image, image.number in selected) {
                    selected = if (it) {
                        selected + image.number
                    } else {
                        selected.filterNot { id -> id == image.number }.toIntArray()
                    }
                }
            }
            if (encoded.length > MAX_SELECTION) item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.batch_b_selection_limit))
            }
        }
    }
}

@Composable
private fun ImageFilters(
    inventory: EmbeddedImages,
    visible: Int,
    selected: Int,
    hideTiny: Boolean,
    onHide: (Boolean) -> Unit,
    onSelect: () -> Unit
) {
    Column {
        if (inventory.images.isEmpty()) {
            Text(stringResource(R.string.batch_b_no_images))
        } else {
            val imagePages = inventory.images.map { it.page }.toSet().size
            Text(stringResource(R.string.batch_b_image_summary, inventory.images.size, imagePages))
            BatchBCheck(R.string.batch_b_hide_tiny, hideTiny, onHide)
            if (visible > 0) {
                TextButton(onClick = onSelect) {
                    val label = if (visible == selected) R.string.batch_b_unselect else R.string.batch_b_select
                    Text(stringResource(label))
                }
            }
        }
    }
}

@Composable
private fun ImageChoice(image: EmbeddedImage, selected: Boolean, toggle: (Boolean) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Surface(
        modifier = Modifier.fillMaxWidth().toggleable(selected, role = Role.Checkbox, onValueChange = toggle),
        color = if (selected) PaperloomTheme.colors.surfaceVariant else PaperloomTheme.colors.surface,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(PaperloomTheme.radii.md)
    ) {
        Column(Modifier.padding(spacing.sm)) {
            ImageChoicePreview(image.preview)
            Checkbox(selected, onCheckedChange = null)
            Text(stringResource(R.string.batch_b_image_dimensions, image.width, image.height))
            Text(stringResource(R.string.batch_b_image_page, image.page))
        }
    }
}

/** Decodes a small in-memory preview without blocking the UI thread. */
@Composable
private fun ImageChoicePreview(bytes: ByteArray?) {
    if (bytes == null) return
    val preview by produceState<ImageBitmap?>(null, bytes) {
        value = withContext(Dispatchers.Default) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }
    }
    preview?.let {
        Image(it, contentDescription = null, modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            contentScale = ContentScale.Fit)
    }
}

/** Previews grayscale conversion and optionally adds the existing Pro OCR layer. */
@Composable
internal fun GrayscaleScreen(
    ref: PdfDocumentRef,
    onBack: () -> Unit,
    hasOcr: Boolean,
    onUpgrade: () -> Unit,
    onStart: (ToolOptions.Grayscale) -> Unit,
    modifier: Modifier = Modifier,
    model: BatchBViewModel = hiltViewModel()
) {
    val file by produceState<FileEntry?>(null, ref) { value = model.file(ref) }
    var useOcr by rememberSaveable(ref.uri) { mutableStateOf(false) }
    var script by rememberSaveable(ref.uri) { mutableStateOf(OcrScript.Latin) }
    BatchScaffold(R.string.batch_b_grayscale, onBack, modifier) {
        PdfName(file)
        GrayscalePreview(ref)
        Text(stringResource(R.string.batch_b_grayscale_explanation))
        if (hasOcr) {
            BatchBCheck(R.string.batch_b_add_ocr, useOcr) { useOcr = it }
            if (useOcr) OcrChoice(script) { script = it }
        } else {
            TextButton(onClick = onUpgrade) { Text(stringResource(R.string.batch_b_ocr_pro)) }
        }
        PrimaryButton(
            text = stringResource(R.string.batch_b_convert_gray),
            onClick = { onStart(ToolOptions.Grayscale(script.takeIf { hasOcr && useOcr })) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GrayscalePreview(ref: PdfDocumentRef) {
    val spacing = PaperloomTheme.spacing
    val filter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) }
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
        for (gray in listOf(false, true)) {
            val label = stringResource(if (gray) R.string.batch_b_after else R.string.batch_b_before)
            Column(Modifier.weight(1f)) {
                Text(label)
                AsyncImage(
                    model = PdfThumbnailRequest(ref),
                    contentDescription = label,
                    modifier = Modifier.fillMaxWidth().aspectRatio(PREVIEW_RATIO),
                    colorFilter = filter.takeIf { gray },
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
private fun OcrChoice(script: OcrScript, choose: (OcrScript) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        for (choice in OcrScript.entries) {
            val label = if (choice == OcrScript.Latin) R.string.batch_b_latin else R.string.batch_b_hindi
            FilterChip(script == choice, { choose(choice) }, label = { Text(stringResource(label)) })
        }
    }
}

@Composable
private fun BatchBCheck(label: Int, checked: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked, onCheckedChange = null)
        Text(stringResource(label))
    }
}

private const val GRID_COLUMNS = 3
private const val TINY_EDGE = 100
private const val MAX_SELECTION = 4500
private const val PREVIEW_RATIO = 0.72f
