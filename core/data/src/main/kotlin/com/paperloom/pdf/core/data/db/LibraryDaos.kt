/**
 * Room DAOs for recents, favourites and reading positions (`core:data`, P4.5).
 *
 * Only used by the repositories in `core.data.library`; nothing outside `core:data` sees Room types.
 */
package com.paperloom.pdf.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Recently opened documents. */
@Dao
internal interface RecentFileDao {

    /** The newest [limit] rows. */
    @Query("SELECT * FROM recent_files ORDER BY last_opened_millis DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<RecentFileEntity>>

    /** Inserts or replaces by URI. */
    @Upsert
    suspend fun upsert(entity: RecentFileEntity)

    /** The stored row for [uri], if any. */
    @Query("SELECT * FROM recent_files WHERE uri = :uri")
    suspend fun find(uri: String): RecentFileEntity?

    /** Deletes one row. */
    @Query("DELETE FROM recent_files WHERE uri = :uri")
    suspend fun delete(uri: String)

    /** Deletes every row. */
    @Query("DELETE FROM recent_files")
    suspend fun clear()
}

/** Favourite documents. */
@Dao
internal interface FavoriteDao {

    /** All favourites, newest first. */
    @Query("SELECT * FROM favorites ORDER BY added_millis DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    /** Whether [uri] is a favourite. */
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE uri = :uri)")
    fun observeExists(uri: String): Flow<Boolean>

    /** Adds or refreshes a favourite. */
    @Upsert
    suspend fun upsert(entity: FavoriteEntity)

    /** Removes a favourite. */
    @Query("DELETE FROM favorites WHERE uri = :uri")
    suspend fun delete(uri: String)
}

/** Viewer positions. */
@Dao
internal interface ReadingPositionDao {

    /** The position for [uri], if saved. */
    @Query("SELECT * FROM reading_positions WHERE uri = :uri")
    suspend fun find(uri: String): ReadingPositionEntity?

    /** Inserts or replaces by URI. */
    @Upsert
    suspend fun upsert(entity: ReadingPositionEntity)
}
