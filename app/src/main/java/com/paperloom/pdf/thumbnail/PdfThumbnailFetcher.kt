/**
 * Coil bridge for PDF thumbnails (`:app`, P5.1).
 *
 * Features pass a [PdfThumbnailRequest] (core:model) as the image model of `PdfThumbnail` /
 * `FileRow`; they can't reach `core:pdf` themselves (ADR-005). This fetcher, registered on the
 * app's singleton `ImageLoader` in `PaperloomApplication`, renders page 1 with [PageRenderer],
 * which serves repeats from its memory and disk thumbnail caches (P4.2).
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
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.pdf.render.PageRenderer
import com.paperloom.pdf.core.pdf.render.use
import javax.inject.Provider

/**
 * Renders one thumbnail. Coil reports failures through exceptions, so a failed open/render
 * (encrypted without password, damaged file) becomes [ThumbnailUnavailableException]; the
 * `PdfThumbnail` placeholder page stays visible.
 */
class PdfThumbnailFetcher(private val request: PdfThumbnailRequest, private val renderer: PageRenderer) : Fetcher {

    override suspend fun fetch(): FetchResult {
        val session = when (val opened = renderer.open(request.document)) {
            is AppResult.Success -> opened.value
            is AppResult.Failure -> throw ThumbnailUnavailableException(opened.error.code)
        }
        val bitmap = session.use { it.renderThumbnail(pageIndex = 0, widthPx = request.widthPx) }
        return when (bitmap) {
            is AppResult.Success -> ImageFetchResult(
                image = bitmap.value.asImage(),
                isSampled = false,
                // Either freshly rendered or read from the renderer's own disk cache.
                dataSource = DataSource.DISK
            )

            is AppResult.Failure -> throw ThumbnailUnavailableException(bitmap.error.code)
        }
    }

    /**
     * Creates fetchers for [PdfThumbnailRequest] models.
     *
     * @param renderer provider so the renderer graph is only built when the first thumbnail loads.
     */
    class Factory(private val renderer: Provider<PageRenderer>) : Fetcher.Factory<PdfThumbnailRequest> {
        override fun create(data: PdfThumbnailRequest, options: Options, imageLoader: ImageLoader): Fetcher =
            PdfThumbnailFetcher(data, renderer.get())
    }
}

/**
 * Memory-cache key for [PdfThumbnailRequest] (Coil only memory-caches models that have a key).
 * The key holds the URI but stays in memory only, never on disk or in logs.
 */
class PdfThumbnailKeyer : Keyer<PdfThumbnailRequest> {
    override fun key(data: PdfThumbnailRequest, options: Options): String =
        "pdf-thumb|${data.document.uri}|${data.widthPx}"
}

/**
 * Thrown inside Coil only, when a thumbnail can't be made. Carries the catalogue code, never the
 * file name or URI (ADR-007).
 */
class ThumbnailUnavailableException(val code: ErrorCode) : Exception("Thumbnail unavailable: ${code.id}")
