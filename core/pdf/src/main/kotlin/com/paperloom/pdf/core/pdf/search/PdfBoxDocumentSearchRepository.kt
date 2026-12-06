/**
 * PdfBox implementation of [DocumentSearchRepository] (`core:pdf`, P6.5, canvas `ViewerSearch`).
 *
 * Bound by Hilt in `di/PdfModule`. The first search of a document opens it with PdfBox (scratch
 * files in a temp job folder, ended when the search finishes) and extracts the pages one by one
 * with [PageTextExtractor], keeping each page's text for the next query. Once every page is kept,
 * later queries never touch the file. Only the last document's text is kept, and `release` drops
 * it when the viewer closes.
 *
 * Searches run one at a time (a [Mutex]); the viewer cancels the previous search when the query
 * changes, so the next one starts as soon as the current page is done. Nothing throws except
 * cancellation; page text and the password are never logged (ADR-007).
 */
package com.paperloom.pdf.core.pdf.search

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.viewer.DocumentSearchRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.SearchMatch
import com.paperloom.pdf.core.model.search.SearchProgress
import com.paperloom.pdf.core.model.search.SearchQuery
import com.paperloom.pdf.core.model.search.SelectablePageText
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.error.pdfCatching
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Searches PDF text with PdfBox, keeping the last document's page text. */
@Singleton
internal class PdfBoxDocumentSearchRepository @Inject constructor(
    private val loader: PdfBoxDocumentLoader,
    private val tempFiles: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : DocumentSearchRepository {

    /** Serialises searches, which share [index]'s page array. */
    private val mutex = Mutex()

    /**
     * Kept text of the last document searched. Atomic so [release] can drop it at once without
     * waiting for a running search (that search keeps filling its own, now orphaned, array).
     */
    private val index = AtomicReference<TextIndex?>(null)

    override fun search(
        document: PdfDocumentRef,
        query: SearchQuery,
        password: String?
    ): Flow<AppResult<SearchProgress>> = flow {
        // A blank query has nothing to find; the viewer doesn't ask for one.
        if (query.normalized.isEmpty()) return@flow
        mutex.withLock {
            val failure = searchLocked(document, query, password) as? AppResult.Failure
            if (failure != null) {
                // Code and exception type only: messages can contain paths (ADR-007).
                logger.w(TAG) { "search failed: ${failure.error.code} (${failure.error.cause?.javaClass?.simpleName})" }
                emit(failure)
            }
        }
    }.flowOn(dispatchers.io)

    /** Reads one page inside a short-lived scratch session and respects PDF extraction permissions. */
    override suspend fun readSelectablePage(
        document: PdfDocumentRef,
        pageIndex: Int,
        password: String?
    ): AppResult<SelectablePageText> = withContext(dispatchers.io) {
        tempFiles.createJob().flatMap { job ->
            try {
                pdfCatching(passwordSupplied = !password.isNullOrEmpty()) {
                    loader.load(document, password, PdfMemory.light(job.directory)).use { pdf ->
                        val access = pdf.currentAccessPermission
                        when {
                            pdf.isEncrypted && !access.canExtractContent() ->
                                AppResult.Failure(AppError.UnsupportedRestricted())

                            pageIndex !in 0 until pdf.numberOfPages -> AppResult.Failure(AppError.NoText())
                            else -> {
                                val page = PageTextExtractor().extract(pdf, pageIndex)
                                AppResult.Success(
                                    SelectablePageText(
                                        text = page.text,
                                        boxes = page.text.indices.map(page::box),
                                        canHighlight = !pdf.isEncrypted || access.canModifyAnnotations()
                                    )
                                )
                            }
                        }
                    }
                }.flatMap { it }
            } finally {
                withContext(NonCancellable) { tempFiles.endJob(job) }
            }
        }
    }

    /** Searches one PDF on IO and leaves the Viewer's in-memory index alone. */
    override suspend fun findSnippets(
        document: PdfDocumentRef,
        query: SearchQuery,
        limit: Int
    ): AppResult<List<SearchMatch>> = withContext(dispatchers.io) {
        if (limit <= 0 || query.normalized.isBlank()) return@withContext AppResult.Success(emptyList())
        tempFiles.createJob().flatMap { job ->
            try {
                pdfCatching {
                    val headerError = loader.headerError(document)
                    if (headerError != null) {
                        AppResult.Failure(headerError)
                    } else {
                        loader.load(document, null, PdfMemory.light(job.directory)).use { pdf ->
                            val error = loader.structureError(pdf) ?: AppError.UnsupportedRestricted().takeIf {
                                pdf.isEncrypted && !pdf.currentAccessPermission.canExtractContent()
                            }
                            if (error != null) AppResult.Failure(error)
                            else AppResult.Success(readSnippets(pdf, query, limit))
                        }
                    }
                }.flatMap { it }
            } finally {
                withContext(NonCancellable) { tempFiles.endJob(job) }
            }
        }
    }

    override fun release(document: PdfDocumentRef) {
        val current = index.get()
        if (current?.document == document) index.compareAndSet(current, null)
    }

    /** Searches from the kept text when it is complete, otherwise opens the file to fill it in. */
    private suspend fun FlowCollector<AppResult<SearchProgress>>.searchLocked(
        document: PdfDocumentRef,
        query: SearchQuery,
        password: String?
    ): AppResult<Unit> {
        val kept = index.get()?.takeIf { it.document == document }
        return if (kept != null && kept.isComplete) {
            pdfCatching { scan(kept.pages, query, read = null) }
        } else {
            searchFile(document, query, password, kept)
        }
    }

    /**
     * Opens the file to extract the pages not kept yet, searching as it goes.
     *
     * @param kept this document's partly filled text from an earlier, cancelled search, or null.
     */
    private suspend fun FlowCollector<AppResult<SearchProgress>>.searchFile(
        document: PdfDocumentRef,
        query: SearchQuery,
        password: String?,
        kept: TextIndex?
    ): AppResult<Unit> {
        val job = when (val created = tempFiles.createJob()) {
            is AppResult.Success -> created.value
            is AppResult.Failure -> return created
        }
        return try {
            pdfCatching(passwordSupplied = !password.isNullOrEmpty()) {
                loader.load(document, password, PdfMemory.light(job.directory)).use { pdf ->
                    val target = kept ?: TextIndex(document, arrayOfNulls(pdf.numberOfPages))
                    // Don't keep text for a viewer that has already gone (release ran meanwhile).
                    currentCoroutineContext().ensureActive()
                    if (kept == null) index.set(target)
                    val extractor = PageTextExtractor()
                    scan(target.pages, query) { page -> extractor.extract(pdf, page) }
                }
            }
        } finally {
            // Runs even when the search is cancelled, so scratch files never outlive it.
            withContext(NonCancellable) { tempFiles.endJob(job) }
        }
    }

    /**
     * Goes through every page, reading the ones not kept yet with [read], and emits progress:
     * after each page with matches, every [PROGRESS_EVERY_PAGES] pages (so "Searching…" moves on
     * long documents without matches) and at the end.
     *
     * @param read extracts a page's text; null when every page is already in [pages].
     */
    private suspend fun FlowCollector<AppResult<SearchProgress>>.scan(
        pages: Array<PageText?>,
        query: SearchQuery,
        read: ((Int) -> PageText)?
    ) {
        val matches = ArrayList<SearchMatch>()
        var withText = 0
        for (pageIndex in pages.indices) {
            currentCoroutineContext().ensureActive()
            val page = pages[pageIndex] ?: checkNotNull(read).invoke(pageIndex).also { pages[pageIndex] = it }
            if (page.hasText) withText++
            val found = PageTextMatcher.find(page, pageIndex, query, MAX_MATCHES - matches.size)
            matches += found
            val limitReached = matches.size >= MAX_MATCHES
            val done = limitReached || pageIndex == pages.lastIndex
            if (found.isNotEmpty() || done || (pageIndex + 1) % PROGRESS_EVERY_PAGES == 0) {
                val progress = SearchProgress(
                    matches = matches.toList(),
                    pagesSearched = pageIndex + 1,
                    pageCount = pages.size,
                    pagesWithText = withText,
                    limitReached = limitReached,
                    done = done
                )
                emit(AppResult.Success(progress))
            }
            if (limitReached) return
        }
    }

    /** Page text of one document; a null entry is a page not extracted yet. */
    private class TextIndex(val document: PdfDocumentRef, val pages: Array<PageText?>) {
        val isComplete: Boolean get() = pages.none { it == null }
    }

    private companion object {
        const val TAG = "DocumentSearch"

        /** Stops a search for "e" in a 500-page book from building an endless list. */
        const val MAX_MATCHES = 1000
        const val PROGRESS_EVERY_PAGES = 10
    }
}

/** Reads one page at a time so a library-wide query never caches full document text. */
private suspend fun readSnippets(pdf: PDDocument, query: SearchQuery, limit: Int): List<SearchMatch> {
    val results = mutableListOf<SearchMatch>()
    val extractor = PageTextExtractor()
    for (page in 0 until pdf.numberOfPages) {
        currentCoroutineContext().ensureActive()
        results += PageTextMatcher.find(extractor.extract(pdf, page), page, query, limit - results.size)
        if (results.size >= limit) break
    }
    return results
}
