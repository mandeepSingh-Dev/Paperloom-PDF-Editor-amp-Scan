/**
 * Debounced click APIs (`core:ui`, motion, P3.1b, ADR-009 §2). Every clickable in the app uses
 * one of these (CLAUDE.md):
 *
 * - [rememberDebouncedOnClick] wraps a lambda; use it for Material widgets that take `onClick`
 *   (`Button(onClick = rememberDebouncedOnClick { … })`).
 * - [debouncedClickable] is a drop-in for `Modifier.clickable` on custom surfaces (tiles, rows).
 *   Pair it with `pressScale` through a shared `interactionSource` for press feedback.
 */
package com.paperloom.pdf.core.ui.motion

import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.semantics.Role

/**
 * Returns a click handler that ignores taps within [debounceMillis] of the last accepted one.
 * The returned lambda is stable across recompositions and always calls the latest [onClick].
 */
@Composable
fun rememberDebouncedOnClick(
    debounceMillis: Long = ClickDebouncer.DEFAULT_WINDOW_MILLIS,
    onClick: () -> Unit
): () -> Unit {
    val currentOnClick by rememberUpdatedState(onClick)
    val debouncer = remember(debounceMillis) { ClickDebouncer(debounceMillis) }
    return remember(debouncer) { { if (debouncer.tryAcquire()) currentOnClick() } }
}

/**
 * `Modifier.clickable` with debouncing, ripple and accessibility semantics.
 *
 * @param enabled false disables clicks and announces the element as disabled.
 * @param onClickLabel TalkBack action label, e.g. "Open file" (from strings.xml).
 * @param role semantic role announced by TalkBack (button, tab, checkbox…).
 * @param interactionSource share with `pressScale` so both react to the same presses; one is
 *   created if null.
 * @param indication visual press feedback; Material ripple by default, null for none.
 * @param debounceMillis minimum gap between accepted clicks.
 * @param onClick runs at most once per window.
 */
// `composed` is needed to remember the debouncer per element; Modifier.Node can't wrap the
// internal clickable node. Revisit if Compose exposes a public clickable node.
@Suppress("ktlint:compose:modifier-composed-check")
fun Modifier.debouncedClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    indication: Indication? = null,
    debounceMillis: Long = ClickDebouncer.DEFAULT_WINDOW_MILLIS,
    onClick: () -> Unit
): Modifier = composed(
    inspectorInfo = {
        name = "debouncedClickable"
        properties["enabled"] = enabled
        properties["debounceMillis"] = debounceMillis
    }
) {
    val debounced = rememberDebouncedOnClick(debounceMillis, onClick)
    val source = interactionSource ?: remember { MutableInteractionSource() }
    clickable(
        interactionSource = source,
        indication = indication ?: ripple(),
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = debounced
    )
}
