/**
 * Result of a change to a file in shared storage that may need the user's OK first (`core:model`,
 * P5.3, ADR-002, BUILD_PLAN §9.2).
 *
 * Returned inside `AppResult` by `FileRepository.rename` and `FileRepository.delete`. Under
 * scoped storage, changing a file the app doesn't own needs a system confirmation dialog
 * (`MediaStore.createWriteRequest` / `createDeleteRequest`, or a `RecoverableSecurityException`
 * on Android 10). The repository can't show it, so it hands the request back as
 * [FileChange.NeedsConsent]; the screen launches it and the ViewModel continues. Pure Kotlin.
 */
package com.paperloom.pdf.core.model.file

/** Either the change happened, or the user must confirm it in a system dialog first. */
sealed interface FileChange<out T> {

    /**
     * The change is done.
     *
     * @property value what the change produced (e.g. the renamed document's ref).
     */
    data class Done<T>(val value: T) : FileChange<T>

    /**
     * Android wants the user to confirm the change.
     *
     * @property consent the system request to launch.
     */
    data class NeedsConsent(val consent: SystemConsent) : FileChange<Nothing>
}

/**
 * A system confirmation request.
 *
 * @property request an `android.content.IntentSender` (typed [Any] because this module is pure
 *   Kotlin). Launch it with `ActivityResultContracts.StartIntentSenderForResult`.
 * @property retryAfterGrant true when the operation must be called again after the user agrees
 *   (Android 10's one-off write grant, and every rename); false when the system performs the
 *   change itself on approval (Android 11+ `createDeleteRequest`).
 */
class SystemConsent(val request: Any, val retryAfterGrant: Boolean) {
    /** No user data inside, but the request object's own toString is noisy. */
    override fun toString(): String = "SystemConsent(retryAfterGrant=$retryAfterGrant)"
}
