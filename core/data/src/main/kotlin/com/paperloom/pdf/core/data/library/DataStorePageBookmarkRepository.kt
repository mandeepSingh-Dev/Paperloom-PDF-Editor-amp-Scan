/**
 * Local page bookmarks backed by Preferences DataStore (core:data, P15.5).
 */
package com.paperloom.pdf.core.data.library

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.data.file.WriteThrowableMapper
import com.paperloom.pdf.core.domain.viewer.PageBookmarkRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

/** Stores only page numbers under a stable hash of each document URI. */
internal class DataStorePageBookmarkRepository @Inject constructor(
    private val store: DataStore<Preferences>,
    private val dispatchers: DispatcherProvider
) : PageBookmarkRepository {
    /** @return changes for [document] from the local preferences store. */
    override fun observe(document: PdfDocumentRef): Flow<AppResult<Set<Int>>> = flow<AppResult<Set<Int>>> {
        val key = bookmarkKey(document)
        store.data.collect { prefs ->
            val pages = prefs[key].orEmpty().mapNotNull(String::toIntOrNull).filter { it >= 0 }.toSet()
            emit(AppResult.Success(pages))
        }
    }.catch { error ->
        if (error !is IOException) throw error
        emit(AppResult.Failure(AppError.ReadFailed(error)))
    }.distinctUntilChanged().flowOn(dispatchers.io)

    /** Atomically adds or removes [pageIndex] based on its current persisted state. */
    override suspend fun toggle(document: PdfDocumentRef, pageIndex: Int): AppResult<Unit> =
        edit(document, pageIndex) { present -> !present }

    /** Atomically removes [pageIndex] even if it is already absent. */
    override suspend fun remove(document: PdfDocumentRef, pageIndex: Int): AppResult<Unit> =
        edit(document, pageIndex) { false }

    private suspend fun edit(
        document: PdfDocumentRef,
        pageIndex: Int,
        keep: (Boolean) -> Boolean
    ): AppResult<Unit> = withContext(dispatchers.io) {
        runCatchingApp(WriteThrowableMapper) {
            val key = bookmarkKey(document)
            val page = pageIndex.toString()
            store.edit { prefs ->
                val pages = prefs[key].orEmpty()
                val updated = if (keep(page in pages)) pages + page else pages - page
                if (updated.isEmpty()) prefs.remove(key) else prefs[key] = updated
            }
            Unit
        }
    }
}

private fun bookmarkKey(document: PdfDocumentRef): Preferences.Key<Set<String>> {
    val digest = MessageDigest.getInstance("SHA-256").digest(document.uri.toByteArray(Charsets.UTF_8))
    val hash = digest.joinToString("") { "%02x".format(it) }
    return stringSetPreferencesKey("page_bookmarks_$hash")
}
