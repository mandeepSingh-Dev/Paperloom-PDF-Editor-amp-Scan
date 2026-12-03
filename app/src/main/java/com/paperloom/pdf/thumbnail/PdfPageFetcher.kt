/**
 * Coil bridge for full viewer pages (`:app`, P6.1).
 *
 * The viewer (`feature:viewer`) passes a [PdfPageRequest] (core:model) as the image model of the
 * kit's `PdfPageImage`; features can't reach `core:pdf` themselves (ADR-005). This fetcher,
 * registered on the app's singleton `ImageLoader` in `PaperloomApplication`, renders the page on
 * the render session the viewer holds open ([RenderSessionCache]), so pages never reopen the file.
 * The renderer's memory cache serves repeats; full pages are never written to disk.
 */
package com.paperloom.pdf.thumbnail

import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.request.Options
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfPageRequest
import com.paperloom.pdf.core.pdf.render.RenderSessionCache
import javax.inject.Provider

/**
 * Renders one page. Failures become [ThumbnailUnavailableException] (code only, ADR-007); the
 * page placeholder stays visible.
 */
class PdfPageFetcher(private val request: PdfPageRequest, private val sessions: RenderSessionCache) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val bitmap = sessions.withSession(request.document) { session ->
            // Fit the width; the height bound only stops absurdly tall pages (receipts) from
            // asking for more than the renderer's pixel budget allows anyway.
            session.renderPage(request.pageIndex, request.widthPx, request.widthPx * MAX_ASPECT)
        }
        return when (bitmap) {
            is AppResult.Success -> ImageFetchResult(
                image = bitmap.value.asImage(),
                isSampled = false,
                dataSource = DataSource.MEMORY
            )

            is AppResult.Failure -> throw ThumbnailUnavailableException(bitmap.error.code)
        }
    }

    /**
     * Creates fetchers for [PdfPageRequest] models.
     *
     * @param sessions provider so the renderer graph is only built when the first page loads.
     */
    class Factory(private val sessions: Provider<RenderSessionCache>) : Fetcher.Factory<PdfPageRequest> {
        override fun create(data: PdfPageRequest, options: Options, imageLoader: ImageLoader): Fetcher =
            PdfPageFetcher(data, sessions.get())
    }

    private companion object {
        /** Tallest page shape rendered at full width: 8× taller than wide. */
        const val MAX_ASPECT = 8
    }
}

/**
 * Memory-cache key for [PdfPageRequest]. Holds the URI but stays in memory only, never on disk or
 * in logs.
 */
class PdfPageKeyer : Keyer<PdfPageRequest> {
    override fun key(data: PdfPageRequest, options: Options): String =
        "pdf-page|${data.document.uri}|${data.pageIndex}|${data.widthPx}"
}
