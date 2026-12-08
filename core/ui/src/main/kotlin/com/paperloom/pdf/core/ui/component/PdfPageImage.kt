/**
 * One full PDF page in a reader (`core:ui`, component, P6.1; canvas `Viewer`).
 *
 * A white sheet with a soft shadow, sized from the page's aspect ratio before anything renders
 * (so lists don't jump), shimmering until the page image arrives. Images load through Coil from a
 * small model value (the viewer passes `PdfPageRequest`, never bitmaps, CLAUDE.md); the app's
 * fetcher renders it. An optional sharper [detailModel] is drawn on top while zoomed in, with the
 * normal image staying visible underneath until the sharper one is ready.
 *
 * If the page fails to render (out of memory, a damaged page; P6.6) the shimmer stops and the sheet
 * says "Couldn't show this page · Tap to try again"; a tap starts a fresh request. The rest of
 * the document keeps working, so one bad page never turns into a full-screen error.
 *
 * Also [PrefetchImages], which warms the image loader for pages just outside the screen (the
 * viewer renders visible pages ± 2, P6.1).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.shimmer
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * A rendered PDF page.
 *
 * @param model image model of the page at normal size (e.g. `PdfPageRequest`), or null to show
 *   only the shimmering blank sheet.
 * @param aspectRatio page width ÷ height, known before rendering.
 * @param contentDescription what a screen reader says, e.g. "Page 3 of 12".
 * @param modifier width and position (the height follows [aspectRatio]).
 * @param colorFilter optional reader treatment applied only to PDF pixels.
 * @param paperColor optional reader colour for the blank page.
 * @param detailModel sharper version drawn over [model] while zoomed in; null for none.
 */
@Composable
fun PdfPageImage(
    model: Any?,
    aspectRatio: Float,
    contentDescription: String,
    modifier: Modifier = Modifier,
    detailModel: Any? = null,
    colorFilter: ColorFilter? = null,
    paperColor: Color? = null
) {
    val colors = PaperloomTheme.colors
    val shape = RoundedCornerShape(PaperloomTheme.radii.sm / 2)
    // Whether the normal image has arrived or failed; reset when the page changes.
    var loaded by remember(model) { mutableStateOf(false) }
    var failed by remember(model) { mutableStateOf(false) }
    // Bumped by "tap to try again": a new key recreates the AsyncImage, which sends a new request
    // (Coil never caches failures, so the retry really renders again).
    var attempt by remember(model) { mutableIntStateOf(0) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio.coerceIn(PageImage.MIN_ASPECT, PageImage.MAX_ASPECT))
            .shadow(PaperloomTheme.elevation.raised, shape)
            .clip(shape)
            .background(paperColor ?: colors.pagePaper)
            .shimmer(visible = !loaded && !failed)
            .semantics { this.contentDescription = contentDescription }
            .then(
                if (loaded && !failed) {
                    Modifier.semantics { testTagsAsResourceId = true }.testTag(PageImage.RENDERED_TAG)
                } else {
                    Modifier
                }
            )
    ) {
        if (model != null) {
            key(attempt) {
                AsyncImage(
                    model = model,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    onSuccess = { loaded = true },
                    onError = { failed = true }
                )
            }
        }
        if (failed) {
            PageFailed(
                onRetry = {
                    failed = false
                    attempt++
                }
            )
        }
        if (detailModel != null) {
            AsyncImage(
                model = detailModel,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds,
                colorFilter = colorFilter
            )
        }
    }
}

/** Message over a page that failed to render; the whole sheet is the retry button. */
@Composable
private fun PageFailed(onRetry: () -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val retryLabel = stringResource(R.string.page_image_retry)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .debouncedClickable(onClickLabel = retryLabel, role = Role.Button, onClick = onRetry)
            .padding(spacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_error_outline),
            contentDescription = null,
            modifier = Modifier.size(PaperloomTheme.sizes.icon),
            tint = colors.contentMuted
        )
        Text(
            text = stringResource(R.string.page_image_failed),
            style = PaperloomTheme.typography.titleSmall,
            color = colors.content,
            textAlign = TextAlign.Center
        )
        Text(
            text = retryLabel,
            style = PaperloomTheme.typography.bodySmall,
            color = colors.contentMuted,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Starts loading [models] into the image loader's caches without showing them, so pages just
 * off screen are ready when scrolled in. Re-runs when the list changes; loads already cached
 * finish at once. Nothing is drawn.
 *
 * @param models image models (e.g. `PdfPageRequest`s); an empty list does nothing.
 */
@Composable
fun PrefetchImages(models: List<Any>) {
    val context = LocalContext.current
    LaunchedEffect(models) {
        val loader = SingletonImageLoader.get(context)
        models.forEach { model -> loader.enqueue(ImageRequest.Builder(context).data(model).build()) }
    }
}

@PreviewLightDark
@Composable
private fun PdfPageImagePreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surfaceVariant) {
            Column(
                modifier = Modifier.padding(PaperloomTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
            ) {
                PdfPageImage(model = null, aspectRatio = PageImage.A4_ASPECT, contentDescription = "Page 1 of 2")
                PdfPageImage(model = null, aspectRatio = 1f / PageImage.A4_ASPECT, contentDescription = "Page 2 of 2")
            }
        }
    }
}

/** Proportions used by [PdfPageImage]. */
private object PageImage {
    /** UI Automator marker for a successfully loaded page image. */
    const val RENDERED_TAG = "paperloom_rendered_pdf_page"

    /** Page shapes outside this range (slivers, receipts) are clamped so the list stays usable. */
    const val MIN_ASPECT = 0.125f
    const val MAX_ASPECT = 8f

    /** A4 portrait width ÷ height, for the preview. */
    const val A4_ASPECT = 0.707f
}
