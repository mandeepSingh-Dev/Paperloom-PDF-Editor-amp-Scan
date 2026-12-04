/**
 * All annotations of one open PDF while it is being edited (`core:model`, P11.2).
 *
 * An immutable list in drawing order (later entries are drawn on top and win hit tests). The
 * `core:domain` editor changes it only through commands, so every change can be undone. It is
 * `@Serializable` so the auto-save draft (P11.6) can write it as JSON and restore it after a crash;
 * the undo history is not saved. Contains user text and URIs: `toString` shows counts only (ADR-007).
 */
package com.paperloom.pdf.core.model.annotation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The annotations being edited.
 *
 * @property annotations every annotation on every page, in drawing order (bottom first).
 * @property nextId the id the next new annotation gets; only ever grows, so ids are never reused,
 *   not even after undo.
 */
@Serializable
data class AnnotationDocument(
    @SerialName("a") val annotations: List<Annotation> = emptyList(),
    @SerialName("n") val nextId: Long = 1L
) {

    /** True when there is nothing to save. */
    val isEmpty: Boolean get() = annotations.isEmpty()

    /**
     * The annotations on one page, in drawing order (what the drawing layer draws for that page).
     *
     * @param pageIndex zero-based page.
     */
    fun onPage(pageIndex: Int): List<Annotation> = annotations.filter { it.pageIndex == pageIndex }

    /**
     * The annotation with [id], or null when it isn't in the document (deleted, or undone).
     *
     * @param id the annotation's id.
     */
    fun find(id: AnnotationId): Annotation? = annotations.firstOrNull { it.id == id }

    /**
     * Position of [id] in the drawing order, or -1.
     *
     * @param id the annotation's id.
     */
    fun indexOf(id: AnnotationId): Int = annotations.indexOfFirst { it.id == id }

    /**
     * This document with the next id taken.
     *
     * @return the id to give a new annotation, and the document that will not hand it out again.
     */
    fun takeId(): Pair<AnnotationId, AnnotationDocument> = AnnotationId(nextId) to copy(nextId = nextId + 1)

    /**
     * This document with [annotation] inserted at [index] in the drawing order.
     *
     * @param annotation the annotation to add; its id must not already be in the document.
     * @param index where to insert, clamped to the list (undoing a delete puts it back in place).
     */
    fun inserted(annotation: Annotation, index: Int = annotations.size): AnnotationDocument {
        val at = index.coerceIn(0, annotations.size)
        return copy(annotations = annotations.toMutableList().apply { add(at, annotation) })
    }

    /**
     * This document without the annotation [id] (unchanged when it isn't there).
     *
     * @param id the annotation to remove.
     */
    fun removed(id: AnnotationId): AnnotationDocument = copy(annotations = annotations.filterNot { it.id == id })

    /**
     * This document with the annotation of the same id swapped for [annotation], in the same place
     * in the drawing order (unchanged when no annotation has that id).
     *
     * @param annotation the new version.
     */
    fun replaced(annotation: Annotation): AnnotationDocument =
        copy(annotations = annotations.map { if (it.id == annotation.id) annotation else it })

    /** Counts only: annotations hold user text (ADR-007). */
    override fun toString(): String = "AnnotationDocument(${annotations.size} annotations, nextId=$nextId)"
}
