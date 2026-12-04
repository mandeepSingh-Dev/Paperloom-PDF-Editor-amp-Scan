/**
 * A tool's settings from its configure screen (`core:model`, session 8A, Phase 8 groundwork).
 *
 * The configure step (e.g. the Merge screen in `feature:tools-pages`) builds one [ToolOptions];
 * it travels as a single string ([encode]) in the Processing route and in the WorkManager job's
 * input (`core:work` `ToolWorkData`), and the tool's `ToolProcessor` reads it back from
 * `ToolRunInput.options`. Only settings go in: never file names, contents or passwords (ADR-007),
 * and pages are stored as compact range text ("1-3,7") so a long selection stays far under
 * WorkManager's 10 KB `Data` limit.
 *
 * Pure Kotlin; kotlinx-serialization does the encoding. The `@SerialName`s are stored in queued
 * jobs, so **never rename them** (a job queued by an older version must still decode).
 */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Settings of one tool run. Tools without settings use [None]. */
@Serializable
sealed interface ToolOptions {

    /** No settings (Copy PDF, and every tool until its own configure screen exists). */
    @Serializable
    @SerialName("none")
    data object None : ToolOptions

    /**
     * Merge (P8.1).
     *
     * @property files one entry per input, in the same order as the job's inputs. Missing entries
     *   (fewer than inputs) mean "all pages".
     * @property bookmarkEachFile add one bookmark per file, named after the file, pointing at its
     *   first page (replaces the files' own bookmarks).
     * @property blankPageBetween insert one blank page between files.
     * @property makeA4 scale every page to fit A4 (portrait or landscape, like the page).
     */
    @Serializable
    @SerialName("merge")
    data class Merge(
        val files: List<MergeFile> = emptyList(),
        val bookmarkEachFile: Boolean = true,
        val blankPageBetween: Boolean = false,
        val makeA4: Boolean = false
    ) : ToolOptions

    /**
     * Split (P8.3).
     *
     * @property mode how pages are grouped into files.
     * @property asZip deliver all parts as one ZIP file instead of separate PDFs.
     */
    @Serializable
    @SerialName("split")
    data class Split(val mode: SplitMode, val asZip: Boolean = false) : ToolOptions

    /**
     * Extract pages (P8.4).
     *
     * @property pages 1-based range text, e.g. "1-3,7" (`PageRangeParser` syntax).
     * @property onePerPage one PDF per page instead of one PDF with all of them.
     */
    @Serializable
    @SerialName("extract")
    data class Extract(val pages: String, val onePerPage: Boolean = false) : ToolOptions

    /**
     * Page organizer (P8.2, session 8C): the finished page order, built in memory on the screen
     * and applied once by `core:pdf` `OrganizeProcessor`.
     *
     * @property pageCount pages in the file when the screen planned against it; the processor
     *   fails with E41 if the file has a different count by then (it changed on disk).
     * @property pages the result, page by page, in [OrganizePages] text ("1-3,5r90,5,12-8"):
     *   1-based original pages, ascending or descending runs, `r90` / `r180` / `r270` for extra
     *   clockwise rotation.
     */
    @Serializable
    @SerialName("organize")
    data class Organize(val pageCount: Int, val pages: String) : ToolOptions

    /** Encoding to and from the one-string form. */
    companion object {

        /** Lenient enough for options written by an older version (unknown keys are ignored). */
        private val json = Json {
            ignoreUnknownKeys = true
            classDiscriminator = "type"
        }

        /** @return [options] as one short string; [None] becomes "" (routes and jobs without options). */
        fun encode(options: ToolOptions): String =
            if (options == None) "" else json.encodeToString(ToolOptions.serializer(), options)

        /**
         * @return the options in [text]; blank text is [None]; null if [text] is malformed or names an
         *   unknown option type (the caller fails the job with E41).
         */
        fun decode(text: String?): ToolOptions? = when {
            text.isNullOrBlank() -> None

            else -> try {
                json.decodeFromString(ToolOptions.serializer(), text)
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }
}

/**
 * One Merge input's settings.
 *
 * @property pages 1-based range text of the pages to take ("1-3,7"); blank = all pages.
 */
@Serializable
data class MergeFile(val pages: String = "") {
    /** True when every page is taken. */
    val allPages: Boolean get() = pages.isBlank()
}

/** How Split groups pages into files (P8.3). */
@Serializable
sealed interface SplitMode {

    /**
     * One file per range.
     *
     * @property ranges 1-based range texts, one per output file ("1-3", "4-10").
     */
    @Serializable
    @SerialName("ranges")
    data class Ranges(val ranges: List<String>) : SplitMode

    /**
     * A new file every [pages] pages (the last file may be shorter).
     *
     * @property pages pages per file, at least 1.
     */
    @Serializable
    @SerialName("every")
    data class EveryN(val pages: Int) : SplitMode

    /** One file per page. */
    @Serializable
    @SerialName("single")
    data object SinglePages : SplitMode

    /**
     * Files of at most about [maxBytes] each. A single page larger than that still becomes its own
     * (larger) file.
     *
     * @property maxBytes target size per file, at least 1.
     */
    @Serializable
    @SerialName("size")
    data class BySize(val maxBytes: Long) : SplitMode
}
