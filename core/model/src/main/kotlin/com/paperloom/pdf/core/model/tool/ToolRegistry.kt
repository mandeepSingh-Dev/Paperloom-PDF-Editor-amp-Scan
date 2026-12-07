/**
 * Every tool the app has or will have (`core:model`, P7.1).
 *
 * The one list the Tools hub (P7.2), Home's popular tools, the file picker (P7.3), tool screens
 * (P7.4+) and "recently used" read. Tools from BUILD_PLAN Phases 8â€“18 and the canvas `Tools` hub
 * are all here; a tool switches from [ToolStatus.ComingSoon] to [ToolStatus.Built] in the step
 * that builds it (one-line change below). Order inside a group = display order in the hub.
 *
 * PRO flags come from the canvas (Crop, N-up, Digital ID, OCR) and Phase 18 batch C (Digital
 * signature, Permissions, Bates, N-up, Add link).
 */
package com.paperloom.pdf.core.model.tool

/** The tool list and lookups the hub needs. Pure data; safe to call from any thread. */
object ToolRegistry {

    /** Most files Merge accepts at once (BUILD_PLAN P8.1 "10 files / 300+ pages" with headroom). */
    const val MAX_MERGE_FILES = 20

    /** Every tool, grouped and in display order. */
    val all: List<Tool> = listOf(
        // Organize
        Tool(
            ToolId.Organize,
            ToolGroup.Organize,
            // Built in session 8C (P8.2): own screen (page organizer) in feature:tools-pages.
            status = ToolStatus.Built,
            keywords = listOf("organize pages", "reorder", "delete pages")
        ),
        Tool(ToolId.Rotate, ToolGroup.Organize, keywords = listOf("rotate", "turn")),
        Tool(
            ToolId.Crop, ToolGroup.Organize, isPro = true, status = ToolStatus.Built,
            keywords = listOf("crop", "margins", "trim")
        ),
        Tool(
            ToolId.Resize, ToolGroup.Organize, status = ToolStatus.Built,
            keywords = listOf("resize", "page size", "a4", "letter")
        ),
        Tool(
            ToolId.Nup, ToolGroup.Organize, accepts = AcceptedFiles.NotEncrypted,
            status = ToolStatus.Built, isPro = true, keywords = listOf("n-up", "pages per sheet")
        ),
        Tool(ToolId.InsertPages, ToolGroup.Organize, keywords = listOf("insert pages", "add pages", "blank page")),
        // Merge & Split
        Tool(
            ToolId.Merge,
            ToolGroup.MergeSplit,
            minFiles = 2,
            maxFiles = MAX_MERGE_FILES,
            // Built in session 8A (P8.1): own configure screen in feature:tools-pages.
            status = ToolStatus.Built,
            keywords = listOf("merge", "combine", "join")
        ),
        // Split and Extract pages: built in session 8B (P8.3, P8.4), own screens in feature:tools-pages.
        Tool(
            ToolId.Split,
            ToolGroup.MergeSplit,
            status = ToolStatus.Built,
            keywords = listOf("split", "separate", "divide")
        ),
        Tool(
            ToolId.ExtractPages,
            ToolGroup.MergeSplit,
            status = ToolStatus.Built,
            keywords = listOf("extract pages", "pick pages")
        ),
        Tool(ToolId.OddEven, ToolGroup.MergeSplit, keywords = listOf("odd even", "odd pages", "even pages")),
        // Security & Optimize
        Tool(
            ToolId.Protect,
            ToolGroup.SecurityOptimize,
            accepts = AcceptedFiles.NotEncrypted,
            // Built in Phase 9 (P9.2): own configure screen in feature:tools-security.
            status = ToolStatus.Built,
            keywords = listOf("protect", "password", "encrypt", "lock")
        ),
        Tool(
            ToolId.Unlock,
            ToolGroup.SecurityOptimize,
            accepts = AcceptedFiles.EncryptedOnly,
            // Built in Phase 9 (P9.3): own configure screen in feature:tools-security.
            status = ToolStatus.Built,
            keywords = listOf("unlock", "remove password", "decrypt")
        ),
        Tool(
            ToolId.Compress,
            ToolGroup.SecurityOptimize,
            // Built in Phase 9 (P9.1): own configure screen in feature:tools-security.
            status = ToolStatus.Built,
            keywords = listOf("compress", "reduce size", "smaller")
        ),
        Tool(
            ToolId.DigitalSignature,
            ToolGroup.SecurityOptimize,
            accepts = AcceptedFiles.NotEncrypted, status = ToolStatus.Built, isPro = true,
            keywords = listOf("digital id", "digital signature", "certificate")
        ),
        Tool(
            ToolId.Permissions,
            ToolGroup.SecurityOptimize,
            accepts = AcceptedFiles.NotEncrypted, status = ToolStatus.Built, isPro = true,
            keywords = listOf("permissions", "restrict")
        ),
        Tool(ToolId.Grayscale, ToolGroup.SecurityOptimize, accepts = AcceptedFiles.NotEncrypted, status = ToolStatus.Built, keywords = listOf("grayscale", "black and white")),
        Tool(
            ToolId.CleanUp, ToolGroup.SecurityOptimize, accepts = AcceptedFiles.NotEncrypted, status = ToolStatus.Built,
            keywords = listOf("clean up", "remove hidden data")
        ),
        // Create & Convert
        Tool(
            ToolId.Scan,
            ToolGroup.CreateConvert,
            minFiles = 0,
            maxFiles = 0,
            // Built in Phase 10 (P10.3): ML Kit scanner + Scan review in feature:tools-create.
            status = ToolStatus.Built,
            keywords = listOf("scan", "camera")
        ),
        Tool(
            ToolId.Ocr,
            ToolGroup.CreateConvert,
            isPro = true,
            status = ToolStatus.Built,
            keywords = listOf("ocr", "recognize text", "searchable")
        ),
        Tool(
            ToolId.ImagesToPdf,
            ToolGroup.CreateConvert,
            minFiles = 0,
            maxFiles = 0,
            // Built in Phase 10 (P10.1): own screen in feature:tools-create.
            status = ToolStatus.Built,
            keywords = listOf("images to pdf", "photos", "jpg to pdf")
        ),
        Tool(
            ToolId.TextToPdf, ToolGroup.CreateConvert, minFiles = 0, maxFiles = 0, status = ToolStatus.Built,
            keywords = listOf("text to pdf")
        ),
        Tool(
            ToolId.BlankPdf,
            ToolGroup.CreateConvert,
            minFiles = 0,
            maxFiles = 0,
            // Built in Phase 10 (P10.2, Create sheet): own screen in feature:tools-create.
            status = ToolStatus.Built,
            keywords = listOf("blank pdf", "empty pages")
        ),
        Tool(
            ToolId.PdfToImages, ToolGroup.CreateConvert, status = ToolStatus.Built,
            keywords = listOf("pdf to jpg", "pdf to images", "png")
        ),
        Tool(
            ToolId.PdfToText, ToolGroup.CreateConvert, status = ToolStatus.Built,
            keywords = listOf("pdf to text", "txt")
        ),
        Tool(
            ToolId.Translate, ToolGroup.CreateConvert, status = ToolStatus.Built,
            keywords = listOf("translate", "language")
        ),
        Tool(
            ToolId.Watermark,
            ToolGroup.CreateConvert,
            // Built in session 12D (P12.4): own configure screen in feature:tools-security, after the picker.
            status = ToolStatus.Built,
            keywords = listOf("watermark", "stamp text")
        ),
        Tool(ToolId.ExtractImages, ToolGroup.CreateConvert, status = ToolStatus.Built, keywords = listOf("extract images", "save pictures")),
        // Edit
        Tool(
            ToolId.Annotate,
            ToolGroup.Edit,
            // Built in session 11C (P11.3 drawing layer): own screen in feature:annotate, after the picker.
            status = ToolStatus.Built,
            keywords = listOf("annotate", "highlight", "draw", "comment")
        ),
        Tool(
            ToolId.FillSign,
            ToolGroup.Edit,
            // Built in session 12A (P12.1 signature pad): own screen in feature:sign, opened without the
            // picker until P12.2 adds placement on a document. Since P12.2 (12B) it takes one file through the picker.
            status = ToolStatus.Built,
            keywords = listOf("fill and sign", "sign", "signature")
        ),
        Tool(
            ToolId.FormFill,
            ToolGroup.Edit,
            // Built in session 12C (P12.3 form fill): own screen in feature:sign, after the picker (one file).
            status = ToolStatus.Built,
            keywords = listOf("form fill", "fill form")
        ),
        Tool(
            ToolId.PageNumbers,
            ToolGroup.Edit,
            status = ToolStatus.Built,
            keywords = listOf("page numbers", "numbering")
        ),
        Tool(ToolId.HeaderFooter, ToolGroup.Edit, status = ToolStatus.Built, keywords = listOf("header", "footer")),
        Tool(
            ToolId.Bates, ToolGroup.Edit, accepts = AcceptedFiles.NotEncrypted, maxFiles = MAX_MERGE_FILES,
            status = ToolStatus.Built, isPro = true, keywords = listOf("bates numbering", "legal")
        ),
        Tool(
            ToolId.AddLink, ToolGroup.Edit, accepts = AcceptedFiles.NotEncrypted,
            status = ToolStatus.Built, isPro = true, keywords = listOf("add link", "hyperlink", "url")
        ),
        Tool(
            ToolId.Metadata, ToolGroup.Edit, status = ToolStatus.Built,
            keywords = listOf("metadata", "title", "author", "properties")
        ),
        Tool(
            ToolId.Bookmarks, ToolGroup.Edit, status = ToolStatus.Built,
            keywords = listOf("bookmarks", "outline", "table of contents")
        ),
        Tool(ToolId.WordCount, ToolGroup.Edit, status = ToolStatus.Built, keywords = listOf("word count", "characters")),
        Tool(ToolId.DocumentInfo, ToolGroup.Edit, status = ToolStatus.Built, keywords = listOf("document info", "details", "properties"))
    )

    /** Home's popular-tool chips (canvas `Main`), in order. */
    val popular: List<ToolId> = listOf(ToolId.FillSign, ToolId.Protect, ToolId.Split, ToolId.Ocr, ToolId.Rotate)

    /**
     * Developer tools (session 7B): built, but never listed in [all], so the hub, search and
     * popular chips don't show them. [get] and [find] know them, so the picker, configure and
     * Processing screens work for them like for any tool. Opened from the debug menu only.
     */
    val devTools: List<Tool> = listOf(
        Tool(ToolId.CopyPdf, ToolGroup.Organize, status = ToolStatus.Built, keywords = listOf("copy")),
        Tool(ToolId.CopyPdfFails, ToolGroup.SecurityOptimize, status = ToolStatus.Built, keywords = listOf("copy"))
    )

    private val byId: Map<ToolId, Tool> = (all + devTools).associateBy { it.id }

    /**
     * @return the tool for [id]. Every [ToolId] is registered, so this never fails; the fallback
     *   only guards against a new id added without a registry line.
     */
    operator fun get(id: ToolId): Tool = byId[id] ?: Tool(id, ToolGroup.Organize)

    /** @return the tool for a persisted or routed [key], or null if unknown. */
    fun find(key: String): Tool? = ToolId.fromKey(key)?.let(::get)

    /** Tools of [group], in display order. */
    fun inGroup(group: ToolGroup): List<Tool> = all.filter { it.group == group }

    /**
     * Tools whose key or keywords contain [query] (case and surrounding spaces ignored).
     *
     * @param query what the user typed; blank returns every tool.
     * @param extraMatches optional ids the caller matched itself (e.g. by localised name), merged in.
     * @return matches in display order.
     */
    fun search(query: String, extraMatches: Set<ToolId> = emptySet()): List<Tool> {
        val q = query.trim().lowercase()
        return if (q.isEmpty()) all else all.filter { it.id in extraMatches || it.matches(q) }
    }

    /**
     * Maps tool-history keys (`ToolHistoryRepository.observeRecentlyUsedTools`, most recent
     * first) to tools, dropping unknown keys and [devTools] (the hub never shows those).
     */
    fun recentlyUsed(keys: List<String>): List<Tool> = keys.mapNotNull(::find).filterNot { it in devTools }
}
