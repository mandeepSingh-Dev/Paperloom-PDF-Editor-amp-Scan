/**
 * Process-only Pro simulation for development builds.
 */
package com.paperloom.pdf.core.billing

import com.paperloom.pdf.core.domain.billing.ProEntitlement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Development switch for exercising Pro tools without ads or a purchase. */
object DevelopmentPro {
    private val overrideState = MutableStateFlow(false)

    /** Whether Pro is being simulated during this debug process. */
    val enabled: StateFlow<Boolean> = overrideState.asStateFlow()

    /** Turns development Pro simulation [enabled] or restores actual ownership. */
    fun setEnabled(enabled: Boolean) {
        overrideState.value = enabled
    }

    /**
     * Projects actual [verified] ownership into the access gates in the given [scope].
     * The verified billing state remains the source for purchases, Restore and persistence.
     */
    internal fun observe(verified: StateFlow<ProEntitlement>, scope: CoroutineScope): StateFlow<ProEntitlement> =
        combine(verified, enabled) { purchase, development ->
            if (development) purchase.copy(isPro = true, hasLoaded = true) else purchase
        }.stateIn(scope, SharingStarted.Eagerly, verified.value)
}
