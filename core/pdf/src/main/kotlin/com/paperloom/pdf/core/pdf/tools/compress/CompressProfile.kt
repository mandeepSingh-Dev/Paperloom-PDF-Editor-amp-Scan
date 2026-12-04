/**
 * How hard each Compress level squeezes images (`core:pdf`, P9.1, Phase 9).
 *
 * A profile caps image resolution relative to the page (dots per inch of the page's long side)
 * and sets the JPEG quality. Shared by [ImageRecompressor] (the real work in `CompressProcessor`)
 * and `PdfBoxCompressRepository` (the screen's estimates), so the estimate and the result use the
 * same numbers.
 */
package com.paperloom.pdf.core.pdf.tools.compress

import com.paperloom.pdf.core.model.tool.CompressLevel

/**
 * One compression strength.
 *
 * @property maxDpi images sharper than this (measured against the page's long side) are scaled
 *   down to it.
 * @property jpegQuality JPEG quality 0–100 for re-encoded images.
 * @property reencodeUnscaled true re-encodes images that are already small enough too (lossy);
 *   false (Light) only touches images it scales down, so screenshots and line art stay crisp.
 */
internal data class CompressProfile(val maxDpi: Int, val jpegQuality: Int, val reencodeUnscaled: Boolean) {

    /** The profiles of the three levels and the extra steps for upload limits. */
    companion object {
        /** Light: "Best quality, small saving". */
        val LIGHT = CompressProfile(maxDpi = 200, jpegQuality = 85, reencodeUnscaled = false)

        /** Balanced: "Sharp text, lighter images" (150 dpi keeps scans readable on paper). */
        val BALANCED = CompressProfile(maxDpi = 150, jpegQuality = 70, reencodeUnscaled = true)

        /** Extreme: "Smallest file, softer images" (still readable on a phone screen). */
        val EXTREME = CompressProfile(maxDpi = 110, jpegQuality = 50, reencodeUnscaled = true)

        /**
         * Used only to reach an upload limit ("Under 1 MB") when Extreme isn't enough: screen
         * resolution and lower quality. Never offered as a level of its own.
         */
        private val BEYOND_EXTREME = listOf(
            CompressProfile(maxDpi = 90, jpegQuality = 40, reencodeUnscaled = true),
            CompressProfile(maxDpi = 72, jpegQuality = 30, reencodeUnscaled = true)
        )

        /** @return the profile of [level]. */
        fun of(level: CompressLevel): CompressProfile = when (level) {
            CompressLevel.Light -> LIGHT
            CompressLevel.Balanced -> BALANCED
            CompressLevel.Extreme -> EXTREME
        }

        /**
         * The profiles to try, gentlest first.
         *
         * @param level where to start.
         * @param toTarget true for "Fit an upload limit": every stronger level and the extra steps
         *   follow, tried one by one until the file fits; false: just [level].
         */
        fun ladder(level: CompressLevel, toTarget: Boolean): List<CompressProfile> = if (toTarget) {
            CompressLevel.entries.drop(level.ordinal).map(::of) + BEYOND_EXTREME
        } else {
            listOf(of(level))
        }
    }
}
