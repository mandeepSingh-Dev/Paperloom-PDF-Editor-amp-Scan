/** Owns the activity-scoped app-entry session and pending authentication. */
package com.paperloom.pdf.applock

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.result.AppResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** App gate state while policy loads, while locked, or after authentication. */
internal data class AppLockState(
    val policy: AppLockPolicy? = null,
    val locked: Boolean = true,
    val busy: Boolean = false,
    val error: AppLockError? = null,
    val request: AppLockRequest? = null
)

/** Action awaiting proof from Android. */
internal enum class AppLockRequest { Unlock, Enable, Disable }

/** Failure contexts displayed without exposing platform exception text. */
internal enum class AppLockError { Read, Save, Authentication, NoCredential }

/** Tracks away time with a monotonic clock and starts every new process locked when enabled. */
@HiltViewModel
internal class AppLockViewModel @Inject constructor(private val store: AppLockStore) : ViewModel() {
    private val mutable = MutableStateFlow(AppLockState())
    /** State observed by the startup host, task window and settings. */
    val state = mutable.asStateFlow()
    private var stoppedAt: Long? = null

    init {
        load()
    }

    /** Reloads saved policy after a startup error. */
    fun load() {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            mutable.value = when (val result = store.read()) {
                is AppResult.Success -> AppLockState(policy = result.value, locked = result.value.enabled)
                is AppResult.Failure -> AppLockState(error = AppLockError.Read)
            }
        }
    }

    /** Checks elapsed background time before allowing the activity to display content. */
    fun onStart() {
        val since = stoppedAt
        stoppedAt = null
        val policy = mutable.value.policy
        if (policy?.enabled == true && since != null) {
            if (SystemClock.elapsedRealtime() - since >= policy.delay.millis) mutable.update { it.copy(locked = true) }
        }
    }

    /** Starts the away timer and locks immediately for the zero-delay policy. */
    fun onStop() {
        stoppedAt = SystemClock.elapsedRealtime()
        if (mutable.value.policy?.let { it.enabled && it.delay == AppLockDelay.Immediate } == true) {
            mutable.update { it.copy(locked = true) }
        }
    }

    /** Starts one authentication attempt. */
    fun begin(request: AppLockRequest): Boolean {
        val current = mutable.value
        val policy = current.policy ?: return false
        val allowed = when (request) {
            AppLockRequest.Unlock -> current.locked
            AppLockRequest.Enable -> !current.locked && !policy.enabled
            AppLockRequest.Disable -> !current.locked && policy.enabled
        }
        if (!allowed || current.busy || current.request != null) return false
        mutable.value = current.copy(request = request, error = null)
        return true
    }

    /** Consumes the pending attempt once and applies an Android-confirmed result. */
    fun finish(request: AppLockRequest, success: Boolean, error: AppLockError? = null) {
        val current = mutable.value
        val policy = current.policy ?: return
        if (current.request != request) return
        mutable.value = current.copy(request = null, error = error)
        if (!success) return
        when (request) {
            AppLockRequest.Unlock -> {
                // Android can deliver credential confirmation before our activity starts again.
                stoppedAt = null
                mutable.update { it.copy(locked = false) }
            }
            AppLockRequest.Enable -> save(policy.copy(enabled = true, hideRecents = true))
            AppLockRequest.Disable -> save(policy.copy(enabled = false))
        }
    }

    /** Applies a policy-only change while the app is unlocked. */
    fun updatePolicy(policy: AppLockPolicy) {
        val current = mutable.value
        if (!current.locked && !current.busy && current.request == null && current.policy?.enabled == policy.enabled) {
            save(policy)
        }
    }

    private fun save(policy: AppLockPolicy) {
        val wasEnabled = mutable.value.policy?.enabled == true
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            when (store.write(policy)) {
                is AppResult.Success -> mutable.update { current ->
                    val away = stoppedAt?.let { SystemClock.elapsedRealtime() - it >= policy.delay.millis } == true
                    val locked = policy.enabled && (away || (wasEnabled && current.locked))
                    current.copy(policy = policy, locked = locked, busy = false)
                }
                is AppResult.Failure -> mutable.update { it.copy(busy = false, error = AppLockError.Save) }
            }
        }
    }
}
