/**
 * Size of a picture placed on a page (`core:model`, P11.4 image annotations).
 *
 * Returned by `core:domain` `AnnotationContentRepository.pictureSize` (read in `core:pdf` on IO,
 * pixels never decoded) so the Annotate screen can give a new image annotation the picture's own
 * shape instead of stretching it. Pure value; holds no URI (ADR-007).
 */
package com.paperloom.pdf.core.model.annotation

/**
 * A picture's size as it is shown, after its EXIF rotation (a portrait phone photo stored
 * sideways is reported portrait).
 *
 * @property width width in pixels; positive.
 * @property height height in pixels; positive.
 */
data class PictureSize(val width: Int, val height: Int) {

    /** Width divided by height; > 1 for landscape pictures. */
    val aspectRatio: Float get() = width.toFloat() / height.toFloat()
}
