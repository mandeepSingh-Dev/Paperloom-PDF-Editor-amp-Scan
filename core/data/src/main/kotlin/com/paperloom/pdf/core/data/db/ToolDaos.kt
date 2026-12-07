/**
 * Room DAOs for signatures and tool history (`core:data`, P4.5).
 */
package com.paperloom.pdf.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/** Saved-signature index. */
@Dao
internal interface SignatureDao {

    /** Default first, then newest first. */
    @Query("SELECT * FROM signatures ORDER BY is_default DESC, created_millis DESC")
    fun observeAll(): Flow<List<SignatureEntity>>

    /** Number of saved signatures. */
    @Query("SELECT COUNT(*) FROM signatures")
    suspend fun count(): Int

    /** Inserts a row and returns its id. */
    @Insert
    suspend fun insert(entity: SignatureEntity): Long

    /** Deletes one row. */
    @Query("DELETE FROM signatures WHERE id = :id")
    suspend fun delete(id: Long)

    /** Clears every default flag. */
    @Query("UPDATE signatures SET is_default = 0")
    suspend fun clearDefault()

    /** Marks one row as default. */
    @Query("UPDATE signatures SET is_default = 1 WHERE id = :id")
    suspend fun markDefault(id: Long)

    /** Makes [id] the only default, in one transaction so there is never zero or two defaults. */
    @Transaction
    suspend fun setDefault(id: Long) {
        clearDefault()
        markDefault(id)
    }
}

/** Tool runs. */
@Dao
internal interface ToolHistoryDao {

    /** Adds one run. */
    @Insert
    suspend fun insert(entity: ToolHistoryEntity)

    /** Distinct tools by their latest run, newest first. */
    @Query(
        "SELECT tool_id FROM tool_history GROUP BY tool_id ORDER BY MAX(finished_millis) DESC LIMIT :limit"
    )
    fun observeRecentToolIds(limit: Int): Flow<List<String>>

    /** Counts finished runs whose worker produced a successful result. */
    @Query("SELECT COUNT(*) FROM tool_history WHERE succeeded = 1")
    fun observeSuccessfulRuns(): Flow<Int>
}
