/**
 * Progress of a running tool (`core:model`, P7.5).
 *
 * Reported by each tool's processor (`core:domain` `ToolProcessor`), carried through WorkManager
 * by `ToolWorker` (`core:work`) and shown by the Processing screen and the progress notification.
 * The texts ("Working on page 7 of 24") are built in `core:ui` (`tool/ToolUi.kt`), so screen and
 * notification say the same thing. Pure Kotlin.
 */
package com.paperloom.pdf.core.model.tool

/** The phases every tool goes through; the Processing screen lists them as steps. */
enum class ToolStep {
    /** Opening and reading the input files. */
    Reading,

    /** The tool's own work (copying, compressing, merging …), usually page by page. */
    Processing,

    /** Writing the output file. */
    Saving
}

/**
 * How far a running job is.
 *
 * @property step the current phase.
 * @property fraction overall progress 0–1, or null when it can't be measured yet (spinning ring).
 * @property page the page being worked on (1-based) in [ToolStep.Processing], else 0.
 * @property pageCount total pages for [page], or 0 when unknown ("Working on it…").
 */
data class ToolProgress(val step: ToolStep, val fraction: Float?, val page: Int = 0, val pageCount: Int = 0)
