/**
 * PdfBox implementation of [AnnotationWriterRepository] (`core:pdf`, P11.5 annotation writer).
 *
 * Bound by Hilt in `di/PdfModule`. One save:
 * 1. Load the original with file-backed scratch memory in a temp job (`PdfMemory.heavy`, plan §9.9), check its
 *    structure, that it allows changing annotations, and that every annotation's page still exists.
 * 2. Per page, read its crop box and `/Rotate` the same way Annotate did (`PDPage.toGeometry`, P11.3) and, for each
 *    annotation in drawing order, build the PDF dictionary (`AnnotationDictionaries.kt`) and an appearance stream
 *    (`AnnotationAppearances.kt`). The stream is drawn in page space with `/BBox` = the annotation's page-space box
 *    and `/Matrix` = page → PDF ([pageToPdfTransform]), so `/Rect` is that box mapped to PDF space and viewers draw
 *    it exactly where it was on screen, also on rotated and cropped pages, with no per-rotation drawing code.
 * 3. Pictures are decoded from their URIs now (`PictureLoader`, at most [MAX_PICTURE_PX] on the long side) and
 *    embedded as JPEG, so the saved file never needs the photo picker's temporary permission again. A picture that
 *    can't be read any more is skipped and counted. P12.2: a picture marked `transparent` (a signature PNG) is
 *    embedded losslessly with its alpha instead (`TransparentPicture.kt`), so the page shows through around the ink.
 * 4. Either add the annotations to the page's `/Annots` (after the file's own ones), or, when flattening, draw each
 *    appearance into the page content (wrapped so the page's own graphics state can't leak into it).
 * 5. Protect again if the original was encrypted (same rule as `PdfBoxPageOpsRepository`) and save to the output.
 * P11.6: with a session tag, annotations an earlier save of the same session wrote are removed first, so saving
 * again (overwrite) replaces them instead of adding them twice.
 *
 * Runs on the IO dispatcher; nothing throws except cancellation, which is checked between annotations. File names,
 * URIs, text and passwords are never logged (ADR-007): failures log the catalogue code and exception type only.
 */
package com.paperloom.pdf.core.pdf.annotation.write

import android.net.Uri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.annotation.AnnotationWriteRequest
import com.paperloom.pdf.core.domain.annotation.AnnotationWriteResult
import com.paperloom.pdf.core.domain.annotation.AnnotationWriterRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.model.annotation.Annotation
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.geometry.PageGeometry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImagePage
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.annotation.toGeometry
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.paperloom.pdf.core.pdf.source.DocumentSourceResolver
import com.paperloom.pdf.core.pdf.tools.create.PictureLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotation
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceDictionary
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAppearanceStream
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Writes Annotate's annotations into a copy of the PDF with PdfBox. */
internal class PdfBoxAnnotationWriterRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val pictures: PictureLoader,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
    private val sources: DocumentSourceResolver
) : AnnotationWriterRepository {

    override suspend fun write(
        request: AnnotationWriteRequest,
        output: File
    ): AppResult<AnnotationWriteResult> = withContext(dispatchers.io) {
        val job = when (val created = tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return@withContext created
        }
        val result = try {
            pdfCatching(passwordSupplied = !request.password.isNullOrEmpty()) {
                writeDocument(request, output, job)
            }.flatten()
        } finally {
            // Runs even when the save is cancelled, so scratch files never outlive it.
            withContext(NonCancellable) { tempFiles.endJob(job) }
        }
        when (result) {
            is AppResult.Failure -> {
                val type = result.error.cause?.javaClass?.simpleName
                logger.w(TAG) { "write failed: ${result.error.code} ($type)" }
            }
            // Counts only (ADR-007).
            is AppResult.Success -> logger.i(TAG) {
                "wrote ${result.value.written} annotations, skipped ${result.value.skippedPictures} pictures"
            }
        }
        result
    }

    /** Loads, checks, writes every page and saves. Blocking apart from cancellation checks. */
    private suspend fun writeDocument(
        request: AnnotationWriteRequest,
        output: File,
        job: TempJob
    ): AppResult<AnnotationWriteResult> {
        loader.headerError(request.document)?.let { return AppResult.Failure(it) }
        return loader.load(request.document, request.password, PdfMemory.heavy(job.directory)).use { pdf ->
            val error = precheck(pdf, request.annotations)
            if (error != null) {
                AppResult.Failure(error)
            } else {
                // P11.6: what an earlier save of this session wrote is replaced, not doubled.
                request.sessionTag?.let { removeEarlierSave(pdf, annotationNamePrefix(it)) }
                // The fonts must stay open until the save: subsets are built while saving.
                AnnotationFonts(pdf).use { fonts ->
                    val counts = WriteCounts()
                    for ((pageIndex, onPage) in request.annotations.groupBy { it.pageIndex }) {
                        writePage(PageJob(pdf, pdf.getPage(pageIndex), request, fonts), onPage, counts)
                    }
                    if (pdf.isEncrypted) reprotect(pdf, request.password)
                    pdf.save(output)
                    val ref = PdfDocumentRef(Uri.fromFile(output).toString())
                    AppResult.Success(AnnotationWriteResult(ref, counts.written, counts.skippedPictures))
                }
            }
        }
    }

    /** Structure, permission and page checks before any change. */
    private fun precheck(pdf: PDDocument, annotations: List<Annotation>): AppError? = loader.structureError(pdf)
        ?: when {
            pdf.isEncrypted && !pdf.currentAccessPermission.canModifyAnnotations() -> AppError.UnsupportedRestricted()

            // The file changed on disk since Annotate read it.
            annotations.any { it.pageIndex !in 0 until pdf.numberOfPages } -> AppError.ToolFailed()

            else -> null
        }

    /**
     * Writes [annotations] (all on [page]'s page, in drawing order) as annotations or into the page content.
     *
     * @param counts updated with what was written and skipped.
     */
    private suspend fun writePage(page: PageJob, annotations: List<Annotation>, counts: WriteCounts) {
        val geometry = page.page.toGeometry()
        val built = ArrayList<Pair<PDAnnotation, PDAppearanceStream>>(annotations.size)
        for (annotation in annotations) {
            currentCoroutineContext().ensureActive()
            val image = (annotation as? Annotation.Image)?.let { picture ->
                // P12.2: signatures keep their transparency; photos go in as JPEG (see the file header).
                val embedded = if (picture.transparent) {
                    embedTransparentPicture(page.pdf, sources, picture.uri, MAX_PICTURE_PX)
                } else {
                    embedPicture(page.pdf, picture.uri)
                }
                embedded ?: run {
                    counts.skippedPictures++
                    null
                }
            }
            if (annotation !is Annotation.Image || image != null) {
                built += build(page, annotation, geometry, image)
            }
        }
        if (page.request.flatten) {
            flattenInto(page, built.map { it.second })
        } else {
            attach(page.page, built.map { it.first })
        }
        counts.written += built.size
    }

    /** One annotation's dictionary with its `/Rect` and appearance. */
    private fun build(
        target: PageJob,
        annotation: Annotation,
        geometry: PageGeometry,
        image: PDImageXObject?
    ): Pair<PDAnnotation, PDAppearanceStream> {
        val label = (annotation as? Annotation.Stamp)?.let {
            it.label ?: target.request.stampLabels[it.kind] ?: it.kind.name
        }
        val box = appearanceBounds(annotation)
        val form = PDAppearanceStream(target.pdf).apply {
            // BBox in page space; the matrix maps it onto /Rect exactly (see the file header).
            bBox = PDRectangle(box.left, box.top, box.width, box.height)
            setMatrix(geometry.pageToPdfTransform())
            resources = PDResources()
        }
        PDPageContentStream(target.pdf, form).use { stream ->
            when (annotation) {
                is Annotation.Ink -> stream.drawInk(annotation)
                is Annotation.Shape -> stream.drawShape(annotation)
                is Annotation.TextMarkup -> stream.drawMarkup(annotation)
                is Annotation.FreeText -> stream.drawFreeText(annotation, target.fonts)
                is Annotation.StickyNote -> stream.drawNote(annotation)
                is Annotation.Stamp -> stream.drawStamp(annotation, label.orEmpty(), target.fonts)
                is Annotation.Image -> image?.let { stream.drawPicture(annotation, it) }
            }
        }
        val rect = geometry.toPdf(box)
        val namePrefix = annotationNamePrefix(target.request.sessionTag)
        val pdfAnnotation = newPdfAnnotation(annotation, geometry, label.orEmpty(), namePrefix).apply {
            rectangle = PDRectangle(rect.left, rect.bottom, rect.width, rect.height)
            appearance = PDAppearanceDictionary().apply { setNormalAppearance(form) }
            setPage(target.page)
        }
        return pdfAnnotation to form
    }

    /**
     * Removes, on every page, the annotations an earlier save of the same Annotate session wrote (their `/NM` starts
     * with [namePrefix]); the file's other annotations stay (P11.6).
     */
    private fun removeEarlierSave(pdf: PDDocument, namePrefix: String) {
        for (page in pdf.pages) {
            val existing = page.annotations
            val kept = existing.filterNot { it.annotationName?.startsWith(namePrefix) == true }
            if (kept.size != existing.size) page.annotations = kept
        }
    }

    /** Adds [annotations] after the page's existing ones. */
    private fun attach(page: PDPage, annotations: List<PDAnnotation>) {
        if (annotations.isEmpty()) return
        page.annotations = page.annotations + annotations
    }

    /**
     * Draws each appearance into the page content (flatten). Appending with `resetContext` wraps the existing
     * content in save / restore, so its transforms can't move the drawings; each form's own `/Matrix` already maps
     * page space to PDF space.
     */
    private fun flattenInto(target: PageJob, appearances: List<PDAppearanceStream>) {
        if (appearances.isEmpty()) return
        PDPageContentStream(target.pdf, target.page, PDPageContentStream.AppendMode.APPEND, true, true).use { stream ->
            for (appearance in appearances) {
                stream.saveGraphicsState()
                stream.drawForm(appearance)
                stream.restoreGraphicsState()
            }
        }
    }

    /**
     * The picture at [uri] decoded upright (EXIF applied) and embedded as JPEG, or null when it can't be read any
     * more (gone, or the photo picker's permission ended). Transparent areas become white (`PictureLoader`).
     */
    private fun embedPicture(pdf: PDDocument, uri: String): PDImageXObject? {
        val bitmap = try {
            pictures.load(ImagePage(uri), MAX_PICTURE_PX)
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        } ?: return null
        return try {
            JPEGFactory.createFromImage(pdf, bitmap, JPEG_QUALITY)
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * PdfBox can't save a loaded encrypted document without a protection policy, so protection is applied again,
     * like `PdfBoxPageOpsRepository`: the user password stays what the user typed (empty for owner-password-only
     * files), permissions stay the same, AES-256, and a random owner password (the original one is unknown).
     */
    private fun reprotect(pdf: PDDocument, password: String?) {
        val userPassword = password.orEmpty()
        val ownerPassword = userPassword.ifEmpty { UUID.randomUUID().toString() }
        val policy = StandardProtectionPolicy(ownerPassword, userPassword, pdf.currentAccessPermission)
        policy.encryptionKeyLength = AES_256_BITS
        pdf.protect(policy)
    }

    /**
     * Everything writing one page needs.
     *
     * @property pdf the document being written.
     * @property page the page.
     * @property request the save request (labels, flatten).
     * @property fonts this save's fonts.
     */
    private class PageJob(
        val pdf: PDDocument,
        val page: PDPage,
        val request: AnnotationWriteRequest,
        val fonts: AnnotationFonts
    )

    /**
     * Running totals of one save.
     *
     * @property written annotations written or flattened.
     * @property skippedPictures pictures that couldn't be read.
     */
    private class WriteCounts(var written: Int = 0, var skippedPictures: Int = 0)

    private companion object {
        const val TAG = "AnnotationWriter"
        const val AES_256_BITS = 256

        /** Long side of an embedded picture in pixels: sharp when printed at its usual size, small in the file. */
        const val MAX_PICTURE_PX = 2048

        /** JPEG quality of embedded pictures. */
        const val JPEG_QUALITY = 0.85f
    }
}

/** Unwraps a result that holds a result (the inner one decides). */
private fun <T> AppResult<AppResult<T>>.flatten(): AppResult<T> = when (this) {
    is AppResult.Success -> value
    is AppResult.Failure -> this
}
