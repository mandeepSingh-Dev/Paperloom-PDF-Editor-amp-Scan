/**
 * Generates the golden PDF corpus with PdfBox (`core:testing`, P2.5). Not a real test: it only
 * runs when `PAPERLOOM_GENERATE_CORPUS=1` is set, and writes into
 * `core/testing/src/main/resources/corpus/` (Gradle runs tests with the module as working dir).
 *
 * Every file is built from scratch here so the corpus contains no third-party documents and can
 * be committed. Real-world samples (WhatsApp-forwarded, government forms, Hindi text) need files
 * the owner is allowed to share; see PROGRESS.md.
 */
package com.paperloom.pdf.core.testing.corpus

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.PDResources
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDAcroForm
import com.tom_roush.pdfbox.pdmodel.interactive.form.PDTextField
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GenerateCorpusTest {

    private val outDir = File("src/main/resources/${Corpus.DIR}")

    @Before
    fun setUp() {
        assumeTrue("Set PAPERLOOM_GENERATE_CORPUS=1 to regenerate", System.getenv(ENV_FLAG) == "1")
        PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext())
        outDir.mkdirs()
    }

    @Test
    fun generateAll() {
        save(CorpusFile.SimpleText) { textDocument(pages = 3) }
        save(CorpusFile.Large300) { textDocument(pages = 300, linesPerPage = 2) }
        save(CorpusFile.Scanned) { scannedDocument() }
        save(CorpusFile.Rotated) { rotatedDocument() }
        save(CorpusFile.Cropped) { croppedDocument() }
        save(CorpusFile.MixedSizes) { mixedSizesDocument() }
        save(CorpusFile.AcroForm) { formDocument(withXfa = false) }
        save(CorpusFile.XfaForm) { formDocument(withXfa = true) }
        save(CorpusFile.Encrypted256) { encrypt(textDocument(pages = 2), keyLength = 256) }
        save(CorpusFile.EncryptedRc4) { encrypt(textDocument(pages = 2), keyLength = 128, preferAes = false) }
        save(CorpusFile.RestrictedOwnerOnly) { restrictedDocument() }

        // Broken files. A truncated PDF is NOT used: PdfBox's lenient parser repairs a file cut
        // short (even one ending after the page tree object) and opens it. A PDF header followed by
        // bytes that contain no objects at all can't be recovered by any reader.
        val garbage = ByteArray(GARBAGE_BYTES) { i -> (i * GARBAGE_STEP % 256).toByte() }
        file(CorpusFile.Truncated).writeBytes("%PDF-1.7\n".toByteArray() + garbage + "\n%%EOF\n".toByteArray())
        file(CorpusFile.ZeroBytes).writeBytes(ByteArray(0))
        file(CorpusFile.NotAPdf).writeText("This is a plain text file with a .pdf name.\n")
    }

    // --- Builders ---

    /** Pages of Helvetica text; page 1 contains the search terms used by viewer tests. */
    private fun textDocument(pages: Int, linesPerPage: Int = 12): PDDocument = PDDocument().apply {
        repeat(pages) { index ->
            val page = PDPage(PDRectangle.A4).also(::addPage)
            val lines = buildList {
                add("Page ${index + 1} of $pages")
                if (index == 0) add("Paperloom invoice total: 1,250.00")
                repeat(linesPerPage - size) { add("Line ${it + 1}: the quick brown fox jumps over the lazy dog.") }
            }
            writeLines(this, page, lines)
        }
    }

    /** Pages that are just a JPEG of "printed" text: no text layer at all. */
    private fun scannedDocument(): PDDocument = PDDocument().apply {
        repeat(2) { index ->
            val page = PDPage(PDRectangle.A4).also(::addPage)
            val image = JPEGFactory.createFromImage(this, fakeScanBitmap(index + 1), JPEG_QUALITY)
            PDPageContentStream(this, page).use { stream ->
                stream.drawImage(image, 0f, 0f, page.mediaBox.width, page.mediaBox.height)
            }
        }
    }

    private fun rotatedDocument(): PDDocument = PDDocument().apply {
        listOf(0, 90, 180, 270).forEach { degrees ->
            val page = PDPage(PDRectangle.A4).also(::addPage)
            page.rotation = degrees
            writeLines(this, page, listOf("Rotated $degrees degrees", "Top-left of the unrotated page"))
        }
    }

    private fun croppedDocument(): PDDocument = PDDocument().apply {
        val page = PDPage(PDRectangle.A4).also(::addPage)
        writeLines(this, page, listOf("Cropped page", "Only the middle area is visible"))
        // Visible area: 100 pt in from each side; the MediaBox stays A4.
        page.cropBox = PDRectangle(CROP_INSET, CROP_INSET, A4_WIDTH - 2 * CROP_INSET, A4_HEIGHT - 2 * CROP_INSET)
    }

    private fun mixedSizesDocument(): PDDocument = PDDocument().apply {
        val landscapeA5 = PDRectangle(PDRectangle.A5.height, PDRectangle.A5.width)
        listOf("A4" to PDRectangle.A4, "Letter" to PDRectangle.LETTER, "A5 landscape" to landscapeA5)
            .forEach { (name, size) -> writeLines(this, PDPage(size).also(::addPage), listOf(name)) }
    }

    /** One page with "name" and "city" text fields; optionally an XFA packet as well. */
    private fun formDocument(withXfa: Boolean): PDDocument = PDDocument().apply {
        val page = PDPage(PDRectangle.A4).also(::addPage)
        writeLines(this, page, listOf("Application form", "Name:", "City:"))

        val form = PDAcroForm(this)
        documentCatalog.acroForm = form
        form.defaultResources = PDResources().apply { put(COSName.getPDFName("Helv"), PDType1Font.HELVETICA) }
        form.defaultAppearance = "/Helv 0 Tf 0 g"
        listOf("name" to NAME_FIELD_Y, "city" to CITY_FIELD_Y).forEach { (fieldName, y) ->
            val field = PDTextField(form).apply {
                partialName = fieldName
                defaultAppearance = "/Helv 12 Tf 0 g"
            }
            form.fields.add(field)
            field.widgets.first().apply {
                rectangle = PDRectangle(FIELD_X, y, FIELD_WIDTH, FIELD_HEIGHT)
                this.page = page
                page.annotations.add(this)
            }
        }

        if (withXfa) {
            // A minimal XDP packet is enough for detection; real XFA forms are far bigger.
            val xfa = document.createCOSStream()
            xfa.createOutputStream().use { it.write(XDP_PACKET.toByteArray()) }
            form.cosObject.setItem(COSName.getPDFName("XFA"), xfa)
        }
    }

    private fun encrypt(doc: PDDocument, keyLength: Int, preferAes: Boolean = true): PDDocument = doc.apply {
        val policy = StandardProtectionPolicy(Corpus.OWNER_PASSWORD, Corpus.PASSWORD, AccessPermission())
        policy.encryptionKeyLength = keyLength
        policy.isPreferAES = preferAes
        protect(policy)
    }

    /** Empty user password (opens freely) but editing forbidden by the owner password. */
    private fun restrictedDocument(): PDDocument = textDocument(pages = 1).apply {
        val permissions = AccessPermission().apply {
            setCanModify(false)
            setCanModifyAnnotations(false)
            setCanFillInForm(false)
            setCanAssembleDocument(false)
        }
        protect(
            StandardProtectionPolicy(Corpus.OWNER_PASSWORD, "", permissions).apply {
                encryptionKeyLength = 256
            }
        )
    }

    // --- Helpers ---

    private fun writeLines(doc: PDDocument, page: PDPage, lines: List<String>) {
        PDPageContentStream(doc, page).use { stream ->
            stream.beginText()
            stream.setFont(PDType1Font.HELVETICA, FONT_SIZE)
            stream.setLeading(LEADING)
            stream.newLineAtOffset(MARGIN, page.mediaBox.height - MARGIN)
            lines.forEach { line ->
                stream.showText(line)
                stream.newLine()
            }
            stream.endText()
        }
    }

    /** A grey-on-white bitmap that looks like a photographed page, with slight noise lines. */
    private fun fakeScanBitmap(pageNumber: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(SCAN_WIDTH, SCAN_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(246, 244, 238))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = SCAN_TEXT_SIZE
        }
        canvas.drawText("Scanned page $pageNumber", SCAN_MARGIN, SCAN_MARGIN * 2, paint)
        repeat(SCAN_LINES) { i ->
            canvas.drawText(
                "Receipt line ${i + 1} .......... ${(i + 1) * 10}.00",
                SCAN_MARGIN,
                SCAN_MARGIN * 3 + i * SCAN_LINE_GAP,
                paint
            )
        }
        return bitmap
    }

    private fun file(entry: CorpusFile) = File(outDir, entry.fileName)

    private fun save(entry: CorpusFile, build: () -> PDDocument) {
        build().use { it.save(file(entry)) }
    }

    private companion object {
        const val ENV_FLAG = "PAPERLOOM_GENERATE_CORPUS"
        const val GARBAGE_BYTES = 512
        const val GARBAGE_STEP = 37
        const val JPEG_QUALITY = 0.6f
        const val FONT_SIZE = 12f
        const val LEADING = 16f
        const val MARGIN = 56f
        const val A4_WIDTH = 595.28f
        const val A4_HEIGHT = 841.89f
        const val CROP_INSET = 100f
        const val FIELD_X = 120f
        const val FIELD_WIDTH = 240f
        const val FIELD_HEIGHT = 20f
        const val NAME_FIELD_Y = 750f
        const val CITY_FIELD_Y = 734f
        const val SCAN_WIDTH = 620
        const val SCAN_HEIGHT = 877
        const val SCAN_TEXT_SIZE = 22f
        const val SCAN_MARGIN = 40f
        const val SCAN_LINES = 12
        const val SCAN_LINE_GAP = 40f
        const val XDP_PACKET =
            """<?xml version="1.0"?><xdp:xdp xmlns:xdp="http://ns.adobe.com/xdp/"><template/></xdp:xdp>"""
    }
}
