/**
 * Date text for form fill's date fields (`core:model`, P12.3 form fill).
 *
 * PDF forms describe a date field's format with Acrobat's JavaScript (`AFDate_FormatEx("mm/dd/yyyy")`),
 * whose letters differ from Java's: `m` is the month and `M` the minute. [FormDateFormat] turns
 * such a format into a `java.time` pattern and formats the day the user picked with it, so the
 * written text matches what the form expects (and what Acrobat would accept). Digits and month
 * names are always written in English / Latin digits: v1 text writing is Latin-only (BUILD_PLAN
 * §9.6). Pure Kotlin.
 */
package com.paperloom.pdf.core.model.form

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min

/** Acrobat date formats → text. */
object FormDateFormat {

    /** The format used in the United States when the file names none. */
    const val US_DEFAULT: String = "mm/dd/yyyy"

    /** The format used everywhere else when the file names none. */
    const val DEFAULT: String = "dd/mm/yyyy"

    /** Region code that writes the month first. */
    private const val US_REGION = "US"

    /** Runs of these many letters or more name a full month / weekday / four-digit year. */
    private const val LONG_RUN = 4

    /** Runs of three letters name a short month or weekday. */
    private const val SHORT_RUN = 3

    /** Longest run of day, hour, minute and second letters Java understands. */
    private const val TWO = 2

    /** Pattern used when a file's format can't be read. */
    private const val ISO_PATTERN = "yyyy-MM-dd"

    /**
     * The format to use when the file names none.
     *
     * @param region the device's region code (`Locale.getDefault().country`).
     * @return [US_DEFAULT] for "US", else [DEFAULT].
     */
    fun defaultFor(region: String): String = if (region.equals(US_REGION, ignoreCase = true)) US_DEFAULT else DEFAULT

    /**
     * Writes a day as text in an Acrobat format.
     *
     * @param epochDay the day (days since 1970-01-01).
     * @param acrobatFormat the field's format, e.g. "dd-mmm-yyyy".
     * @return the text, e.g. "05-Dec-2026"; an ISO date when the format can't be used.
     */
    fun format(epochDay: Long, acrobatFormat: String): String {
        val day = LocalDate.ofEpochDay(epochDay)
        val formatter = try {
            DateTimeFormatter.ofPattern(toJavaPattern(acrobatFormat), Locale.US)
        } catch (_: IllegalArgumentException) {
            DateTimeFormatter.ofPattern(ISO_PATTERN, Locale.US)
        }
        return day.format(formatter)
    }

    /**
     * Turns an Acrobat date format into a `java.time` pattern, one run of equal letters at a time;
     * everything that isn't a known letter is kept as literal text.
     *
     * @param acrobat e.g. "mm/dd/yyyy".
     * @return e.g. "MM/dd/yyyy".
     */
    fun toJavaPattern(acrobat: String): String {
        val out = StringBuilder()
        var start = 0
        while (start < acrobat.length) {
            var end = start
            while (end < acrobat.length && acrobat[end] == acrobat[start]) end++
            out.append(mapRun(acrobat[start], end - start))
            start = end
        }
        return out.toString()
    }

    /** One run of [count] × [letter] in Java's letters (see [toJavaPattern]). */
    private fun mapRun(letter: Char, count: Int): String = when (letter) {
        // Acrobat: m = month, M = minute (Java has them the other way round).
        'm' -> "M".repeat(min(count, LONG_RUN))
        'M' -> "m".repeat(min(count, TWO))
        'd' -> when {
            count >= LONG_RUN -> "EEEE"
            count == SHORT_RUN -> "EEE"
            else -> "d".repeat(count)
        }
        'y' -> if (count >= LONG_RUN) "yyyy" else "yy"
        'H', 'h', 's' -> letter.toString().repeat(min(count, TWO))
        't' -> "a"
        else -> literal(letter.toString().repeat(count))
    }

    /** [text] as literal pattern text: letters and Java's reserved signs are quoted. */
    private fun literal(text: String): String =
        if (text.any { it.isLetter() || it in RESERVED }) "'" + text.replace("'", "''") + "'" else text

    /** Signs `DateTimeFormatter` reads as pattern syntax. */
    private const val RESERVED = "'[]{}#"
}
