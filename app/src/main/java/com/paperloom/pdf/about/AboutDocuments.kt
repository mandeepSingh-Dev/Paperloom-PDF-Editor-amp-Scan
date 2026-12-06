/**
 * Bundled About documents (:app). Reads only packaged resources on the IO dispatcher.
 */
package com.paperloom.pdf.about

import android.content.Context
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.error.ThrowableMapper
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.runCatchingApp
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.withContext

/**
 * Documents readable offline from About.
 *
 * @property titleRes localized document heading.
 * @property sections raw text resources in reading order.
 */
internal enum class AboutDocument(val titleRes: Int, val sections: List<Int>) {
    PdfBox(R.string.about_pdfbox, listOf(R.raw.pdfbox_android_license, R.raw.pdfbox_android_notice)),
    Privacy(R.string.about_privacy, listOf(R.raw.paperloom_privacy)),
    Terms(R.string.about_terms, listOf(R.raw.paperloom_terms))
}

/**
 * Reads app-bundled text.
 *
 * @param context provides packaged resources.
 * @param dispatchers supplies IO for reading resources.
 */
internal class AboutDocuments @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider
) {
    /**
     * Reads [document] in the order its resources are listed.
     *
     * @return text sections, or E04 if a resource cannot be read.
     */
    suspend fun read(document: AboutDocument): AppResult<List<String>> = withContext(dispatchers.io) {
        runCatchingApp(ThrowableMapper { AppError.ReadFailed(it) }) {
            document.sections.map { resource ->
                context.resources.openRawResource(resource).bufferedReader().use { it.readText() }
            }
        }
    }
}
