/** Loads and manages the private Trash screen. */
package com.paperloom.pdf.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.file.TrashRepository
import com.paperloom.pdf.core.domain.file.TrashedPdf
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** User-visible Trash state. Entry names are redacted by the domain model. */
internal data class TrashState(
    val entries: List<TrashedPdf> = emptyList(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val notice: Int? = null,
    val error: AppError? = null,
    val nowMillis: Long = 0L
)

/** Serializes explicit recovery and permanent removal actions. */
@HiltViewModel
internal class TrashViewModel @Inject constructor(
    private val trash: TrashRepository,
    private val time: TimeSource
) : ViewModel() {
    private val mutable = MutableStateFlow(TrashState())
    /** State exposed to the Trash destination. */
    val state = mutable.asStateFlow()

    /** Reloads after expiry or when the destination returns to the foreground. */
    fun refresh() = perform(null) { AppResult.Success(Unit) }

    /** Copies [id] to Downloads/Paperloom. */
    fun restore(id: String) = perform(R.string.batch_d_restored) { trash.restore(id) }

    /** Leaves the recovery copy in Trash if Android denies legacy storage access. */
    fun restoreDenied() {
        mutable.update { it.copy(notice = R.string.batch_d_restore_permission) }
    }

    /** Permanently empties Trash after the UI confirms. */
    fun empty() = perform(R.string.batch_d_trash_emptied) { trash.empty() }

    private fun perform(success: Int?, change: suspend () -> AppResult<*>) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, error = null, notice = null) }
        viewModelScope.launch {
            val action = change()
            val listing = trash.entries()
            val error = (action as? AppResult.Failure)?.error ?: (listing as? AppResult.Failure)?.error
            mutable.update { current ->
                current.copy(
                    entries = (listing as? AppResult.Success)?.value ?: current.entries,
                    busy = false,
                    loading = false,
                    notice = success.takeIf { action is AppResult.Success },
                    error = error,
                    nowMillis = time.nowMillis()
                )
            }
        }
    }
}
