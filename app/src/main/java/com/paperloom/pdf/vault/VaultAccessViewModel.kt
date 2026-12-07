/**
 * Drives the masked PIN setup, unlock, biometrics and one-time recovery flow.
 */
package com.paperloom.pdf.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.vault.VaultAuthRepository
import com.paperloom.pdf.core.domain.vault.VaultRecoveryCode
import com.paperloom.pdf.core.domain.vault.VaultSession
import com.paperloom.pdf.core.ui.error.toUiMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Keeps transient secrets in process memory and never puts them in a SavedStateHandle.
 *
 * @param auth secure authentication repository.
 * @param session holds the process-local authorization gate.
 */
@HiltViewModel
internal class VaultAccessViewModel @Inject constructor(
    private val auth: VaultAuthRepository,
    private val session: VaultSession
) : ViewModel() {
    private val mutableState = MutableStateFlow(VaultAccessState())
    private val pin = VaultPinDraft()
    private var operation: Job? = null
    private var offerAfterCode = false
    private var biometricEnrollment = false

    /** Safe screen state observed by Compose. */
    val state = mutableState.asStateFlow()

    init {
        load()
    }

    /** Dispatches keypad, recovery, timer and Android biometric events. */
    fun onEvent(event: VaultAccessEvent) {
        when (event) {
            VaultAccessEvent.Lock -> lock()
            VaultAccessEvent.Tick -> mutableState.update { current ->
                current.copy(status = current.status.copy(
                    retryAfterSeconds = (current.status.retryAfterSeconds - 1).coerceAtLeast(0),
                    recoveryRetryAfterSeconds = (current.status.recoveryRetryAfterSeconds - 1).coerceAtLeast(0)
                ))
            }
            is VaultAccessEvent.CompleteBiometric, is VaultAccessEvent.CancelBiometric,
            is VaultAccessEvent.BeginBiometric -> biometric(event)
            else -> if (!state.value.busy) edit(event)
        }
    }

    /** Drops transient secrets, invalidates requests and returns to the locked screen. */
    fun lock() {
        session.lock()
        pin.clear()
        operation?.cancel()
        mutableState.value = VaultAccessState()
        load()
    }

    override fun onCleared() {
        session.lock()
        pin.clear()
        mutableState.value = VaultAccessState()
        super.onCleared()
    }

    /** Loads only configured modes and deadlines. */
    private fun load() {
        operation = viewModelScope.launch {
            when (val result = auth.status()) {
                is AppResult.Success -> {
                    val status = result.value
                    val stage = if (status.pinLength == 0) VaultStage.ChoosePin else VaultStage.Unlock
                    mutableState.value = VaultAccessState(
                        stage = stage,
                        pinLength = status.pinLength.takeIf { it > 0 } ?: DEFAULT_PIN_LENGTH,
                        status = status
                    )
                }
                is AppResult.Failure -> mutableState.value = VaultAccessState(
                    stage = VaultStage.Unavailable,
                    error = result.error.toUiMessage().body
                )
            }
        }
    }

    /** Reduces actions which do not require the Android prompt. */
    private fun edit(event: VaultAccessEvent) {
        val current = state.value
        when (event) {
            is VaultAccessEvent.Digit -> {
                pin.add(event.digit, current.pinLength)
                mutableState.update { it.copy(enteredDots = pin.size, error = null) }
            }
            VaultAccessEvent.Delete -> {
                pin.delete()
                mutableState.update { it.copy(enteredDots = pin.size, error = null) }
            }
            VaultAccessEvent.SwitchLength -> {
                pin.clear()
                mutableState.update { it.copy(pinLength = if (it.pinLength == 4) 6 else 4, enteredDots = 0) }
            }
            VaultAccessEvent.Continue -> advance(current)
            VaultAccessEvent.Recover -> {
                pin.clear()
                mutableState.update { it.copy(stage = VaultStage.RecoveryInput, enteredDots = 0, error = null) }
            }
            is VaultAccessEvent.RecoveryText -> mutableState.update {
                it.copy(recoveryInput = event.value.take(MAX_RECOVERY_INPUT), error = null)
            }
            VaultAccessEvent.UsePinOnly -> mutableState.update { it.copy(stage = VaultStage.Unlocked) }
            VaultAccessEvent.ReplaceCode -> runAction {
                when (val result = auth.replaceRecoveryCode()) {
                    is AppResult.Success -> displayCode(result.value, offerBiometric = false)
                    is AppResult.Failure -> showFailure(result)
                }
            }
            else -> Unit
        }
    }

    /** Advances keypad confirmation, recovery and post-setup steps. */
    private fun advance(current: VaultAccessState) {
        when (current.stage) {
            VaultStage.ChoosePin, VaultStage.RecoveryPin -> if (current.pinReady) {
                pin.firstEntry()
                val next = if (current.stage == VaultStage.ChoosePin) {
                    VaultStage.ConfirmPin
                } else {
                    VaultStage.RecoveryConfirm
                }
                mutableState.update { it.copy(stage = next, enteredDots = 0, error = null) }
            }
            VaultStage.ConfirmPin, VaultStage.RecoveryConfirm -> if (current.pinReady) confirmPin(current)
            VaultStage.Unlock -> if (current.pinReady) {
                val entered = pin.take()
                runAction {
                    when (val result = auth.unlock(entered)) {
                        is AppResult.Success -> mutableState.update {
                            it.copy(
                                stage = VaultStage.Unlocked, managesCredentials = true, enteredDots = 0, error = null
                            )
                        }
                        is AppResult.Failure -> showFailure(result)
                    }
                }
            }
            VaultStage.RecoveryInput -> if (current.recoveryReady) {
                mutableState.update { it.copy(stage = VaultStage.RecoveryPin, enteredDots = 0, error = null) }
            }
            VaultStage.RecoveryDisplay -> {
                val next = if (offerAfterCode) VaultStage.OfferBiometric else VaultStage.Unlocked
                mutableState.update { it.copy(stage = next, recoveryCode = null) }
            }
            VaultStage.Unavailable -> {
                mutableState.value = VaultAccessState()
                load()
            }
            else -> Unit
        }
    }

    /** Applies a confirmed PIN or a recovery reset without retaining the original PIN. */
    private fun confirmPin(current: VaultAccessState) {
        val replacement = pin.confirm()
        val recovering = current.stage == VaultStage.RecoveryConfirm
        if (replacement == null) {
            val previous = if (recovering) VaultStage.RecoveryPin else VaultStage.ChoosePin
            mutableState.update {
                it.copy(stage = previous, enteredDots = 0, error = UiText.Resource(R.string.vault_pin_mismatch))
            }
            return
        }
        runAction {
            val result = if (recovering) auth.recover(current.recoveryInput, replacement) else auth.setup(replacement)
            when (result) {
                is AppResult.Success -> displayCode(result.value, offerBiometric = true)
                is AppResult.Failure -> {
                    val previous = if (recovering) VaultStage.RecoveryInput else VaultStage.ChoosePin
                    mutableState.update { it.copy(stage = previous, recoveryInput = "") }
                    showFailure(result)
                }
            }
        }
    }

    /** Handles system authentication without treating a callback alone as proof. */
    private fun biometric(event: VaultAccessEvent) {
        val request = state.value.biometric
        when (event) {
            is VaultAccessEvent.BeginBiometric -> if (!state.value.busy && request == null) {
                runAction {
                    when (val result = auth.beginBiometric(event.enroll)) {
                        is AppResult.Success -> {
                            biometricEnrollment = event.enroll
                            mutableState.update { it.copy(biometric = result.value, error = null) }
                        }
                        is AppResult.Failure -> showFailure(result)
                    }
                }
            }
            is VaultAccessEvent.CompleteBiometric -> if (request === event.request && !state.value.busy) {
                runAction {
                    val result = auth.finishBiometric(event.request, event.cipher)
                    mutableState.update { it.copy(biometric = null) }
                    when (result) {
                        is AppResult.Success -> mutableState.update {
                            val status = if (biometricEnrollment) it.status.copy(biometricEnabled = true) else it.status
                            it.copy(
                                stage = VaultStage.Unlocked, managesCredentials = biometricEnrollment, status = status
                            )
                        }
                        is AppResult.Failure -> showFailure(result)
                    }
                }
            }
            is VaultAccessEvent.CancelBiometric -> if (request === event.request && !state.value.busy) {
                runAction {
                    auth.cancelBiometric(event.request)
                    mutableState.update {
                        val error = if (event.showError) UiText.Resource(R.string.vault_bio_unavailable) else null
                        it.copy(biometric = null, error = error)
                    }
                }
            }
            else -> Unit
        }
    }

    /** Shows newly generated [code] once and clears all keypad and recovery inputs. */
    private fun displayCode(code: VaultRecoveryCode, offerBiometric: Boolean) {
        pin.clear()
        offerAfterCode = offerBiometric
        mutableState.update {
            it.copy(
                stage = VaultStage.RecoveryDisplay,
                enteredDots = 0,
                recoveryInput = "",
                recoveryCode = code,
                managesCredentials = true,
                error = null,
                status = if (offerBiometric) it.status.copy(biometricEnabled = false) else it.status
            )
        }
    }

    /** Runs one protected [action] at a time without a duplicate tap starting a second job. */
    private fun runAction(action: suspend () -> Unit) {
        mutableState.update { it.copy(busy = true) }
        operation = viewModelScope.launch {
            try {
                action()
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    /** Reads persisted retry information before showing the factor-specific [failure]. */
    private suspend fun showFailure(failure: AppResult.Failure) {
        val refreshed = auth.status()
        mutableState.update {
            val status = (refreshed as? AppResult.Success)?.value ?: it.status
            it.copy(enteredDots = 0, status = status, error = failure.error.toUiMessage().body)
        }
    }

    private companion object {
        const val DEFAULT_PIN_LENGTH = 4
        const val MAX_RECOVERY_INPUT = 128
    }
}
