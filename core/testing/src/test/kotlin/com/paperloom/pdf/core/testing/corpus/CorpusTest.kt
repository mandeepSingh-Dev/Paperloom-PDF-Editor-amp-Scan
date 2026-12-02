/**
 * Checks every corpus file matches its [CorpusFile] expectations when opened with PdfBox
 * (`core:testing`, P2.5). If this fails after regenerating, the corpus or its catalogue is wrong;
 * fix them before any feature relies on them.
 */
package com.paperloom.pdf.core.testing.corpus

import androidx.test.core.app.ApplicationProvider
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CorpusTest {

    @Before
    fun setUp() = PDFBoxResourceLoader.init(ApplicationProvider.getApplicationContext())

    private fun open(entry: CorpusFile, password: String? = entry.password): PDDocument =
        entry.openStream().use { PDDocument.load(it, password.orEmpty()) }

    @Test
    fun openableFilesHaveExpectedPageCount() {
        CorpusFile.entries.filter { it.pageCount != null }.forEach { entry ->
            open(entry).use { assertEquals(entry.fileName, entry.pageCount, it.numberOfPages) }
        }
    }

    @Test
    fun encryptedFilesNeedTheirPassword() {
        listOf(CorpusFile.Encrypted256, CorpusFile.EncryptedRc4).forEach { entry ->
            try {
                open(entry, password = null).close()
                fail("${entry.fileName} opened without a password")
            } catch (expected: InvalidPasswordException) {
                assertNotNull(expected)
            }
        }
    }

    /**
     * PdfBox's lenient parser opens some damaged files (even a header followed by garbage) as a
     * document with zero pages instead of throwing. So "broken" means: throws, or has no pages.
     * The repository (P4.1) must treat a zero-page result from such a file as E20 Corrupt.
     */
    @Test
    fun brokenFilesFailToOpenOrHaveNoPages() {
        listOf(CorpusFile.Truncated, CorpusFile.ZeroBytes, CorpusFile.NotAPdf).forEach { entry ->
            val pages = try {
                open(entry).use { it.numberOfPages }
            } catch (expected: IOException) {
                assertNotNull(expected)
                0
            }
            assertEquals("${entry.fileName} should have no readable pages", 0, pages)
        }
    }

    @Test
    fun contentMatchesDescriptions() {
        open(CorpusFile.SimpleText).use { assertTrue(PDFTextStripper().getText(it).contains("Paperloom invoice")) }
        open(CorpusFile.Scanned).use { assertTrue(PDFTextStripper().getText(it).isBlank()) }
        open(CorpusFile.Rotated).use { doc -> assertEquals(listOf(0, 90, 180, 270), doc.pages.map { it.rotation }) }
        open(CorpusFile.Cropped).use { doc ->
            val page = doc.getPage(0)
            assertNotEquals(page.mediaBox.width, page.cropBox.width)
        }
        open(CorpusFile.AcroForm).use { doc ->
            assertEquals(listOf("name", "city"), doc.documentCatalog.acroForm.fields.map { it.partialName })
            assertFalse(doc.documentCatalog.acroForm.hasXFA())
        }
        open(CorpusFile.XfaForm).use { assertTrue(it.documentCatalog.acroForm.hasXFA()) }
        open(CorpusFile.RestrictedOwnerOnly).use { doc ->
            assertTrue(doc.isEncrypted)
            assertFalse(doc.currentAccessPermission.canModify())
        }
    }
}
