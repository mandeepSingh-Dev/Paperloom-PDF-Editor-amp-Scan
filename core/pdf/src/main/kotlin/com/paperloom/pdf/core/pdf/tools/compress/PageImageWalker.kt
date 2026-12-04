/**
 * Finds the images on a page (`core:pdf`, P9.1, Phase 9).
 *
 * Compress replaces image XObjects in the resource dictionaries they're named in. Images sit in a
 * page's `/Resources /XObject` or inside form XObjects (nested drawings, often used by scanners
 * and "print to PDF"), so the walk goes into forms too, each form once (forms can be shared by
 * many pages or even reference themselves). Inline images (`BI … EI` in the content stream) are
 * left alone: they're small by definition. Blocking: call on IO.
 */
package com.paperloom.pdf.core.pdf.tools.compress

import com.tom_roush.pdfbox.cos.COSBase
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.graphics.form.PDFormXObject
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import java.io.IOException
import java.util.Collections
import java.util.IdentityHashMap
import kotlin.math.max

/**
 * One image found on a page.
 *
 * @property resources the dictionary that names it (where a replacement goes).
 * @property name its name in [resources].
 * @property image the image.
 * @property pageLongSide the page's longer side in points (1/72 inch), for the dpi cap.
 */
internal class PageImage(
    val resources: PDResources,
    val name: COSName,
    val image: PDImageXObject,
    val pageLongSide: Float
)

/** Walks a page's resources. */
internal object PageImageWalker {

    /** Forms nested deeper than this are ignored (guards against malformed, endless nesting). */
    private const val MAX_DEPTH = 12

    /**
     * Calls [onImage] for every image XObject on [page] and [onForm] for every form XObject (once
     * each). An image used several times is reported each time (the caller de-duplicates by its
     * `COSStream`).
     */
    fun forEach(page: PDPage, onForm: (PDFormXObject) -> Unit = {}, onImage: (PageImage) -> Unit) {
        val resources = page.resources ?: return
        val box = page.mediaBox
        val seenForms: MutableSet<COSBase> = Collections.newSetFromMap(IdentityHashMap())
        walk(resources, max(box.width, box.height), seenForms, 0, onForm, onImage)
    }

    private fun walk(
        resources: PDResources,
        pageLongSide: Float,
        seenForms: MutableSet<COSBase>,
        depth: Int,
        onForm: (PDFormXObject) -> Unit,
        onImage: (PageImage) -> Unit
    ) {
        if (depth > MAX_DEPTH) return
        // Copy the names first: the caller may replace entries while we walk.
        for (name in resources.xObjectNames.toList()) {
            // A broken XObject is skipped, not fatal: compressing the rest is still worth it.
            val xObject = try {
                resources.getXObject(name)
            } catch (_: IOException) {
                null
            }
            when (xObject) {
                is PDImageXObject -> onImage(PageImage(resources, name, xObject, pageLongSide))

                is PDFormXObject -> if (seenForms.add(xObject.cosObject)) {
                    onForm(xObject)
                    xObject.resources?.let { walk(it, pageLongSide, seenForms, depth + 1, onForm, onImage) }
                }

                else -> Unit
            }
        }
    }
}
