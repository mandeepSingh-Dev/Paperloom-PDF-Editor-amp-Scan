/**
 * Hilt bindings for the PDF engine (`core:pdf`, P4.1–P4.3, P4.6, P6.1, P6.5 search, P11.3 page
 * geometry, P11.4 annotation content, P11.5 annotation writer).
 *
 * Installed in the singleton component: one repository, renderer, temp-file manager and cache
 * pair per process. `DispatcherProvider` and `Logger` come from the app's modules.
 */
package com.paperloom.pdf.core.pdf.di

import android.app.ActivityManager
import android.content.Context
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.domain.annotation.AnnotationContentRepository
import com.paperloom.pdf.core.domain.annotation.AnnotationListRepository
import com.paperloom.pdf.core.domain.annotation.AnnotationWriterRepository
import com.paperloom.pdf.core.domain.annotation.PageGeometryRepository
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.pages.PageOpsRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.viewer.DocumentSearchRepository
import com.paperloom.pdf.core.domain.viewer.PdfLinkRepository
import com.paperloom.pdf.core.domain.viewer.PdfOutlineRepository
import com.paperloom.pdf.core.domain.viewer.ViewerRepository
import com.paperloom.pdf.core.pdf.PdfBoxRepository
import com.paperloom.pdf.core.pdf.annotation.PdfBoxAnnotationContentRepository
import com.paperloom.pdf.core.pdf.annotation.PdfBoxAnnotationList
import com.paperloom.pdf.core.pdf.annotation.PdfBoxPageGeometryRepository
import com.paperloom.pdf.core.pdf.annotation.write.PdfBoxAnnotationWriterRepository
import com.paperloom.pdf.core.pdf.cache.BitmapMemoryCache
import com.paperloom.pdf.core.pdf.cache.ThumbnailDiskCache
import com.paperloom.pdf.core.pdf.link.PdfBoxLinkRepository
import com.paperloom.pdf.core.pdf.outline.PdfBoxOutlineRepository
import com.paperloom.pdf.core.pdf.pages.PdfBoxPageOpsRepository
import com.paperloom.pdf.core.pdf.render.PageRenderer
import com.paperloom.pdf.core.pdf.render.PlatformPageRenderer
import com.paperloom.pdf.core.pdf.render.SessionViewerRepository
import com.paperloom.pdf.core.pdf.search.PdfBoxDocumentSearchRepository
import com.paperloom.pdf.core.pdf.temp.CacheTempFileManager
import com.paperloom.pdf.core.pdf.temp.StatFsStorageSpace
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

/** Binds the PDF engine interfaces to their PdfBox / platform implementations. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class PdfModule {

    /** PdfBox-backed structure operations. */
    @Binds
    @Singleton
    abstract fun bindPdfRepository(impl: PdfBoxRepository): PdfRepository

    /** PdfBox-backed page operations (P4.6). */
    @Binds
    @Singleton
    abstract fun bindPageOpsRepository(impl: PdfBoxPageOpsRepository): PageOpsRepository

    /** Platform `PdfRenderer`-backed page rendering. */
    @Binds
    @Singleton
    abstract fun bindPageRenderer(impl: PlatformPageRenderer): PageRenderer

    /** Viewer sessions over the shared `RenderSessionCache` (P6.1). */
    @Binds
    @Singleton
    abstract fun bindViewerRepository(impl: SessionViewerRepository): ViewerRepository

    /** PdfBox text search for the viewer (P6.5). */
    @Binds
    @Singleton
    abstract fun bindDocumentSearchRepository(impl: PdfBoxDocumentSearchRepository): DocumentSearchRepository

    /** One-page PDF link annotations for the Viewer. */
    @Binds
    abstract fun bindPdfLinks(impl: PdfBoxLinkRepository): PdfLinkRepository

    /** Embedded document outline for the Viewer. */
    @Binds
    abstract fun bindPdfOutline(impl: PdfBoxOutlineRepository): PdfOutlineRepository

    /** PdfBox crop box + rotation reader for the Annotate screen (P11.3). */
    @Binds
    @Singleton
    abstract fun bindPageGeometryRepository(impl: PdfBoxPageGeometryRepository): PageGeometryRepository

    /** Character boxes (text markup) and picture sizes (image annotations) for Annotate (P11.4). */
    @Binds
    @Singleton
    abstract fun bindAnnotationContentRepository(impl: PdfBoxAnnotationContentRepository): AnnotationContentRepository

    /** Reads existing PDF annotation metadata. */
    @Binds
    abstract fun bindAnnotationList(impl: PdfBoxAnnotationList): AnnotationListRepository

    /** Writes Annotate's annotations into a copy of the PDF, with appearance streams (P11.5). */
    @Binds
    @Singleton
    abstract fun bindAnnotationWriterRepository(impl: PdfBoxAnnotationWriterRepository): AnnotationWriterRepository

    /** Providers for classes that need construction parameters. */
    companion object {

        /** Process-wide bitmap cache sized from the heap limit. */
        @Provides
        @Singleton
        fun provideBitmapMemoryCache(@ApplicationContext context: Context): BitmapMemoryCache {
            val activityManager = context.getSystemService(ActivityManager::class.java)
            val lowRam = activityManager?.isLowRamDevice == true
            return BitmapMemoryCache(BitmapMemoryCache.sizeFor(Runtime.getRuntime().maxMemory(), lowRam))
        }

        /** Thumbnail cache in `<cacheDir>/paperloom-thumbs`. */
        @Provides
        @Singleton
        fun provideThumbnailDiskCache(@ApplicationContext context: Context): ThumbnailDiskCache =
            ThumbnailDiskCache(File(context.cacheDir, ThumbnailDiskCache.DIR_NAME))

        /** Job folders in `<cacheDir>/paperloom-temp`; thumbnails are purged on low storage. */
        @Provides
        @Singleton
        fun provideTempFileManager(
            @ApplicationContext context: Context,
            thumbnails: ThumbnailDiskCache,
            dispatchers: DispatcherProvider,
            logger: Logger
        ): TempFileManager = CacheTempFileManager(
            root = File(context.cacheDir, CacheTempFileManager.ROOT_DIR_NAME),
            storage = StatFsStorageSpace(context.cacheDir),
            purgeableDirectories = listOf(thumbnails.directory),
            dispatchers = dispatchers,
            logger = logger
        )
    }
}
