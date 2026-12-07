/**
 * Moves editable annotation hit areas and geometry with the resized vector content.
 */
package com.paperloom.pdf.core.pdf.tools.sizing

import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSFloat
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.cos.COSNumber
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import com.tom_roush.pdfbox.util.Matrix

/**
 * Positive independent scales plus translation in unrotated PDF coordinates.
 *
 * @property sx horizontal scale.
 * @property sy vertical scale.
 * @property dx horizontal offset.
 * @property dy vertical offset.
 */
internal data class PageResizeTransform(val sx: Float, val sy: Float, val dx: Float, val dy: Float) {
    /** Returns the PDF transformation matrix. */
    fun matrix(): Matrix = Matrix(sx, 0f, 0f, sy, dx, dy)

    /** Transforms the horizontal coordinate [value]. */
    fun x(value: Float): Float = value * sx + dx

    /** Transforms the vertical coordinate [value]. */
    fun y(value: Float): Float = value * sy + dy
}

/** Moves the [annotation]'s rectangle and common point arrays with [transform]. */
internal fun transformAnnotation(annotation: PDAnnotation, transform: PageResizeTransform) {
    annotation.rectangle?.let { rect ->
        annotation.rectangle = PDRectangle(
            transform.x(rect.lowerLeftX),
            transform.y(rect.lowerLeftY),
            rect.width * transform.sx,
            rect.height * transform.sy
        )
    }
    val dictionary = annotation.cosObject
    COORDINATE_ENTRIES.forEach { key ->
        val coordinates = dictionary.getDictionaryObject(COSName.getPDFName(key)) as? COSArray
        coordinates?.let { it.transformPoints(transform) }
    }
    val ink = dictionary.getDictionaryObject(COSName.getPDFName("InkList")) as? COSArray ?: return
    for (index in 0 until ink.size()) {
        (ink.getObject(index) as? COSArray)?.transformPoints(transform)
    }
}

/** Applies [transform] to complete numeric x/y pairs, leaving malformed pairs as found. */
private fun COSArray.transformPoints(transform: PageResizeTransform) {
    for (index in 0 until size() - 1 step 2) {
        val x = getObject(index) as? COSNumber ?: continue
        val y = getObject(index + 1) as? COSNumber ?: continue
        set(index, COSFloat(transform.x(x.floatValue())))
        set(index + 1, COSFloat(transform.y(y.floatValue())))
    }
}

/** Absolute coordinates for text markup/links, polygons, lines and callouts. */
private val COORDINATE_ENTRIES = listOf("QuadPoints", "Vertices", "L", "CL")
