/**
 * A tool's settings from its configure screen (`core:model`, session 8A, Phase 8 groundwork).
 *
 * The configure step (e.g. the Merge screen in `feature:tools-pages`) builds one [ToolOptions];
 * it travels as a single string ([encode]) in the Processing route and in the WorkManager job's
 * input (`core:work` `ToolWorkData`), and the tool's `ToolProcessor` reads it back from
 * `ToolRunInput.options`. Only settings go in: never file names, contents or passwords (ADR-007;
 * password tools send a handle into the in-memory `ToolSecretStore` instead, ADR-010),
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

    /** Text creation using an in-memory draft id and PDF page style. */
    @Serializable
    @SerialName("text_to_pdf")
    data class TextToPdf(
        val draftId: String,
        val paper: TextPdfPaper,
        val landscape: Boolean,
        val fontSize: Int,
        val narrowMargins: Boolean
    ) : ToolOptions {
        override fun toString(): String = "TextToPdf(<redacted>)"

        companion object {
            /** Bounds layout size and draft memory. */
            const val MAX_CHARACTERS = 100_000
        }
    }

    /** Categories to remove while saving an independent cleaned copy. */
    @Serializable
    @SerialName("clean_up")
    data class CleanUp(
        val metadata: Boolean = true,
        val rewrite: Boolean = true,
        val thumbnails: Boolean = true,
        val scripts: Boolean = true,
        val annotations: Boolean = false,
        val bookmarks: Boolean = false
    ) : ToolOptions {
        /** True when at least one cleanup operation was selected. */
        val hasSelection: Boolean get() = metadata || rewrite || thumbnails || scripts || annotations || bookmarks
    }

    /** Selected drawn images in compact, 1-based range notation. */
    @Serializable
    @SerialName("extract_images")
    data class ExtractImages(val imageCount: Int, val selection: String) : ToolOptions

    /** Optional OCR script to apply after flattening pages into grayscale. */
    @Serializable
    @SerialName("grayscale")
    data class Grayscale(val script: OcrScript? = null) : ToolOptions

    /** PDF action limits protected by an owner password in process memory. */
    @Serializable
    @SerialName("permissions")
    data class Permissions(
        val ownerId: String,
        val print: Boolean,
        val highQualityPrint: Boolean,
        val copy: Boolean,
        val edit: Boolean,
        val comments: Boolean,
        val forms: Boolean
    ) : ToolOptions {
        override fun toString(): String = "Permissions(<redacted>)"
    }

    /** Sequential Bates stamps. The affixes are held behind in-memory handles. */
    @Serializable
    @SerialName("bates")
    data class Bates(
        val prefixId: String,
        val suffixId: String,
        val start: Long,
        val digits: Int,
        val position: PageNumberPosition,
        val continueAcross: Boolean
    ) : ToolOptions {
        override fun toString(): String = "Bates(<redacted>)"
    }

    /** A4 page imposition settings. */
    @Serializable
    @SerialName("nup")
    data class Nup(val perSheet: Int, val border: Boolean, val downFirst: Boolean) : ToolOptions

    /** Links use upright page fractions and an in-memory destination handle. */
    @Serializable
    @SerialName("add_link")
    data class AddLink(
        val page: Int,
        val bounds: CropRect,
        val kind: LinkKind,
        val look: LinkLook,
        val targetId: String
    ) : ToolOptions {
        override fun toString(): String = "AddLink(<redacted>)"
    }

    /** Signs with a local certificate. Private inputs stay in the in-memory store. */
    @Serializable
    @SerialName("digital_signature")
    data class DigitalSignature(
        val certificateId: String,
        val passwordId: String,
        val aliasId: String,
        val reasonId: String,
        val locationId: String,
        val visible: Boolean
    ) : ToolOptions {
        override fun toString(): String = "DigitalSignature(<redacted>)"
    }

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

    /**
     * Inserts pages into the last in-memory organizer order.
     *
     * @property order base page order and original page count.
     * @property at zero-based insertion slot in that order.
     * @property source whether to insert a blank page, a PDF or images (including scans).
     */
    @Serializable
    @SerialName("insert_pages")
    data class InsertPages(val order: Organize, val at: Int, val source: InsertPageSource) : ToolOptions

    /**
     * CropBox change for selected pages; the page contents are retained.
     *
     * @property pageCount expected count for staleness checks.
     * @property previewPage zero-based anchor for the current-page scope.
     * @property scope pages to crop.
     * @property crop manual bounds in upright page fractions.
     * @property autoDetect whether to detect margins independently on each target page.
     */
    @Serializable
    @SerialName("crop")
    data class Crop(
        val pageCount: Int,
        val previewPage: Int,
        val scope: CropPageScope,
        val crop: CropRect,
        val autoDetect: Boolean
    ) : ToolOptions

    /**
     * Resize every page to [spec] with the configured content placement.
     *
     * @property pageCount expected count for staleness checks.
     */
    @Serializable
    @SerialName("resize")
    data class Resize(val pageCount: Int, val spec: ResizeSpec) : ToolOptions

    /**
     * A sensitive document edit held in process memory.
     *
     * @property draftId opaque handle for the edit payload.
     */
    @Serializable
    @SerialName("document_edit")
    data class DocumentEdit(val draftId: String) : ToolOptions {
        /** Hides the draft handle. */
        override fun toString(): String = "DocumentEdit(<redacted>)"
    }

    /**
     * PDF page rasterization.
     *
     * @property format image encoding for each page in the archive.
     * @property resolution requested print or screen resolution.
     * @property quality encoder quality (ignored for PNG).
     * @property destination preferred export action displayed on Result.
     */
    @Serializable
    @SerialName("pdf_to_images")
    data class PdfToImages(
        val format: PdfImageFormat,
        val resolution: PdfImageResolution,
        val quality: Int,
        val destination: ImageExportTarget
    ) : ToolOptions

    /**
     * Compress (P9.1, Phase 9).
     *
     * @property level how hard images are squeezed ([CompressLevel]).
     * @property targetBytes "Fit an upload limit": when above 0, `CompressProcessor` starts at
     *   [level] (the screen's estimate for the limit) and keeps going stronger until the file is
     *   at most this many bytes or there is nothing stronger left. 0 = just [level].
     */
    @Serializable
    @SerialName("compress")
    data class Compress(val level: CompressLevel = CompressLevel.Balanced, val targetBytes: Long = 0) : ToolOptions

    /**
     * Protect with password (P9.2, Phase 9).
     *
     * The password itself never goes in here (ADR-007, ADR-010): WorkManager stores a job's input
     * on disk. The screen puts it into the in-memory `ToolSecretStore` (`core:domain`) and sends
     * only the random id it got back.
     *
     * @property secretId handle of the new password in `ToolSecretStore`; not secret itself.
     * @property aes128 use AES-128 instead of the default AES-256 (for very old PDF readers).
     */
    @Serializable
    @SerialName("protect")
    data class Protect(val secretId: String, val aes128: Boolean = false) : ToolOptions {
        /** Hides the handle (it isn't secret, but there's no reason to print it). */
        override fun toString(): String = "Protect(aes128=$aes128)"
    }

    /**
     * Remove password (P9.3, Phase 9). Like [Protect], only a handle travels (ADR-010).
     *
     * @property secretId handle of the file's current password in `ToolSecretStore`; the stored
     *   value may be empty for files that open without a password and carry no limits.
     */
    @Serializable
    @SerialName("unlock")
    data class Unlock(val secretId: String) : ToolOptions {
        /** Hides the handle. */
        override fun toString(): String = "Unlock"
    }

    /**
     * Images to PDF (P10.1, Phase 10): one page per picture, in the user's order.
     *
     * Takes no input PDF (the job's inputs are empty): the pictures' URIs travel here, with each
     * picture's rotation and crop ([ImagePage]); at most [ImagePage.MAX_PAGES].
     *
     * @property images the pictures, in page order.
     * @property pageSize Fit image / A4 / Letter.
     * @property margin white border on A4 / Letter pages (ignored for Fit image).
     * @property quality how much big photos are shrunk ([ImageQuality]).
     */
    @Serializable
    @SerialName("images_to_pdf")
    data class ImagesToPdf(
        val images: List<ImagePage>,
        val pageSize: PdfPageSize = PdfPageSize.A4,
        val margin: PageMargin = PageMargin.Small,
        val quality: ImageQuality = ImageQuality.Balanced
    ) : ToolOptions {
        /** Hides the URIs (ADR-007). */
        override fun toString(): String = "ImagesToPdf(${images.size} images, $pageSize, $margin, $quality)"
    }

    /**
     * Scan (P10.3, Phase 10): the scanner's pages after Scan review.
     *
     * @property name the file name the user chose on Scan review, without ".pdf" (default
     *   "Scan_2026-12-04_18-42"). The one name that travels in options: the user typed it for the
     *   new file; it is kept in WorkManager's app-private database and never logged (ADR-007).
     * @property pages the scanned pages (the scanner's JPEGs) with rotation, crop and filter.
     * @property pageSize Fit image (default: the page keeps the scanned paper's shape) / A4 / Letter.
     * @property quality how much the pages are shrunk ([ImageQuality]).
     * @property ocrScript recognition model for a searchable scan; null keeps the existing image-only output.
     */
    @Serializable
    @SerialName("scan")
    data class Scan(
        val name: String,
        val pages: List<ImagePage>,
        val pageSize: PdfPageSize = PdfPageSize.FitImage,
        val quality: ImageQuality = ImageQuality.Balanced,
        val ocrScript: OcrScript? = null
    ) : ToolOptions {
        /** Hides the name and URIs (ADR-007). */
        override fun toString(): String = "Scan(${pages.size} pages, $pageSize, $quality)"
    }

    /**
     * OCR (P15.1): add an invisible text layer to image-only pages of the input document.
     *
     * @property script bundled OCR model to run.
     */
    @Serializable
    @SerialName("ocr")
    data class Ocr(val script: OcrScript = OcrScript.Latin) : ToolOptions

    /**
     * Blank PDF (Create sheet, P10.2, Phase 10): empty pages.
     *
     * @property pageCount pages, 1â€“[BLANK_MAX_PAGES].
     * @property pageSize A4 or Letter ([PdfPageSize.FitImage] is treated as A4).
     * @property landscape wide pages instead of tall ones.
     */
    @Serializable
    @SerialName("blank_pdf")
    data class BlankPdf(
        val pageCount: Int = 1,
        val pageSize: PdfPageSize = PdfPageSize.A4,
        val landscape: Boolean = false
    ) : ToolOptions

    /**
     * Page numbers (P12.5), applied in visible page coordinates.
     *
     * @property format how each number is written.
     * @property position where each label is placed.
     * @property start the number assigned to the first numbered page.
     * @property skipCover leaves the first page blank when the document has more than one page.
     */
    @Serializable
    @SerialName("page_numbers")
    data class PageNumbers(
        val format: PageNumberFormat = PageNumberFormat.PageOfTotal,
        val position: PageNumberPosition = PageNumberPosition.BottomCentre,
        val start: Int = 1,
        val skipCover: Boolean = true
    ) : ToolOptions {
        /**
         * Resolves the page label for both preview and processing.
         *
         * @param pageIndex zero-based document page.
         * @param pageCount total document pages.
         * @return stamp text, or null for a skipped cover.
         */
        fun label(pageIndex: Int, pageCount: Int): String? {
            val first = if (skipCover && pageCount > 1) 1 else 0
            val startNumber = start.coerceIn(1, PageNumbering.MAX_START).toLong()
            return if (pageIndex < first) {
                null
            } else {
                format.label(startNumber + pageIndex - first, startNumber + pageCount - first - 1)
            }
        }
    }

    /**
     * Watermark (P12.4, session 12D): text or a picture on every page, placed by [WatermarkLayout].
     *
     * @property text the words to stamp (Latin only in v1, BUILD_PLAN Â§9.6: characters the PDF's standard font
     *   can't write become "?"); used when [imageUri] is null. Typed or picked by the user for this file; kept in
     *   WorkManager's app-private database like [Scan.name] and never logged (ADR-007).
     * @property imageUri a picture from the Photo Picker to stamp instead of text, or null. Never logged.
     * @property opacity 0.1â€“1.
     * @property angle degrees clockwise as shown on screen (0, âˆ’35, 45 or 90 from the chips).
     * @property position where a single copy goes (ignored when [tile] is true).
     * @property tile repeat the watermark across the whole page.
     * @property behind draw under the page's content instead of over it.
     * @property colorArgb text colour as ARGB (the screen sends the theme's watermark ink).
     */
    @Serializable
    @SerialName("watermark")
    data class Watermark(
        val text: String = "",
        val imageUri: String? = null,
        val opacity: Float = WatermarkLayout.DEFAULT_OPACITY,
        val angle: Int = WatermarkLayout.ANGLE_RISING,
        val position: WatermarkPosition = WatermarkPosition.Center,
        val tile: Boolean = false,
        val behind: Boolean = false,
        val colorArgb: Int = DEFAULT_WATERMARK_ARGB
    ) : ToolOptions {
        /** Hides the text and the picture's URI (ADR-007). */
        override fun toString(): String =
            "Watermark(image=${imageUri != null}, opacity=$opacity, angle=$angle, $position, tile=$tile, " +
                "behind=$behind)"
    }

    /** Encoding to and from the one-string form. */
    companion object {

        /** Watermark text colour when none is sent: the canvas rose `#E11D48`, fully opaque. */
        const val DEFAULT_WATERMARK_ARGB = 0xFFE11D48.toInt()

        /** Most pages a Blank PDF can start with (the screen's slider maximum). */
        const val BLANK_MAX_PAGES = 50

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

/**
 * Compression strength (P9.1, canvas `Compress`: Light / Balanced / Extreme). The names are
 * stored in queued jobs: **never rename them**.
 */
@Serializable
enum class CompressLevel {
    /** Best quality, small saving: only images sharper than needed are scaled down. */
    Light,

    /** Sharp text, lighter images (recommended, the default). */
    Balanced,

    /** Smallest file, softer images. */
    Extreme
}
