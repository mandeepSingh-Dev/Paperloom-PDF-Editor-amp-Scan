/**
 * Persistent annotation choices (core:model, P16.1).
 */
package com.paperloom.pdf.core.model.settings

/**
 * User choices shared across annotation sessions.
 * @property stamps custom single-line stamp wording.
 * @property recentColors opaque ARGB values in most-recent-first order.
 */
data class AnnotationPresets(val stamps: List<String> = emptyList(), val recentColors: List<Int> = emptyList()) {
    /** Keeps private stamp wording out of diagnostics. */
    override fun toString(): String = "AnnotationPresets(stamps=${stamps.size}, colors=${recentColors.size})"
}
