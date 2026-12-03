/**
 * Rebuilds a loaded document's page tree from a [PagePlan] (`core:pdf`, P4.6).
 *
 * Works in place on the original `PDDocument` instead of copying pages into a new document, so
 * document-level data (metadata, outline, form, viewer preferences) survives. Steps:
 * 1. Make every inherited page attribute explicit (see [materialize]), because pages are about
 *    to leave their old parent nodes.
 * 2. Build the result list: the first use of an original page reuses its object; later uses
 *    (duplicates) and pages of other documents are shallow copies ([copyOf]).
 * 3. Replace the catalog's `/Pages` with a fresh flat tree holding the result.
 *
 * Known limits (fine for v1, revisit with Phase 8 corpus checks): outline entries and named
 * destinations that point at deleted pages keep those page objects in the file; `/PageLabels`
 * are not renumbered; form widgets are dropped from copied pages (a widget can belong to one
 * page only, and its field lives in the source document's form).
 */
package com.paperloom.pdf.core.pdf.pages

import com.paperloom.pdf.core.model.pages.PagePlan
import com.paperloom.pdf.core.model.pages.PageSource
import com.tom_roush.pdfbox.cos.COSArray
import com.tom_roush.pdfbox.cos.COSDictionary
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageTree
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle

/** Page-tree surgery. Blocking; call on IO inside `pdfCatching`. */
internal object PageTreeRebuilder {

    private const val FULL_TURN = 360

    /**
     * Replaces [document]'s pages with the planned ones.
     *
     * @param imports open documents for `PagePlan.imports`, same order; must stay open until
     *   [document] is saved, because copied pages still reference their objects.
     */
    fun rebuild(document: PDDocument, plan: PagePlan, imports: List<PDDocument>) {
        val originals = document.pages.toList()
        originals.forEach(::materialize)
        val used = BooleanArray(originals.size)
        val result = plan.pages.map { planned ->
            val page = when (val source = planned.source) {
                is PageSource.Original ->
                    if (used[source.pageIndex]) {
                        copyOf(originals[source.pageIndex])
                    } else {
                        used[source.pageIndex] = true
                        originals[source.pageIndex]
                    }

                is PageSource.Blank -> PDPage(PDRectangle(source.size.widthPt, source.size.heightPt))

                is PageSource.Imported ->
                    copyOf(imports[source.documentIndex].getPage(source.pageIndex).also(::materialize))
            }
            page.rotation = (page.rotation + planned.rotationDelta) % FULL_TURN
            page
        }
        val root = COSDictionary().apply {
            setItem(COSName.TYPE, COSName.PAGES)
            setItem(COSName.KIDS, COSArray())
            setInt(COSName.COUNT, 0)
        }
        document.documentCatalog.cosObject.setItem(COSName.PAGES, root)
        val tree = PDPageTree(root)
        // add() sets each page's /Parent to the new root and increments /Count.
        result.forEach(tree::add)
    }

    /**
     * Copies inherited attributes (ISO 32000 §7.7.3.4: MediaBox, CropBox, Rotate, Resources may
     * sit on an ancestor `/Pages` node) onto the page itself. PdfBox's getters already resolve
     * inheritance, so writing each value back makes it explicit. Also used by the page tools'
     * subset writer (`tools/PageSubsetWriter`, session 8A).
     */
    fun materialize(page: PDPage) {
        val dict = page.cosObject
        if (!dict.containsKey(COSName.MEDIA_BOX)) page.mediaBox = page.mediaBox
        if (!dict.containsKey(COSName.CROP_BOX) && page.cropBox != page.mediaBox) page.cropBox = page.cropBox
        if (!dict.containsKey(COSName.ROTATE)) page.rotation = page.rotation
        if (!dict.containsKey(COSName.RESOURCES)) page.resources?.let { page.resources = it }
    }

    /**
     * A new page object sharing content streams and resources with [page] (they are immutable
     * here, so sharing is safe and keeps the file small). Annotations are copied one level deep so
     * each page owns its own; widgets are dropped (see file header). Also used by the page tools'
     * subset writer (`tools/PageSubsetWriter`, session 8A).
     */
    fun copyOf(page: PDPage): PDPage {
        val dict = COSDictionary(page.cosObject)
        dict.removeItem(COSName.PARENT)
        (page.cosObject.getDictionaryObject(COSName.ANNOTS) as? COSArray)?.let { annots ->
            val copies = COSArray()
            // getObject resolves indirect references; List(...) avoids iterating a range (detekt).
            List(annots.size()) { annots.getObject(it) }
                .filterIsInstance<COSDictionary>()
                .filter { it.getCOSName(COSName.SUBTYPE) != COSName.WIDGET }
                .forEach { copies.add(COSDictionary(it).apply { setItem(COSName.P, dict) }) }
            dict.setItem(COSName.ANNOTS, copies)
        }
        return PDPage(dict)
    }
}
