/**
 * Identity and style values of annotations (`core:model`, P11.2 annotation model).
 *
 * Shared by [Annotation] (this module), the editor in `core:domain` (undo/redo, selection), the
 * drawing layer (P11.3, picks the kind and colour) and the writer in `core:pdf` (P11.5, maps each
 * kind to a PDF annotation subtype). Serial names are short and stored in the auto-saved draft
 * (P11.6): never rename them, only add new ones.
 */
package com.paperloom.pdf.core.model.annotation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Stable id of one annotation inside one editing session. Ids are never reused, so undo and redo
 * can find "the same" annotation after it was changed.
 *
 * @property value the number; positive.
 */
@Serializable
@JvmInline
value class AnnotationId(val value: Long)

/** Freehand ink kinds; both are written as PDF `/Ink` annotations (P11.5). */
@Serializable
enum class InkKind {
    /** Opaque pen line. */
    @SerialName("pen")
    Pen,

    /** Wide, see-through marker line (drawn with [Annotation.Ink.opacity] < 1). */
    @SerialName("highlighter")
    Highlighter
}

/** Shapes drawn by dragging from one corner (or end) to the other. */
@Serializable
enum class ShapeKind {
    /** PDF `/Square`. */
    @SerialName("rect")
    Rectangle,

    /** PDF `/Circle`. */
    @SerialName("ellipse")
    Ellipse,

    /** PDF `/Line`. */
    @SerialName("line")
    Line,

    /** PDF `/Line` with an open arrow head at the end point. */
    @SerialName("arrow")
    Arrow
}

/** Text markup over selected text lines (P11.4). */
@Serializable
enum class MarkupKind {
    /** PDF `/Highlight`. */
    @SerialName("highlight")
    Highlight,

    /** PDF `/Underline`. */
    @SerialName("underline")
    Underline,

    /** PDF `/StrikeOut`. */
    @SerialName("strike")
    StrikeOut
}

/** Ready-made stamps (P11.4); labels come from `strings.xml` in the UI, never from here. */
@Serializable
enum class StampKind {
    /** "Approved". */
    @SerialName("approved")
    Approved,

    /** "Rejected". */
    @SerialName("rejected")
    Rejected,

    /** "Draft". */
    @SerialName("draft")
    Draft,

    /** "Confidential". */
    @SerialName("confidential")
    Confidential,

    /** Payment received. */
    @SerialName("paid")
    Paid,

    /** Document received. */
    @SerialName("received")
    Received,

    /** Document void. */
    @SerialName("void")
    Void,

    /** Device date when the stamp is placed. */
    @SerialName("date")
    Date,

    /** Device date and time when the stamp is placed. */
    @SerialName("date_time")
    DateTime,

    /** A user-defined label. */
    @SerialName("custom")
    Custom
}
