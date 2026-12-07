/**
 * In-memory PIN keypad draft. Compose receives only its length and number of entered digits.
 */
package com.paperloom.pdf.vault

/** Holds temporary pending and confirmation digits inside the ViewModel. */
internal class VaultPinDraft {
    private var digits = ""
    private var confirmation = ""

    /** Number of visible dots. */
    val size: Int get() = digits.length

    /** Appends [digit] up to the selected [capacity]. */
    fun add(digit: Char, capacity: Int) {
        if (digit in '0'..'9' && size < capacity) digits += digit
    }

    /** Removes the last digit. */
    fun delete() {
        digits = digits.dropLast(1)
    }

    /** Saves the first entry for confirmation and clears the keypad. */
    fun firstEntry() {
        confirmation = take()
    }

    /** Returns and clears the entered PIN. */
    fun take(): String = digits.also { digits = "" }

    /** Returns and clears a confirmed PIN, or null for a mismatch. */
    fun confirm(): String? {
        val second = take()
        val first = confirmation
        clear()
        return second.takeIf { it == first }
    }

    /** Drops both PIN inputs when leaving or locking. */
    fun clear() {
        digits = ""
        confirmation = ""
    }

    /** Never displays the pending or confirmed PIN in diagnostics. */
    override fun toString(): String = "VaultPinDraft(<redacted>)"
}
