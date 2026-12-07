/** Reads drawn image placements without rasterizing PDF pages. */
package com.paperloom.pdf.core.pdf.tools.batchb

import android.graphics.Path
import android.graphics.PointF
import com.paperloom.pdf.core.domain.tool.EmbeddedImage
import com.tom_roush.pdfbox.contentstream.PDFGraphicsStreamEngine
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImage
import java.io.IOException
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.ensureActive

/** Visits actual image draw operations, including images inside forms and inline images. */
internal class PageImages(
    page: PDPage,
    private val context: CoroutineContext,
    private val accept: (PDImage) -> Unit
) : PDFGraphicsStreamEngine(page) {
    private var cursor: PointF? = null
    private var first: PointF? = null

    override fun drawImage(image: PDImage) {
        context.ensureActive()
        if (!image.isStencil && image.width > 0 && image.height > 0) accept(image)
    }

    override fun appendRectangle(a: PointF, b: PointF, c: PointF, d: PointF) {
        first = a
        cursor = a
    }

    override fun getCurrentPoint(): PointF? = cursor
    override fun clip(rule: Path.FillType) = Unit

    override fun moveTo(x: Float, y: Float) {
        first = PointF(x, y)
        cursor = first
    }

    override fun lineTo(x: Float, y: Float) {
        cursor = PointF(x, y)
    }

    override fun curveTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        cursor = PointF(x3, y3)
    }

    override fun closePath() {
        cursor = first
    }

    override fun endPath() {
        cursor = null
        first = null
    }

    override fun strokePath() = endPath()
    override fun fillPath(rule: Path.FillType) = endPath()
    override fun fillAndStrokePath(rule: Path.FillType) = endPath()
    override fun shadingFill(name: COSName) = Unit
}

/** Consistent occurrence ids across the inspection and extraction runs. */
internal class ImageCounter {
    /** Total encountered images. */
    var total: Int = 0
        private set

    /** Describes a drawn image, bounding the inventory and result size. */
    fun next(image: PDImage, page: Int): EmbeddedImage {
        if (total >= MAX_IMAGES) throw IOException("Too many image placements")
        return EmbeddedImage(++total, page, image.width, image.height)
    }
}

/** Maximum selectable image count stored by the configuration and worker. */
internal const val MAX_IMAGES = 2000
