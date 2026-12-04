/**
 * A picture drawn with its page edits (`core:ui`, component, Phase 10; canvas `ImagesToPdf`,
 * `Scan`).
 *
 * Shows a photo or scanned page the way it will look in the created PDF: the user's quarter turns,
 * the crop (only the kept part, filling the view's shape) and the scan filter's colour matrix
 * (`ScanFilter.colorMatrix`, the same numbers `core:pdf` applies). Used by Images to PDF's grid
 * tiles (through [NumberedImageTile]), Scan review's big page, thumbnails and filter previews, and
 * the crop editor, so it lives in the kit (ADR-009 "reuse first"). Features have no Coil
 * dependency; this is their way to draw a picture URI.
 *
 * How it lays out: the picture loads through Coil at a bounded size ([maxPixels], so a 48 MP photo
 * never decodes in full for a thumbnail); once its size is known, the view takes the shape of the
 * shown (turned, cropped) picture, fitted inside the incoming constraints, and places the whole
 * turned picture so only the crop is inside its clipped bounds. Until then it fills the
 * constraints with a shimmer. Coil applies the photo's EXIF orientation itself, like `core:pdf`.
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.paperloom.pdf.core.model.tool.CropRect
import com.paperloom.pdf.core.model.tool.ScanFilter
import com.paperloom.pdf.core.ui.motion.shimmer
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlin.math.min
import kotlin.math.roundToInt

/** Load sizes for [PhotoView]. */
object PhotoViewDefaults {
    /** Big previews (Scan review's page, the crop editor). */
    const val PREVIEW_PIXELS = 1600

    /** Grid tiles and thumbnails. */
    const val THUMBNAIL_PIXELS = 480
}

/**
 * Picture with edits.
 *
 * @param model the picture's URI string (`content://`, `file://`), or null for the placeholder only.
 * @param contentDescription what TalkBack says, or null when a parent describes it.
 * @param modifier size limits and position; the view picks its own shape inside them.
 * @param rotation clockwise quarter turns on top of the photo's own orientation: 0, 90, 180, 270.
 * @param crop the part to show, in fractions of the turned picture; null shows all of it.
 * @param filter colour treatment (Scan review).
 * @param maxPixels longest side the picture is loaded at ([PhotoViewDefaults]).
 */
@Composable
fun PhotoView(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    rotation: Int = 0,
    crop: CropRect? = null,
    filter: ScanFilter = ScanFilter.Original,
    maxPixels: Int = PhotoViewDefaults.PREVIEW_PIXELS
) {
    val context = LocalContext.current
    // The loaded picture's size (upright, before our turn); null until Coil reports it.
    var intrinsic by remember(model) { mutableStateOf<Size?>(null) }
    val request = remember(model, maxPixels) {
        model?.let { ImageRequest.Builder(context).data(it).size(maxPixels).build() }
    }
    val colorFilter = remember(filter) { filter.colorMatrix()?.let { ColorFilter.colorMatrix(ColorMatrix(it)) } }
    val known = intrinsic
    val describe = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Layout(
        content = {
            if (request != null) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    onSuccess = { state ->
                        val size = state.painter.intrinsicSize
                        if (size.width > 0f && size.height > 0f) intrinsic = size
                    },
                    // Hidden until the size is known, so it never flashes stretched.
                    modifier = Modifier
                        .alpha(if (known == null) 0f else 1f)
                        .graphicsLayer { rotationZ = rotation.toFloat() }
                )
            }
        },
        modifier = modifier
            .then(describe)
            .clipToBounds()
            .shimmer(visible = known == null)
            .background(PaperloomTheme.colors.pagePaper.copy(alpha = if (known == null) 1f else 0f))
    ) { measurables, constraints ->
        val image = measurables.firstOrNull()
        if (known == null) {
            // Not loaded yet: fill what we're given (or a square of the smaller side when unbounded).
            val w = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
            val h = if (constraints.hasBoundedHeight) constraints.maxHeight else w
            val placeable = image?.measure(Constraints.fixed(w.coerceAtLeast(1), h.coerceAtLeast(1)))
            return@Layout layout(w, h) { placeable?.place(0, 0) }
        }
        val geometry = PhotoGeometry.of(known, rotation, crop ?: CropRect.Full, constraints)
        val placeable = image?.measure(Constraints.fixed(geometry.imageWidth, geometry.imageHeight))
        layout(geometry.boxWidth, geometry.boxHeight) {
            placeable?.place(geometry.imageX, geometry.imageY)
        }
    }
}

/**
 * The maths of [PhotoView]'s layout, in pixels.
 *
 * @property boxWidth the view's width (the crop's shape, fitted into the constraints).
 * @property boxHeight the view's height.
 * @property imageWidth width the picture is measured at **before** its turn.
 * @property imageHeight height before its turn.
 * @property imageX where the unturned picture is placed so that, turned about its centre, the crop
 *   lands inside the box.
 * @property imageY vertical placement, same idea.
 */
internal data class PhotoGeometry(
    val boxWidth: Int,
    val boxHeight: Int,
    val imageWidth: Int,
    val imageHeight: Int,
    val imageX: Int,
    val imageY: Int
) {
    /** Builds the geometry. */
    companion object {
        /**
         * @param size the loaded picture's size, upright.
         * @param rotation clockwise quarter turns.
         * @param crop the kept part of the turned picture.
         * @param constraints the incoming limits; an unbounded height follows the width.
         */
        fun of(size: Size, rotation: Int, crop: CropRect, constraints: Constraints): PhotoGeometry {
            val sideways = (rotation / QUARTER) % 2 != 0
            val shownW = if (sideways) size.height else size.width
            val shownH = if (sideways) size.width else size.height
            // Aspect of what's visible: the crop of the turned picture.
            val aspect = (shownW * crop.width) / (shownH * crop.height)
            val maxW = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else shownW * crop.width
            val maxH = if (constraints.hasBoundedHeight) constraints.maxHeight.toFloat() else maxW / aspect
            val scale = min(maxW / aspect, maxH)
            val boxH = scale.coerceAtLeast(1f)
            val boxW = (boxH * aspect).coerceAtLeast(1f)
            // The whole turned picture at this zoom, and where its top-left sits (negative = clipped).
            val fullW = boxW / crop.width
            val fullH = boxH / crop.height
            val left = -crop.left * fullW
            val top = -crop.top * fullH
            // The composable is laid out unturned; graphicsLayer turns it about its centre.
            val imageW = if (sideways) fullH else fullW
            val imageH = if (sideways) fullW else fullH
            val centreX = left + fullW / 2
            val centreY = top + fullH / 2
            return PhotoGeometry(
                boxWidth = boxW.roundToInt(),
                boxHeight = boxH.roundToInt(),
                imageWidth = imageW.roundToInt().coerceAtLeast(1),
                imageHeight = imageH.roundToInt().coerceAtLeast(1),
                imageX = (centreX - imageW / 2).roundToInt(),
                imageY = (centreY - imageH / 2).roundToInt()
            )
        }

        private const val QUARTER = 90
    }
}

@PreviewLightDark
@Composable
private fun PhotoViewPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.surface) {
            Box(modifier = Modifier.size(PaperloomTheme.sizes.imageTileHeight)) {
                PhotoView(model = null, contentDescription = null)
            }
        }
    }
}
