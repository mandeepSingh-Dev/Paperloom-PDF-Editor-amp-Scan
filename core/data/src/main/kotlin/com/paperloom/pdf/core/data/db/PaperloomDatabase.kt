/**
 * The app's Room database (`core:data`, P4.5).
 *
 * Built once per process by `di/DataModule`. Schemas are exported to `core/data/schemas/` (one
 * JSON per version, committed) so migrations can be written and tested against real old
 * schemas.
 *
 * Migration policy: bump [VERSION], add the entity change, write a `Migration(old, new)` and add it
 * to [MIGRATIONS]. Never use `fallbackToDestructiveMigration`: recents, favourites and the
 * signature index would be wiped on update.
 */
package com.paperloom.pdf.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

/** Room database holding recents, favourites, reading positions, signatures and tool history. */
@Database(
    entities = [
        RecentFileEntity::class,
        FavoriteEntity::class,
        ReadingPositionEntity::class,
        SignatureEntity::class,
        ToolHistoryEntity::class
    ],
    version = PaperloomDatabase.VERSION,
    exportSchema = true
)
internal abstract class PaperloomDatabase : RoomDatabase() {

    /** Recent files. */
    abstract fun recentFileDao(): RecentFileDao

    /** Favourites. */
    abstract fun favoriteDao(): FavoriteDao

    /** Viewer positions. */
    abstract fun readingPositionDao(): ReadingPositionDao

    /** Signature index. */
    abstract fun signatureDao(): SignatureDao

    /** Tool history. */
    abstract fun toolHistoryDao(): ToolHistoryDao

    /** Name, version and migrations. */
    companion object {
        /** File name in the app's databases folder. */
        const val NAME = "paperloom.db"

        /** Current schema version. */
        const val VERSION = 1

        /** Every migration since version 1, in order. Empty until the first schema change. */
        val MIGRATIONS: Array<Migration> = emptyArray()
    }
}
