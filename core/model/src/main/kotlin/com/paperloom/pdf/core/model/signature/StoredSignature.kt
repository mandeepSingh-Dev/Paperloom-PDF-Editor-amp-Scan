/**
 * A saved signature as the app reads it back (`core:model`, P12.1 signature pad).
 *
 * Returned by `core:domain`'s `SignatureRepository`: the P4.5 index record (id, default flag,
 * date) joined with the files `core:data` keeps in app-private storage. The pad draws [drawing]
 * as vectors; signature placement (P12.2) puts the PNG at [imageUri] on the page.
 */
package com.paperloom.pdf.core.model.signature

/**
 * One saved signature.
 *
 * @property id index id (`SavedSignature.id`).
 * @property isDefault true for the signature offered first; at most one is default.
 * @property createdMillis when it was saved (epoch ms).
 * @property drawing its vector strokes.
 * @property imageUri `file://` URI of its transparent PNG, cropped to the ink, in app-private
 *   storage. Never logged (ADR-007).
 */
data class StoredSignature(
    val id: Long,
    val isDefault: Boolean,
    val createdMillis: Long,
    val drawing: SignatureDrawing,
    val imageUri: String
) {
    /** Hides the URI and the drawing (ADR-007). */
    override fun toString(): String = "StoredSignature(id=$id, default=$isDefault)"
}
