/**
 * Size estimates for the Compress screen (`core:model`, P9.1, Phase 9).
 *
 * `CompressRepository.estimate` (`core:domain`, implemented in `core:pdf`) samples the file's
 * biggest images, squeezes them at each [CompressLevel] and scales the saving up to the whole
 * file. The Compress screen shows the result next to each level ("~8.4 MB") and uses
 * [levelFor] to pick a starting level for the "Fit an upload limit" chips. Estimates only: the
 * real result can differ a little (the screen says so). Pure Kotlin.
 */
package com.paperloom.pdf.core.model.tool

/**
 * Estimated output sizes.
 *
 * @property fileBytes the file's current size in bytes.
 * @property estimates estimated output size per level, never above [fileBytes].
 */
data class CompressEstimate(val fileBytes: Long, val estimates: Map<CompressLevel, Long>) {

    /** @return the estimated size for [level], or [fileBytes] when that level wasn't estimated. */
    fun estimatedBytes(level: CompressLevel): Long = estimates[level]?.coerceAtMost(fileBytes) ?: fileBytes

    /**
     * True when [level] is expected to save almost nothing (at most [LITTLE_SAVING_SHARE] of the
     * file), e.g. a text-only PDF; the screen then says "Little saving" instead of a size.
     */
    fun isLittleSaving(level: CompressLevel): Boolean =
        fileBytes <= 0 || estimatedBytes(level) >= fileBytes * (1 - LITTLE_SAVING_SHARE)

    /**
     * The gentlest level expected to fit [targetBytes].
     *
     * @return that level, or [CompressLevel.Extreme] when none is expected to fit (the processor
     *   then keeps going stronger on its own).
     */
    fun levelFor(targetBytes: Long): CompressLevel =
        CompressLevel.entries.firstOrNull { estimatedBytes(it) <= targetBytes } ?: CompressLevel.Extreme

    /** Shared values. */
    companion object {
        /** Savings below 3 % count as "little saving". */
        const val LITTLE_SAVING_SHARE = 0.03
    }
}
