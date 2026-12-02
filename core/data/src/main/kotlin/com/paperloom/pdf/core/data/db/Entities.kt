/**
 * Room tables of the Paperloom database (`core:data`, P4.5).
 *
 * Schema version 1. Every change to these classes needs a new database version, an exported
 * schema (`core/data/schemas/`, committed) and a `Migration` in [PaperloomDatabase] — never a
 * destructive fallback, users would lose their recents and signatures.
 */
package com.paperloom.pdf.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One recently opened document; keyed by its URI string. */
@Entity(tableName = "recent_files", indices = [Index("last_opened_millis")])
internal data class RecentFileEntity(
    @PrimaryKey val uri: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "size_bytes") val sizeBytes: Long,
    @ColumnInfo(name = "page_count") val pageCount: Int?,
    @ColumnInfo(name = "last_opened_millis") val lastOpenedMillis: Long
)

/** A favourite document. */
@Entity(tableName = "favorites")
internal data class FavoriteEntity(
    @PrimaryKey val uri: String,
    @ColumnInfo(name = "added_millis") val addedMillis: Long
)

/** Last page and zoom of a document in the viewer. */
@Entity(tableName = "reading_positions")
internal data class ReadingPositionEntity(
    @PrimaryKey val uri: String,
    @ColumnInfo(name = "page_index") val pageIndex: Int,
    val zoom: Float,
    @ColumnInfo(name = "updated_millis") val updatedMillis: Long
)

/** Index entry for a saved signature image in app-private storage. */
@Entity(tableName = "signatures")
internal data class SignatureEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "created_millis") val createdMillis: Long,
    @ColumnInfo(name = "is_default") val isDefault: Boolean
)

/** One finished tool run. */
@Entity(tableName = "tool_history", indices = [Index("finished_millis")])
internal data class ToolHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "tool_id") val toolId: String,
    @ColumnInfo(name = "finished_millis") val finishedMillis: Long,
    val succeeded: Boolean,
    @ColumnInfo(name = "error_code") val errorCode: String?
)
