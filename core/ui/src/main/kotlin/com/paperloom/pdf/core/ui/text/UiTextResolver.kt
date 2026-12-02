/**
 * Turns [UiText] into a displayable string (`core:ui`, P2.1).
 *
 * Use `text.asString()` inside composables, or `text.asString(context)` elsewhere in the UI
 * layer (e.g. building a notification). Nested `UiText` arguments are resolved first, so
 * "Free up about %1$s" with a `FileSize` argument becomes "Free up about 40 MB".
 */
package com.paperloom.pdf.core.ui.text

import android.content.Context
import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import com.paperloom.pdf.core.common.text.UiText

/** Resolves this text with the current composition's context. */
@Composable
@ReadOnlyComposable
fun UiText.asString(): String = asString(LocalContext.current)

/** Resolves this text with [context]'s resources and locale. */
fun UiText.asString(context: Context): String = when (this) {
    is UiText.Raw -> value
    is UiText.Resource -> context.getString(resId, *args.resolve(context))
    is UiText.Plural -> context.resources.getQuantityString(resId, count, *args.resolve(context))
    is UiText.FileSize -> Formatter.formatShortFileSize(context, bytes)
}

/** Resolves nested [UiText] arguments; other arguments pass through unchanged. */
private fun List<Any>.resolve(context: Context): Array<Any> =
    map { arg -> if (arg is UiText) arg.asString(context) else arg }.toTypedArray()
