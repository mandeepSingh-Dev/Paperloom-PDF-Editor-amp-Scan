/**
 * Text to show to the user, described without an Android `Context` (`core:common`, P2.1).
 *
 * ViewModels and mappers build `UiText` from string-resource ids; the UI resolves it with
 * `UiText.asString()` in `core:ui`. This keeps user-facing text in `strings.xml` (CLAUDE.md) while
 * ViewModels stay testable on the JVM.
 */
package com.paperloom.pdf.core.common.text

/** User-facing text that is resolved to a string at display time. */
sealed interface UiText {

    /**
     * A string resource with optional format arguments. Arguments may themselves be [UiText]
     * (resolved recursively), e.g. a [FileSize] inside "Free up about %1$s".
     */
    data class Resource(val resId: Int, val args: List<Any> = emptyList()) : UiText

    /** A plurals resource chosen by [count]; [args] fill its placeholders. */
    data class Plural(val resId: Int, val count: Int, val args: List<Any> = emptyList()) : UiText

    /**
     * Text that is already user-facing and must not be translated, e.g. the user's own file name
     * shown on screen. Never use it for app messages, which belong in `strings.xml`.
     */
    data class Raw(val value: String) : UiText

    /** A byte count shown in the device's locale, e.g. "40 MB". */
    data class FileSize(val bytes: Long) : UiText
}
