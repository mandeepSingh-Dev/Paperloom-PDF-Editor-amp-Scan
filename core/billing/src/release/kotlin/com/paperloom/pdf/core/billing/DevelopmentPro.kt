/**
 * Release access uses verified ownership directly.
 */
package com.paperloom.pdf.core.billing

import com.paperloom.pdf.core.domain.billing.ProEntitlement
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** The release build exposes only the actual entitlement flow. */
internal object DevelopmentPro {
    /** Returns [verified] directly. [scope] is used by the debug source set. */
    @Suppress("UnusedParameter", "UNUSED_PARAMETER")
    fun observe(verified: StateFlow<ProEntitlement>, scope: CoroutineScope): StateFlow<ProEntitlement> = verified
}
