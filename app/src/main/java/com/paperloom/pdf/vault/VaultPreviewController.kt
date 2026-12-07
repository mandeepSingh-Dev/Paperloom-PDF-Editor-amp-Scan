/** Owns the app-layer in-memory preview for one encrypted vault document. */
package com.paperloom.pdf.vault

import android.graphics.Bitmap
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.vault.VaultEntry
import com.paperloom.pdf.core.pdf.vault.VaultPdfReader
import com.paperloom.pdf.core.pdf.vault.VaultPdfSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class VaultPreview(
    val entry: VaultEntry,
    val page: Int = 0,
    val pages: Int = 0,
    val bitmap: Bitmap? = null,
    val error: Int? = null
)

/** Closes abandoned renderers and rejects pages from earlier preview requests. */
internal class VaultPreviewController(
    private val pdfReader: VaultPdfReader,
    private val scope: CoroutineScope,
    private val cleanup: CoroutineScope,
    private val available: () -> Boolean,
    private val expired: () -> Boolean,
    private val touch: () -> Unit
) {
    private val mutableState = MutableStateFlow<VaultPreview?>(null)
    val state = mutableState.asStateFlow()
    private var job: Job? = null
    private var generation = 0L
    private var reader: VaultPdfSession? = null

    fun open(entry: VaultEntry) {
        if (!available()) return
        touch()
        closePreview()
        mutableState.value = VaultPreview(entry)
        val ticket = generation
        job = scope.launch {
            withContext<Unit>(NonCancellable) {
                when (val result = pdfReader.open(entry.id)) {
                    is AppResult.Success -> {
                        if (ticket == generation && !expired()) {
                            reader = result.value
                            mutableState.value = VaultPreview(entry, pages = result.value.pageCount)
                        } else {
                            result.value.close()
                        }
                    }
                    is AppResult.Failure -> if (ticket == generation) {
                        val message = if (result.error is AppError.PasswordRequired) {
                            R.string.vault_preview_password
                        } else {
                            R.string.vault_preview_failed
                        }
                        previewError(entry, message)
                    }
                }
            }
            if (ticket == generation) reader?.let { renderPage(it, entry, 0) }
        }
    }

    fun changePage(delta: Int) {
        val preview = mutableState.value ?: return
        val session = reader ?: return
        val page = preview.page + delta
        if (page !in 0 until session.pageCount || expired()) return
        touch()
        job?.cancel()
        job = scope.launch { renderPage(session, preview.entry, page) }
    }

    fun closePreview() {
        generation++
        job?.cancel()
        job = null
        reader?.let { previous -> cleanup.launch { previous.close() } }
        reader = null
        mutableState.value = null
    }

    private suspend fun renderPage(session: VaultPdfSession, entry: VaultEntry, page: Int) {
        if (session !== reader || expired() || session.pageCount == 0) {
            if (session.pageCount == 0) previewError(entry, R.string.vault_preview_failed)
            return
        }
        mutableState.value = VaultPreview(entry, page, session.pageCount)
        when (val result = session.render(page)) {
            is AppResult.Success -> if (reader === session && !expired()) {
                mutableState.value = VaultPreview(entry, page, session.pageCount, result.value)
            }
            is AppResult.Failure -> previewError(entry, R.string.vault_preview_failed)
        }
    }

    private fun previewError(entry: VaultEntry, message: Int) {
        mutableState.update { current ->
            if (current?.entry?.id == entry.id) current.copy(error = message) else current
        }
    }

}
