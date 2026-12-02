/**
 * Room implementations of the library contracts (`core:data`, P4.5).
 *
 * Recents, favourites and reading positions: thin mappers between Room entities and `core:model`
 * records. Writes return `AppResult` via [dbWrite]; flows fall back to empty values via
 * [orFallback]. Bound by Hilt in `di/DataModule`.
 */
package com.paperloom.pdf.core.data.library

import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.data.db.FavoriteDao
import com.paperloom.pdf.core.data.db.FavoriteEntity
import com.paperloom.pdf.core.data.db.ReadingPositionDao
import com.paperloom.pdf.core.data.db.ReadingPositionEntity
import com.paperloom.pdf.core.data.db.RecentFileDao
import com.paperloom.pdf.core.data.db.RecentFileEntity
import com.paperloom.pdf.core.domain.library.FavoritesRepository
import com.paperloom.pdf.core.domain.library.ReadingPositionRepository
import com.paperloom.pdf.core.domain.library.RecentFilesRepository
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.library.ReadingPosition
import com.paperloom.pdf.core.model.library.RecentFile
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Recents in Room. */
internal class RoomRecentFilesRepository @Inject constructor(
    private val dao: RecentFileDao,
    private val time: TimeSource,
    private val logger: Logger
) : RecentFilesRepository {

    override fun observeRecent(limit: Int): Flow<List<RecentFile>> = dao.observeRecent(limit)
        .map { rows -> rows.map { it.toModel() } }
        .orFallback(logger, "observeRecent", emptyList())

    override suspend fun recordOpened(entry: FileEntry, pageCount: Int?): AppResult<Unit> =
        dbWrite(logger, "recordOpened") {
            // Keep a page count learned earlier when the caller doesn't know it this time.
            val known = pageCount ?: dao.find(entry.ref.uri)?.pageCount
            dao.upsert(
                RecentFileEntity(
                    uri = entry.ref.uri,
                    displayName = entry.displayName,
                    sizeBytes = entry.sizeBytes,
                    pageCount = known,
                    lastOpenedMillis = time.nowMillis()
                )
            )
        }

    override suspend fun remove(ref: PdfDocumentRef): AppResult<Unit> = dbWrite(logger, "removeRecent") {
        dao.delete(ref.uri)
    }

    override suspend fun clear(): AppResult<Unit> = dbWrite(logger, "clearRecent") { dao.clear() }

    private fun RecentFileEntity.toModel() = RecentFile(
        ref = PdfDocumentRef(uri),
        displayName = displayName,
        sizeBytes = sizeBytes,
        pageCount = pageCount,
        lastOpenedMillis = lastOpenedMillis
    )
}

/** Favourites in Room. */
internal class RoomFavoritesRepository @Inject constructor(
    private val dao: FavoriteDao,
    private val time: TimeSource,
    private val logger: Logger
) : FavoritesRepository {

    override fun observeFavorites(): Flow<List<PdfDocumentRef>> = dao.observeAll()
        .map { rows -> rows.map { PdfDocumentRef(it.uri) } }
        .orFallback(logger, "observeFavorites", emptyList())

    override fun observeIsFavorite(ref: PdfDocumentRef): Flow<Boolean> =
        dao.observeExists(ref.uri).orFallback(logger, "observeIsFavorite", false)

    override suspend fun setFavorite(ref: PdfDocumentRef, favorite: Boolean): AppResult<Unit> =
        dbWrite(logger, "setFavorite") {
            if (favorite) dao.upsert(FavoriteEntity(ref.uri, time.nowMillis())) else dao.delete(ref.uri)
        }
}

/** Viewer positions in Room. */
internal class RoomReadingPositionRepository @Inject constructor(
    private val dao: ReadingPositionDao,
    private val time: TimeSource,
    private val logger: Logger
) : ReadingPositionRepository {

    override suspend fun get(ref: PdfDocumentRef): AppResult<ReadingPosition?> = dbRead(logger, "getPosition") {
        dao.find(ref.uri)?.let { ReadingPosition(it.pageIndex, it.zoom) }
    }

    override suspend fun save(ref: PdfDocumentRef, position: ReadingPosition): AppResult<Unit> =
        dbWrite(logger, "savePosition") {
            dao.upsert(ReadingPositionEntity(ref.uri, position.pageIndex, position.zoom, time.nowMillis()))
        }
}
