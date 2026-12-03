/**
 * The tool model (`core:model`, P7.1): what a tool is, which files it takes and whether it exists yet.
 *
 * Pure Kotlin, so ViewModels, workers and use cases can reason about tools without Android types.
 * Names, icons and colours are **not** here: they live in `core:ui` (`tool/ToolUi.kt`), which maps
 * [ToolId] → label/icon and [ToolGroup] → `ToolCategory` (the theme's gradients and tints).
 * Every tool is listed once in [ToolRegistry].
 */
package com.paperloom.pdf.core.model.tool

/**
 * Stable identity of a tool.
 *
 * @property key the persisted id, e.g. `merge`. It is what `ToolUsage.toolId` (tool history,
 *   P4.5) stores and what tool routes carry, so it must **never change** once shipped. Lower
 *   snake case.
 */
enum class ToolId(val key: String) {
    // Organize
    Organize("organize"),
    Rotate("rotate"),
    Crop("crop"),
    Resize("resize"),
    Nup("nup"),
    InsertPages("insert_pages"),

    // Merge & Split
    Merge("merge"),
    Split("split"),
    ExtractPages("extract_pages"),
    OddEven("odd_even"),

    // Security & Optimize
    Protect("protect"),
    Unlock("unlock"),
    Compress("compress"),
    DigitalSignature("digital_signature"),
    Permissions("permissions"),
    Grayscale("grayscale"),
    CleanUp("clean_up"),

    // Create & Convert
    Scan("scan"),
    Ocr("ocr"),
    ImagesToPdf("images_to_pdf"),
    TextToPdf("text_to_pdf"),
    BlankPdf("blank_pdf"),
    PdfToImages("pdf_to_images"),
    PdfToText("pdf_to_text"),
    Translate("translate"),
    Watermark("watermark"),
    ExtractImages("extract_images"),

    // Edit
    Annotate("annotate"),
    FillSign("fill_sign"),
    FormFill("form_fill"),
    PageNumbers("page_numbers"),
    HeaderFooter("header_footer"),
    Bates("bates"),
    AddLink("add_link"),
    Metadata("metadata"),
    Bookmarks("bookmarks"),
    WordCount("word_count"),
    DocumentInfo("document_info"),

    // Developer tools (P7.5 / P7.8, session 7B): not in the hub (`ToolRegistry.all`); reached
    // from the debug menu to test the four-step framework end to end.
    /** Copies a PDF, slowly on purpose, so cancel and "leave the app" can be tried. */
    CopyPdf("copy_pdf"),

    /** Like [CopyPdf] but fails halfway with E41, to try the failure path (P7.8). */
    CopyPdfFails("copy_pdf_fails");

    /** Lookup by persisted key. */
    companion object {
        /**
         * @param key a stored or routed id such as `merge`.
         * @return the tool id, or null for an unknown key (e.g. a tool removed in a later version).
         */
        fun fromKey(key: String): ToolId? = entries.firstOrNull { it.key == key }
    }
}

/**
 * The section a tool belongs to (canvas `Tools`). Maps 1:1 to `ToolCategory` in `core:ui`
 * (`ToolGroup.category`), which owns the colours. Declaration order = display order.
 */
enum class ToolGroup { Organize, MergeSplit, SecurityOptimize, CreateConvert, Edit }

/** Which PDFs a tool can work on, checked by the file picker (P7.3). */
enum class AcceptedFiles {
    /** Any readable PDF; a password, if needed, is asked for later. */
    Any,

    /** Only password-protected (encrypted) PDFs, e.g. Unlock. */
    EncryptedOnly,

    /** Only PDFs without encryption, e.g. Protect. */
    NotEncrypted
}

/** Whether a tool can be used in this build. */
enum class ToolStatus {
    /** Opens normally. */
    Built,

    /** Listed (hub, search) but shows "coming soon" instead of opening. */
    ComingSoon
}

/** What the picker learned about a file when it had to check (only for tools with rules). */
enum class FileState {
    /** Opens without a password and has no encryption. */
    Plain,

    /** Encrypted: needs a password to open, or carries owner-password restrictions. */
    Encrypted,

    /** Damaged, empty or not a PDF. */
    Unreadable
}

/** Why a file can't be picked for a tool; `core:ui` turns it into the row's grey reason line. */
enum class FileRejection {
    /** The tool needs a protected file ("Not password-protected"). */
    NotProtected,

    /** The tool needs an unprotected file ("Already password-protected"). */
    AlreadyProtected,

    /** The file can't be opened at all ("Damaged or empty file"). */
    Unreadable
}

/**
 * One tool.
 *
 * @property id stable identity; its [ToolId.key] is persisted.
 * @property group hub section and colour family.
 * @property minFiles fewest PDFs the tool needs; 0 for tools that take no PDF (Scan, Images to
 *   PDF, Text to PDF, Blank PDF), which skip the picker.
 * @property maxFiles most PDFs it accepts; 1 = single select (tap opens the tool), more = multi
 *   select with order badges and a "Next" button.
 * @property accepts which PDFs are allowed.
 * @property isPro needs Pro (PRO badge; gated in Phase 13 through this flag).
 * @property status built or coming soon.
 * @property keywords lower-case English search terms (name and synonyms) for the hub's search
 *   (P7.2). Localised names can be matched on top by the caller.
 */
data class Tool(
    val id: ToolId,
    val group: ToolGroup,
    val minFiles: Int = 1,
    val maxFiles: Int = 1,
    val accepts: AcceptedFiles = AcceptedFiles.Any,
    val isPro: Boolean = false,
    val status: ToolStatus = ToolStatus.ComingSoon,
    val keywords: List<String> = emptyList()
) {
    /** True when the tool starts from one or more existing PDFs (shows the picker first). */
    val takesFiles: Boolean get() = maxFiles > 0

    /** True when several files can be picked (order badges + "Next · N selected"). */
    val isMultiSelect: Boolean get() = maxFiles > 1

    /** True when the picker must look inside files before allowing them. */
    val checksFiles: Boolean get() = accepts != AcceptedFiles.Any

    /** True when the tool opens in this build. */
    val isAvailable: Boolean get() = status == ToolStatus.Built

    /**
     * Whether a file in [state] can be used with this tool.
     *
     * @param state what a check found, or null when the file wasn't checked (allowed).
     * @return null if allowed, else the reason to show on the disabled row.
     */
    fun rejectionFor(state: FileState?): FileRejection? = when {
        state == null -> null
        state == FileState.Unreadable -> FileRejection.Unreadable
        accepts == AcceptedFiles.EncryptedOnly && state == FileState.Plain -> FileRejection.NotProtected
        accepts == AcceptedFiles.NotEncrypted && state == FileState.Encrypted -> FileRejection.AlreadyProtected
        else -> null
    }

    /** Matches a lower-case, trimmed [query] against the id key and [keywords]. */
    internal fun matches(query: String): Boolean =
        id.key.replace('_', ' ').contains(query) || keywords.any { it.contains(query) }
}
