/**
 * Offline entitlement cache (core:billing). Persists only the last verified Pro bit outside device backups.
 */
package com.paperloom.pdf.core.billing

import android.content.Context
import android.util.AtomicFile
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.errorOrNull
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.result.runCatchingApp
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.withContext

/**
 * Stores a device-local Pro bit. A missing or unreadable cache defaults to Free.
 *
 * @param context locates the no-backup directory.
 * @param dispatchers supplies IO for cache reads and writes.
 */
internal class EntitlementCache @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider
) {
    private val file by lazy { AtomicFile(File(context.noBackupFilesDir, CACHE_NAME)) }

    /** @return true only if the stored bit records verified Pro. */
    suspend fun read(): Boolean = withContext(dispatchers.io) {
        runCatchingApp { file.readFully().contentEquals(PRO_BYTES) }.getOrNull() ?: false
    }

    /** Records [isPro]. @return E05 if the device cannot update the cache, otherwise null. */
    suspend fun write(isPro: Boolean): AppError? = withContext(dispatchers.io) {
        val result = runCatchingApp {
            val stream = file.startWrite()
            var committed = false
            try {
                stream.write(if (isPro) PRO_BYTES else FREE_BYTES)
                file.finishWrite(stream)
                committed = true
            } finally {
                if (!committed) file.failWrite(stream)
            }
        }
        result.errorOrNull()?.let { AppError.WriteFailed() }
    }

    private companion object {
        const val CACHE_NAME = "play_pro_entitlement"
        val PRO_BYTES = byteArrayOf(1)
        val FREE_BYTES = byteArrayOf(0)
    }
}
