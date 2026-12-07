/**
 * Sensitive edit drafts for Header & footer, Metadata and Bookmarks editor.
 *
 * Serialized only in process memory. Navigation and worker Data carry an opaque draft handle.
 */
package com.paperloom.pdf.core.model.tool

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Document write operation prompted by a configure screen. */
@Serializable
sealed interface DocumentEdits {
    /**
     * Three header and three footer templates, each ordered left, centre, right.
     *
     * @property header text or tokens for the top band.
     * @property footer text or tokens for the bottom band.
     * @property pageCount expected document page count.
     */
    @Serializable
    data class Bands(val header: List<String>, val footer: List<String>, val pageCount: Int) : DocumentEdits {
        /** Keeps document text out of diagnostics. */
        override fun toString(): String = "Bands(<redacted>)"
    }

    /**
     * Document information changes.
     *
     * @property fields edited fields only.
     * @property clear when true, removes the entire document Info dictionary and catalog XMP.
     */
    @Serializable
    data class Details(val fields: Map<DetailField, String>, val clear: Boolean = false) : DocumentEdits {
        /** Keeps metadata out of diagnostics. */
        override fun toString(): String = "Details(<redacted>, clear=$clear)"
    }

    /**
     * An editable outline snapshot and its proposed replacement order.
     *
     * @property original rows loaded at configure time, used to reject stale writers.
     * @property edited proposed rows in depth-first order.
     * @property pageCount expected document page count.
     */
    @Serializable
    data class Bookmarks(
        val original: List<OutlineDraftRow>,
        val edited: List<OutlineDraftRow>,
        val pageCount: Int
    ) : DocumentEdits {
        /** Keeps bookmark names out of diagnostics. */
        override fun toString(): String = "Bookmarks(<redacted>)"
    }

    companion object {
        /** Encodes [draft] for storage in process memory. */
        fun encode(draft: DocumentEdits): String = Json.encodeToString(serializer(), draft)

        /** Decodes an in-memory [draft], or returns null for a missing or invalid payload. */
        fun decode(draft: String?): DocumentEdits? = draft?.let {
            try {
                Json.decodeFromString(serializer(), it)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }
}

/** Editable document information keys. */
@Serializable
enum class DetailField { Title, Author, Subject, Creator, Keywords }

/**
 * One editable outline row.
 *
 * @property id nonnegative source position or a negative id for a new bookmark.
 * @property title document-provided or user-entered bookmark name.
 * @property depth number of parents in display order.
 * @property page zero-based local destination, null for headings or nonlocal destinations.
 */
@Serializable
data class OutlineDraftRow(val id: Int, val title: String, val depth: Int, val page: Int?) {
    /** Hides user-provided bookmark text. */
    override fun toString(): String = "OutlineDraftRow(id=$id, depth=$depth, page=$page)"
}

/**
 * Metadata shown in the editor.
 *
 * @property fields editable values.
 * @property createdMillis creation time when supplied by the PDF.
 * @property modifiedMillis modification time when supplied by the PDF.
 * @property version intrinsic PDF version.
 * @property producer the tool that wrote the PDF.
 * @property hasDetails whether the document has an Info dictionary or XMP to remove.
 */
data class DocumentDetailsDraft(
    val fields: Map<DetailField, String>,
    val createdMillis: Long?,
    val modifiedMillis: Long?,
    val version: Float,
    val producer: String,
    val hasDetails: Boolean
) {
    /** Hides all private document details. */
    override fun toString(): String = "DocumentDetailsDraft(<redacted>)"
}
