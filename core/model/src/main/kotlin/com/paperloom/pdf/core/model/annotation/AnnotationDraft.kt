/**
 * The auto-saved Annotate draft and its one-string form (`core:model`, P11.6 save flow).
 *
 * Annotate saves its annotations every 10 s while they are unsaved, so a crash or a killed app
 * loses nothing: the next time the same PDF is annotated, the screen offers to restore them.
 * `core:data`'s draft repository stores [AnnotationDraftCodec.encode]'s text in app-private
 * storage and reads it back with [AnnotationDraftCodec.decode]. The JSON library lives in this
 * module already (`ToolOptions`), so no other module needs it.
 */
package com.paperloom.pdf.core.model.annotation

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * One document's unsaved annotations.
 *
 * @property sessionTag the editing session's tag: the annotation writer names each annotation
 *   `paperloom-<tag>-<id>`, so a later save of the same session replaces what an earlier save
 *   wrote instead of adding it twice. Kept with the draft, so a restored session keeps it too.
 * @property document the annotations (with picture URIs pointing at the draft's own copies).
 */
@Serializable
data class AnnotationDraft(
    @SerialName("t") val sessionTag: String,
    @SerialName("d") val document: AnnotationDocument
) {
    /** Counts only: annotation text and picture URIs are private (ADR-007). */
    override fun toString(): String = "AnnotationDraft(${document.annotations.size} annotations)"
}

/** Encodes [AnnotationDraft]s to one JSON string and back. */
object AnnotationDraftCodec {

    /** Lenient enough for a draft written by an older version (unknown keys are ignored). */
    private val json = Json { ignoreUnknownKeys = true }

    /**
     * @param draft the draft to store.
     * @return its JSON text.
     */
    fun encode(draft: AnnotationDraft): String = json.encodeToString(AnnotationDraft.serializer(), draft)

    /**
     * @param text JSON written by [encode].
     * @return the draft, or null when [text] is damaged or from an unknown format (the draft is then
     *   dropped; there is nothing to restore).
     */
    fun decode(text: String): AnnotationDraft? = try {
        json.decodeFromString(AnnotationDraft.serializer(), text)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
