/** Draws a link rectangle over the same page preview used by the PDF renderer. */
package com.paperloom.pdf.batch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.LinkKind
import com.paperloom.pdf.core.model.tool.LinkLook
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Selects a page, an upright area and a validated link type before creating a new PDF. */
@Composable
internal fun AddLinkScreen(
    ref: PdfDocumentRef,
    onBack: () -> Unit,
    onStart: (ToolOptions.AddLink) -> Unit,
    modifier: Modifier = Modifier,
    model: BatchCViewModel = hiltViewModel()
) {
    val summary by produceState<AppResult<PdfDocumentInfo>?>(null, ref) { value = model.inspect(ref) }
    val total = summary?.getOrNull()?.pageCount ?: 0
    var page by rememberSaveable(ref.uri) { mutableStateOf(1) }
    var kind by rememberSaveable(ref.uri) { mutableStateOf(LinkKind.Web) }
    var look by rememberSaveable(ref.uri) { mutableStateOf(LinkLook.Invisible) }
    var target by remember(ref) { mutableStateOf("") }
    var area by remember(ref, page) { mutableStateOf<CropRect?>(null) }
    BatchScaffold(R.string.batch_c_add_link, onBack, modifier) {
        val error = (summary as? AppResult.Failure)?.error
        if (error != null) BatchBError(error)
        if (total > 0) {
            LinkPages(page, total, { page-- }, { page++ })
            Text(stringResource(R.string.batch_c_drag_area))
            LinkPagePreview(ref, page, area) { area = it }
        }
        LinkChoices(kind, { choice ->
            if (choice != kind) target = ""
            kind = choice
        }, look, { look = it })
        val targetLabel = when (kind) {
            LinkKind.Web -> R.string.batch_c_url
            LinkKind.Email -> R.string.batch_c_email_target
            LinkKind.Page -> R.string.batch_c_page_target
        }
        BatchCField(targetLabel, target, { target = it.take(MAX_TARGET) }, numeric = kind == LinkKind.Page)
        PrimaryButton(
            stringResource(R.string.batch_c_add_link),
            { area?.let { onStart(ToolOptions.AddLink(page, it, kind, look, model.stage(target))) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = area != null && target.isNotBlank() && page in 1..total
        )
    }
}

@Composable
private fun LinkPages(page: Int, total: Int, previous: () -> Unit, next: () -> Unit) {
    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        TextButton(onClick = previous, enabled = page > 1) { Text(stringResource(R.string.vault_preview_previous)) }
        Text(stringResource(R.string.vault_preview_page, page, total))
        TextButton(onClick = next, enabled = page < total) { Text(stringResource(R.string.vault_preview_next)) }
    }
}

@Composable
private fun LinkChoices(kind: LinkKind, choose: (LinkKind) -> Unit, look: LinkLook, style: (LinkLook) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Text(stringResource(R.string.batch_c_link_type))
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        for ((type, label) in LINK_KINDS) {
            FilterChip(kind == type, { choose(type) }, label = { Text(stringResource(label)) })
        }
    }
    Text(stringResource(R.string.batch_c_link_look))
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        for ((appearance, label) in LINK_LOOKS) {
            FilterChip(look == appearance, { style(appearance) }, label = { Text(stringResource(label)) })
        }
    }
}

@Composable
private fun LinkPagePreview(ref: PdfDocumentRef, page: Int, area: CropRect?, change: (CropRect?) -> Unit) {
    var ratio by remember(ref, page) { mutableStateOf<Float?>(null) }
    var dragStart by remember(ref, page) { mutableStateOf(Offset.Zero) }
    var active by remember(ref, page) { mutableStateOf<CropRect?>(null) }
    val aspect = ratio ?: DEFAULT_PAGE_RATIO
    val request = remember(ref, page) { PdfPageRequest(ref, page - 1, PREVIEW_WIDTH) }
    Box(Modifier.fillMaxWidth().aspectRatio(aspect)) {
        AsyncImage(
            model = request,
            contentDescription = stringResource(R.string.batch_c_link_preview),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            onSuccess = { state ->
                val image = state.painter.intrinsicSize
                if (image.width > 0f && image.height > 0f) ratio = image.width / image.height
            }
        )
        if (ratio != null) {
            LinkOverlay(
                page = page,
                selected = active ?: area,
                onStart = { dragStart = it },
                onMove = { active = crop(dragStart, it) },
                onEnd = {
                    change(active?.takeIf { it.width > MIN_LINK && it.height > MIN_LINK })
                    active = null
                },
                onCancel = { active = null }
            )
        }
    }
}

@Composable
private fun LinkOverlay(
    page: Int,
    selected: CropRect?,
    onStart: (Offset) -> Unit,
    onMove: (Offset) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = PaperloomTheme.colors
    val space = PaperloomTheme.spacing
    Canvas(
        Modifier.fillMaxSize().pointerInput(page) {
            fun fraction(coordinate: Offset): Offset = Offset(
                (coordinate.x / size.width).coerceIn(0f, 1f),
                (coordinate.y / size.height).coerceIn(0f, 1f)
            )
            detectDragGestures(
                onDragStart = { onStart(fraction(it)) },
                onDragEnd = onEnd,
                onDragCancel = onCancel,
                onDrag = { event, _ ->
                    event.consume()
                    onMove(fraction(event.position))
                }
            )
        }
    ) {
        selected?.let {
            val topLeft = Offset(it.left * size.width, it.top * size.height)
            val size = Size(it.width * size.width, it.height * size.height)
            drawRect(colors.surface.copy(alpha = AREA_OPACITY), topLeft, size)
            drawRect(colors.success, topLeft, size, style = Stroke(space.xxs.toPx()))
        }
    }
}

private fun crop(a: Offset, b: Offset): CropRect =
    CropRect(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))

private val LINK_KINDS = listOf(
    LinkKind.Web to R.string.batch_c_website,
    LinkKind.Page to R.string.batch_c_page,
    LinkKind.Email to R.string.batch_c_email
)
private val LINK_LOOKS = listOf(
    LinkLook.Invisible to R.string.batch_c_invisible,
    LinkLook.Underline to R.string.batch_c_underline,
    LinkLook.Box to R.string.batch_c_box
)
private const val DEFAULT_PAGE_RATIO = 0.707f
private const val PREVIEW_WIDTH = 1024
private const val MAX_TARGET = 2048
private const val MIN_LINK = 0.004f
private const val AREA_OPACITY = 0.22f
