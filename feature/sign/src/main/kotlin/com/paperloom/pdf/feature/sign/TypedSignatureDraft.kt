/**
 * Typed signature editor state and actions in the Fill & Sign feature.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.toArgb
import com.paperloom.pdf.core.model.signature.SignatureDrawing
import com.paperloom.pdf.core.model.signature.TypedSignature
import com.paperloom.pdf.core.model.signature.TypedSignatureStyle
import com.paperloom.pdf.core.ui.theme.PaperloomInks

/**
 * Unsaved input for the typed editor.
 *
 * @property name the private name as entered.
 * @property style the selected typeface.
 * @property inkIndex index in the shared signature ink palette.
 */
@Immutable
data class TypedSignatureDraft(
    val name: String = "",
    val style: TypedSignatureStyle = TypedSignatureStyle.Script,
    val inkIndex: Int = 0
) {
    /** True once there is text to save. */
    internal val canSave: Boolean get() = name.isNotBlank()

    /** Returns a signature for the shared library, or null for blank input. */
    internal fun toDrawing(): SignatureDrawing? = if (canSave) {
        SignatureDrawing(
            padWidth = 0f,
            padHeight = 0f,
            colorArgb = PaperloomInks.signatureSwatches[inkIndex].toArgb(),
            strokes = emptyList(),
            typed = TypedSignature(name.trim(), style)
        )
    } else {
        null
    }

    /** Keeps private signature text out of state diagnostics. */
    override fun toString(): String = "TypedSignatureDraft(<redacted>)"
}

/** Editor events for the typed-signature screen. */
internal sealed interface TypedSignatureEvent : SignEvent {
    /** Shows the typed editor. */
    data object Open : TypedSignatureEvent

    /** Returns to the signature sheet and drops the typed draft. */
    data object Close : TypedSignatureEvent

    /** The name field changed to [value]. */
    data class NameChanged(val value: String) : TypedSignatureEvent {
        /** Keeps private signature text out of event diagnostics. */
        override fun toString(): String = "NameChanged(<redacted>)"
    }

    /** The radio row for [style] was tapped. */
    data class StyleSelected(val style: TypedSignatureStyle) : TypedSignatureEvent

    /** The dot at [index] in the shared ink palette was tapped. */
    data class InkSelected(val index: Int) : TypedSignatureEvent

    /** Saves the typed signature to the library. */
    data object Save : TypedSignatureEvent
}

/** Caps text work while leaving space for long names. */
private const val MAX_SIGNATURE_NAME = 64

/**
 * Turns [input] into one bounded line, keeping Unicode surrogate pairs intact.
 *
 * @return the normalized draft name.
 */
private fun limitTypedName(input: String): String {
    val count = Character.codePointCount(input, 0, input.length).coerceAtMost(MAX_SIGNATURE_NAME)
    return input.substring(0, Character.offsetByCodePoints(input, 0, count))
        .replace('\n', ' ')
        .replace('\r', ' ')
        .replace('\t', ' ')
}

/**
 * Reduces a typed editor [event] without altering the library or ink on the drawing pad.
 *
 * @return the next screen state. Save is handled by the ViewModel.
 */
internal fun SignUiState.reduceTypedEvent(event: TypedSignatureEvent): SignUiState {
    if (isSaving) return this
    val draft = typedDraft
    return when (event) {
        TypedSignatureEvent.Open -> copy(typedDraft = TypedSignatureDraft(inkIndex = inkIndex))
        TypedSignatureEvent.Close -> copy(typedDraft = null)
        is TypedSignatureEvent.NameChanged -> copy(typedDraft = draft?.copy(name = limitTypedName(event.value)))
        is TypedSignatureEvent.StyleSelected -> copy(typedDraft = draft?.copy(style = event.style))
        is TypedSignatureEvent.InkSelected -> {
            val ink = event.index.coerceIn(PaperloomInks.signatureSwatches.indices)
            copy(typedDraft = draft?.copy(inkIndex = ink))
        }
        TypedSignatureEvent.Save -> this
    }
}
