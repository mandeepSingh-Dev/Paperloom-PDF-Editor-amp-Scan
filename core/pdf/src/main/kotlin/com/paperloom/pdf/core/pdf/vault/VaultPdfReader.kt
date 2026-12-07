/**
 * Secure vault preview bridge. PdfRenderer reads a private proxy descriptor, not a plaintext file.
 */
package com.paperloom.pdf.core.pdf.vault

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.system.ErrnoException
import android.system.OsConstants
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.domain.vault.VaultDocument
import com.paperloom.pdf.core.domain.vault.VaultRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Opens authenticated random-access PDFs for app-only vault previews.
 *
 * @param context obtains Android's storage service.
 * @param vault supplies session-bound PDF bytes.
 * @param dispatchers moves rendering I/O off the UI thread.
 */
class VaultPdfReader @Inject constructor(
    @ApplicationContext private val context: Context,
    private val vault: VaultRepository,
    private val dispatchers: DispatcherProvider
) {
    /** Opens the encrypted PDF at [id], or returns the catalogue error. */
    suspend fun open(id: UUID): AppResult<VaultPdfSession> = withContext(dispatchers.io) {
        vault.openDocument(id).flatMap { source ->
            runCatchingApp {
                val thread = HandlerThread("vault-pdf-io")
                var descriptor: ParcelFileDescriptor? = null
                try {
                    val service = context.getSystemService(StorageManager::class.java)
                        ?: throw IOException("PDF descriptor unavailable")
                    thread.start()
                    val opened = service.openProxyFileDescriptor(
                        ParcelFileDescriptor.MODE_READ_ONLY, VaultDescriptor(source), Handler(thread.looper)
                    )
                    descriptor = opened
                    val renderer = PdfRenderer(opened)
                    VaultPdfSession(renderer, source, thread, dispatchers)
                } catch (error: Throwable) {
                    runCatching { descriptor?.close() }
                    runCatching { source.close() }
                    thread.quitSafely()
                    throw error
                }
            }
        }.let { outcome ->
            if (outcome is AppResult.Failure && outcome.error.cause is SecurityException) {
                AppResult.Failure(AppError.PasswordRequired())
            } else {
                outcome
            }
        }
    }
}

/**
 * Owns a renderer and one private byte source. The caller must close it when leaving the viewer.
 *
 * @param renderer Android reader bound to the private proxy.
 * @param source encrypted session-bound byte source.
 * @param thread private descriptor callback executor.
 * @param dispatchers runs PdfRenderer off the UI thread.
 */
class VaultPdfSession internal constructor(
    private val renderer: PdfRenderer,
    private val source: VaultDocument,
    private val thread: HandlerThread,
    private val dispatchers: DispatcherProvider
) {
    /** Number of pages in the authenticated document. */
    val pageCount: Int = renderer.pageCount
    private val gate = Mutex()
    private var closed = false

    /** Renders just [index] in memory, with a bounded bitmap and no disk thumbnail cache. */
    suspend fun render(index: Int): AppResult<Bitmap> = withContext(dispatchers.io) {
        gate.withLock {
            runCatchingApp {
                check(!closed)
                check(source.size > 0) // Fail closed even when PdfRenderer already cached the page.
                renderer.openPage(index).use { page ->
                    val scale = minOf(MAX_WIDTH / page.width, MAX_HEIGHT / page.height)
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    try {
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        check(source.size > 0)
                        bitmap
                    } catch (error: Throwable) {
                        bitmap.recycle()
                        throw error
                    }
                }
            }
        }
    }

    /** Closes the proxy, its byte source and the dedicated callback thread. */
    suspend fun close(): Unit = withContext(dispatchers.io) {
        gate.withLock {
            if (!closed) {
                closed = true
                runCatching { renderer.close() }
                runCatching { source.close() }
                thread.quitSafely()
            }
        }
    }

    private companion object {
        const val MAX_WIDTH = 1440f
        const val MAX_HEIGHT = 2200f
    }
}

/** Forwards the platform's seek/read calls without sending vault plaintext through a provider. */
private class VaultDescriptor(private val source: VaultDocument) : ProxyFileDescriptorCallback() {
    override fun onGetSize(): Long = io("size") { source.size }

    override fun onRead(offset: Long, size: Int, data: ByteArray): Int =
        io("read") { source.readAt(offset, data, size) }

    override fun onRelease() {
        runCatching { source.close() }
    }

    private inline fun <T> io(operation: String, call: () -> T): T = try {
        call()
    } catch (error: IOException) {
        throw ErrnoException(operation, OsConstants.EIO, error)
    }
}
