package com.paperloom.pdf.vault

import android.content.IntentSender
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.vault.VaultExports
import com.paperloom.pdf.core.domain.vault.VaultRepository
import com.paperloom.pdf.core.model.file.FileChange
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.vault.VaultEntry
import com.paperloom.pdf.core.pdf.vault.VaultPdfReader
import com.paperloom.pdf.core.pdf.vault.VaultPdfSession
import com.paperloom.pdf.di.ApplicationScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class VaultWorkspaceState(
    val entries: List<VaultEntry> = emptyList(),
    val busy: Boolean = false,
    val notice: Int? = null,
    val preview: VaultPreview? = null
)

internal data class VaultPreview(
    val entry: VaultEntry,
    val page: Int = 0,
    val pages: Int = 0,
    val bitmap: Bitmap? = null,
    val error: Int? = null
)

private data class PendingDelete(val ref: PdfDocumentRef, val retry: Boolean)

/** Owns temporary UI state, transfers and the renderer for one unlocked visit. */
@HiltViewModel
internal class VaultWorkspaceViewModel @Inject constructor(
    private val vault: VaultRepository,
    private val exports: VaultExports,
    private val pdfReader: VaultPdfReader,
    private val files: FileRepository,
    private val sharing: VaultSharing,
    @ApplicationScope private val cleanup: CoroutineScope
) : ViewModel() {
    private val mutableState = MutableStateFlow(VaultWorkspaceState())
    val state = mutableState.asStateFlow()
    private var active = false
    private var lastInteraction = 0L
    private var operation: Job? = null
    private var previewJob: Job? = null
    private var reader: VaultPdfSession? = null
    private var exportEntry: VaultEntry? = null
    private var pendingDelete: PendingDelete? = null
    private var pickerOpen = false
    private var incomingHandled = false

    fun activate() {
        if (active) return
        active = true
        touch()
        refresh()
    }

    fun touch() {
        if (active) lastInteraction = SystemClock.elapsedRealtime()
    }

    fun expired(): Boolean = active && SystemClock.elapsedRealtime() - lastInteraction >= 60_000L

    fun hasSystemRequest(): Boolean = pickerOpen || exportEntry != null || pendingDelete != null

    fun takeIncoming(source: String?): PdfDocumentRef? {
        if (!active || incomingHandled || source == null) return null
        incomingHandled = true
        return PdfDocumentRef(source)
    }

    fun clear() {
        active = false
        operation?.cancel()
        operation = null
        closePreview()
        exportEntry = null
        pendingDelete = null
        pickerOpen = false
        mutableState.value = VaultWorkspaceState()
    }

    fun beginPicker(): Boolean {
        if (!available()) return false
        touch()
        pickerOpen = true
        return true
    }

    fun receiveImports(uris: List<Uri>) {
        val expected = pickerOpen
        pickerOpen = false
        if (expected && uris.isNotEmpty()) importFiles(uris.map { PdfDocumentRef(it.toString()) })
    }

    fun refresh() = runOperation { reload() }

    fun importFiles(
        refs: List<PdfDocumentRef>,
        askDelete: ((IntentSender) -> Unit)? = null
    ) = runOperation {
        var failed = 0
        for (ref in refs) {
            when (vault.addCopy(ref)) {
                is AppResult.Success -> if (askDelete != null) deleteOriginal(ref, askDelete)
                is AppResult.Failure -> failed++
            }
        }
        if (failed > 0) notice(if (failed == refs.size) R.string.vault_import_failed else R.string.vault_import_partial)
        if (failed == 0 && askDelete == null) notice(R.string.vault_import_done)
        reload()
    }

    private suspend fun deleteOriginal(ref: PdfDocumentRef, askDelete: ((IntentSender) -> Unit)? = null) {
        val change = (files.delete(ref) as? AppResult.Success)?.value
        when (change) {
            is FileChange.Done -> notice(R.string.vault_move_done)
            is FileChange.NeedsConsent -> {
                val sender = change.consent.request as? IntentSender
                if (sender != null && askDelete != null && !expired()) {
                    pendingDelete = PendingDelete(ref, change.consent.retryAfterGrant)
                    askDelete(sender)
                } else {
                    notice(R.string.vault_original_kept)
                }
            }
            null -> notice(R.string.vault_original_kept)
        }
    }

    fun receiveDelete(granted: Boolean) {
        val pending = pendingDelete ?: return
        pendingDelete = null
        if (!active || expired()) return
        touch()
        when {
            !granted -> notice(R.string.vault_original_kept)
            pending.retry -> {
                // The import may still be refreshing the list when Android returns.
                val previous = operation
                viewModelScope.launch {
                    previous?.join()
                    runOperation { deleteOriginal(pending.ref) }
                }
            }
            else -> notice(R.string.vault_move_done)
        }
    }

    fun beginExport(entry: VaultEntry): Boolean {
        if (!available()) return false
        touch()
        exportEntry = entry
        return true
    }

    fun receiveExport(uri: Uri?) {
        val entry = exportEntry
        exportEntry = null
        if (uri == null) return
        val target = PdfDocumentRef(uri.toString())
        if (entry == null || !available()) {
            cleanup.launch { exports.discard(target) }
            return
        }
        runOperation {
            val message = when (exports.export(entry.id, target)) {
                is AppResult.Success -> when (vault.remove(entry.id)) {
                    is AppResult.Success -> R.string.vault_export_done
                    is AppResult.Failure -> R.string.vault_export_copy_kept
                }
                is AppResult.Failure -> R.string.vault_export_failed
            }
            notice(message)
            reload()
        }
    }

    fun share(entry: VaultEntry, launch: (String) -> Unit) = runOperation {
        when (val result = sharing.prepare(entry.id)) {
            is AppResult.Success -> if (active && !expired()) launch(result.value)
            is AppResult.Failure -> notice(R.string.vault_share_failed)
        }
    }

    fun notice(message: Int) {
        if (active) mutableState.update { it.copy(notice = message) }
    }

    fun open(entry: VaultEntry) {
        if (!available()) return
        touch()
        closePreview()
        mutableState.update { it.copy(preview = VaultPreview(entry)) }
        previewJob = viewModelScope.launch {
            withContext(NonCancellable) {
                when (val result = pdfReader.open(entry.id)) {
                    is AppResult.Success -> {
                        if (active && mutableState.value.preview?.entry?.id == entry.id && reader == null) {
                            reader = result.value
                            mutableState.update { it.copy(preview = VaultPreview(entry, pages = result.value.pageCount)) }
                        } else {
                            result.value.close()
                        }
                    }
                    is AppResult.Failure -> previewError(entry, R.string.vault_preview_failed)
                }
            }
            val session = reader ?: return@launch
            renderPage(session, entry, 0)
        }
    }

    fun changePage(delta: Int) {
        val preview = mutableState.value.preview ?: return
        val session = reader ?: return
        val page = preview.page + delta
        if (page !in 0 until session.pageCount || expired()) return
        touch()
        previewJob?.cancel()
        previewJob = viewModelScope.launch { renderPage(session, preview.entry, page) }
    }

    fun closePreview() {
        previewJob?.cancel()
        previewJob = null
        reader?.let { previous -> cleanup.launch { previous.close() } }
        reader = null
        mutableState.update { it.copy(preview = null) }
    }

    private suspend fun renderPage(session: VaultPdfSession, entry: VaultEntry, page: Int) {
        if (session !== reader || expired() || session.pageCount == 0) {
            if (session.pageCount == 0) previewError(entry, R.string.vault_preview_failed)
            return
        }
        mutableState.update { it.copy(preview = VaultPreview(entry, page, session.pageCount)) }
        when (val result = session.render(page)) {
            is AppResult.Success -> if (reader === session && !expired()) {
                mutableState.update { it.copy(preview = VaultPreview(entry, page, session.pageCount, result.value)) }
            }
            is AppResult.Failure -> previewError(entry, R.string.vault_preview_failed)
        }
    }

    private fun previewError(entry: VaultEntry, message: Int) {
        mutableState.update { current ->
            val preview = current.preview
            if (preview?.entry?.id == entry.id) current.copy(preview = preview.copy(error = message)) else current
        }
    }

    private fun available(): Boolean = active && !expired() && !mutableState.value.busy && !hasSystemRequest()

    private fun runOperation(block: suspend () -> Unit) {
        if (!available()) return
        touch()
        mutableState.update { it.copy(busy = true, notice = null) }
        operation = viewModelScope.launch {
            try {
                block()
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    private suspend fun reload() {
        when (val result = vault.entries()) {
            is AppResult.Success -> mutableState.update { it.copy(entries = result.value) }
            is AppResult.Failure -> notice(R.string.vault_list_failed)
        }
    }

    override fun onCleared() {
        clear()
        super.onCleared()
    }
}
