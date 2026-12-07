/**
 * Hilt bindings for the file layer and persistence (`core:data`, P4.4–P4.5; remembered passwords P6.3;
 * tool passwords in memory, Phase 9).
 *
 * Installed in the singleton component: one database, one DataStore and one instance of each
 * repository per process. `DispatcherProvider` and `Logger` come from the app's modules.
 */
package com.paperloom.pdf.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.paperloom.pdf.core.common.time.SystemTimeSource
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.data.db.FavoriteDao
import com.paperloom.pdf.core.data.db.PaperloomDatabase
import com.paperloom.pdf.core.data.db.ReadingPositionDao
import com.paperloom.pdf.core.data.db.RecentFileDao
import com.paperloom.pdf.core.data.file.ContentFileRepository
import com.paperloom.pdf.core.data.file.ContentPdfConversionFiles
import com.paperloom.pdf.core.data.file.PrivateTrashRepository
import com.paperloom.pdf.core.data.library.DataStorePageBookmarkRepository
import com.paperloom.pdf.core.data.library.RoomFavoritesRepository
import com.paperloom.pdf.core.data.library.RoomReadingPositionRepository
import com.paperloom.pdf.core.data.library.RoomRecentFilesRepository
import com.paperloom.pdf.core.data.library.RoomSignatureIndexRepository
import com.paperloom.pdf.core.data.library.RoomToolHistoryRepository
import com.paperloom.pdf.core.data.security.InMemoryToolSecretStore
import com.paperloom.pdf.core.data.security.TinkRememberedPasswordRepository
import com.paperloom.pdf.core.data.vault.ContentVaultExports
import com.paperloom.pdf.core.data.vault.DeviceVaultAuthRepository
import com.paperloom.pdf.core.data.vault.TinkVaultRepository
import com.paperloom.pdf.core.data.vault.VaultAccessSession
import com.paperloom.pdf.core.data.settings.DataStoreSettingsRepository
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.file.PdfConversionFiles
import com.paperloom.pdf.core.domain.file.TrashRepository
import com.paperloom.pdf.core.domain.library.FavoritesRepository
import com.paperloom.pdf.core.domain.library.ReadingPositionRepository
import com.paperloom.pdf.core.domain.library.RecentFilesRepository
import com.paperloom.pdf.core.domain.library.SignatureIndexRepository
import com.paperloom.pdf.core.domain.library.ToolHistoryRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.domain.viewer.PageBookmarkRepository
import com.paperloom.pdf.core.domain.vault.VaultAuthRepository
import com.paperloom.pdf.core.domain.vault.VaultExports
import com.paperloom.pdf.core.domain.vault.VaultRepository
import com.paperloom.pdf.core.domain.vault.VaultSession
import com.paperloom.pdf.core.domain.viewer.RememberedPasswordRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds `core:domain` contracts to their `core:data` implementations. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {

    /** Conversion result IO, including Gallery and folder publication. */
    @Binds
    abstract fun bindPdfConversionFiles(impl: ContentPdfConversionFiles): PdfConversionFiles

    /** Device-bound vault storage and its single DataStore owner. */
    @Binds
    abstract fun bindVaultRepository(impl: TinkVaultRepository): VaultRepository

    /** Binds the authenticated document export implementation. */
    @Binds
    abstract fun bindVaultExports(impl: ContentVaultExports): VaultExports

    /** PIN, recovery and biometric credentials are owned by one authenticator. */
    @Binds
    abstract fun bindVaultAuthRepository(impl: DeviceVaultAuthRepository): VaultAuthRepository

    /** Vault storage and app navigation share the same in-process authorization state. */
    @Binds
    abstract fun bindVaultSession(impl: VaultAccessSession): VaultSession

    /** Shared-storage file layer (ADR-002). */
    @Binds
    @Singleton
    abstract fun bindFileRepository(impl: ContentFileRepository): FileRepository

    /** App-private recovery for library deletions. */
    @Binds
    @Singleton
    abstract fun bindTrashRepository(impl: PrivateTrashRepository): TrashRepository

    /** Recents. */
    @Binds
    @Singleton
    abstract fun bindRecentFiles(impl: RoomRecentFilesRepository): RecentFilesRepository

    /** Favourites. */
    @Binds
    @Singleton
    abstract fun bindFavorites(impl: RoomFavoritesRepository): FavoritesRepository

    /** Viewer positions. */
    @Binds
    @Singleton
    abstract fun bindReadingPositions(impl: RoomReadingPositionRepository): ReadingPositionRepository

    /** Signature index. */
    @Binds
    @Singleton
    abstract fun bindSignatureIndex(impl: RoomSignatureIndexRepository): SignatureIndexRepository

    /** Tool history. */
    @Binds
    @Singleton
    abstract fun bindToolHistory(impl: RoomToolHistoryRepository): ToolHistoryRepository

    /** Settings. */
    @Binds
    @Singleton
    abstract fun bindSettings(impl: DataStoreSettingsRepository): SettingsRepository

    /** Personal Viewer bookmarks, separate from embedded PDF outlines. */
    @Binds
    @Singleton
    abstract fun bindPageBookmarks(impl: DataStorePageBookmarkRepository): PageBookmarkRepository

    /** "Remember for this file" passwords, Tink-encrypted (P6.3). */
    @Binds
    @Singleton
    abstract fun bindRememberedPasswords(impl: TinkRememberedPasswordRepository): RememberedPasswordRepository

    /** Phase 9 (ADR-010): passwords handed from Protect / Unlock to their background job, memory only. */
    @Binds
    @Singleton
    abstract fun bindToolSecrets(impl: InMemoryToolSecretStore): ToolSecretStore

    /** Providers for framework-built objects. */
    companion object {

        /** The real wall clock. */
        @Provides
        fun provideTimeSource(): TimeSource = SystemTimeSource

        /** The Room database; no destructive fallback (see `PaperloomDatabase` migration policy). */
        @Provides
        @Singleton
        fun provideDatabase(@ApplicationContext context: Context): PaperloomDatabase =
            Room.databaseBuilder(context, PaperloomDatabase::class.java, PaperloomDatabase.NAME)
                .addMigrations(*PaperloomDatabase.MIGRATIONS)
                .build()

        /** Recents DAO. */
        @Provides
        fun provideRecentFileDao(db: PaperloomDatabase): RecentFileDao = db.recentFileDao()

        /** Favourites DAO. */
        @Provides
        fun provideFavoriteDao(db: PaperloomDatabase): FavoriteDao = db.favoriteDao()

        /** Positions DAO. */
        @Provides
        fun provideReadingPositionDao(db: PaperloomDatabase): ReadingPositionDao = db.readingPositionDao()

        /**
         * The single settings DataStore. A corrupt file is replaced with empty preferences
         * (= defaults) instead of failing every read.
         */
        @Provides
        @Singleton
        fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { context.preferencesDataStoreFile(SETTINGS_FILE) }
            )

        private const val SETTINGS_FILE = "settings"
    }
}
