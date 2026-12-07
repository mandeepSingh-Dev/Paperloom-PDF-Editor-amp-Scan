/**
 * Main-safe preview reads and archive publication for conversion results.
 */
package com.paperloom.pdf.core.data.file

import android.content.Context
import androidx.core.net.toUri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.domain.file.ConversionText
import com.paperloom.pdf.core.domain.file.PdfConversionFiles
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import javax.inject.Inject
import kotlinx.coroutines.withContext

/** Uses Android's resolver for the result files and delegates destination writes. */
internal class ContentPdfConversionFiles @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider
) : PdfConversionFiles {
    /** Returns bounded UTF-8 text from [ref]. */
    override suspend fun readText(ref: PdfDocumentRef, limit: Int): AppResult<ConversionText> =
        withContext(dispatchers.io) {
            runCatchingApp {
                val stream = context.contentResolver.openInputStream(ref.uri.toUri())
                    ?: throw FileNotFoundException("Text result unavailable")
                val bounded = limit.coerceIn(1, MAX_RESULT_CHARS)
                val buffer = CharArray(bounded + 1)
                stream.bufferedReader(Charsets.UTF_8).use { reader ->
                    var size = 0
                    while (size < buffer.size) {
                        val read = reader.read(buffer, size, buffer.size - size)
                        if (read <= 0) break
                        size += read
                    }
                    ConversionText(String(buffer, 0, minOf(size, bounded)), size > bounded)
                }
            }
        }

    /** Publishes [archive] to Gallery or the selected document [tree]. */
    override suspend fun publishImages(archive: PdfDocumentRef, tree: String?): AppResult<Int> =
        withContext(dispatchers.io) {
            runCatchingApp(WriteThrowableMapper) {
                publishImageArchive(context, archive.uri.toUri(), tree?.toUri())
            }
        }

    private companion object {
        const val MAX_RESULT_CHARS = 120_000
    }
}
