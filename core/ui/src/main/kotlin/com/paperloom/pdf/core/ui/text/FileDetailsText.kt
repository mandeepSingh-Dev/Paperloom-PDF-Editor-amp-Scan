/**
 * Builds the "2.4 MB · Today" line shown under a file name (`core:ui`, text helpers, P5.4).
 *
 * Shared by every screen that lists files outside the Files tab (Home's Recent card first; later
 * pickers and results). It returns a [UiText] so ViewModels can build it without a `Context`.
 * The Files tab (P5.1) still has its own internal copy, `FileDetailsFormatter`, with identical
 * output; it can switch to this one in a later clean-up.
 */
package com.paperloom.pdf.core.ui.text

import android.text.format.DateFormat
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.ui.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formats file size and date for list rows. */
object FileDetailsText {

    /**
     * "size · date", or just one of them when the other is unknown.
     *
     * @param sizeBytes file size, or a negative value when unknown.
     * @param dateMillis the date to show (last change or last opened, epoch ms); ≤ 0 when unknown.
     * @param nowMillis current time, for "Today" / "Yesterday".
     * @param zone time zone for day boundaries.
     * @param locale decides the day/month order.
     * @return the line; empty text when both parts are unknown. Never fails.
     */
    fun details(
        sizeBytes: Long,
        dateMillis: Long,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): UiText {
        val size = sizeBytes.takeIf { it >= 0 }?.let { UiText.FileSize(it) }
        val date = date(dateMillis, nowMillis, zone, locale)
        return when {
            size != null && date != null -> UiText.Resource(R.string.file_details, listOf(size, date))
            size != null -> size
            date != null -> date
            else -> UiText.Raw("")
        }
    }

    /**
     * "Today", "Yesterday", "27 Nov" (this year) or "27 Nov 2025", in the locale's order.
     *
     * @return null for an unknown date (≤ 0).
     */
    fun date(dateMillis: Long, nowMillis: Long, zone: ZoneId, locale: Locale): UiText? {
        if (dateMillis <= 0) return null
        val day = Instant.ofEpochMilli(dateMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return when {
            day == today -> UiText.Resource(R.string.file_date_today)

            day == today.minusDays(1) -> UiText.Resource(R.string.file_date_yesterday)

            else -> {
                // getBestDateTimePattern orders day and month the way the locale expects
                // ("27 Nov" in en-IN, "Nov 27" in en-US) instead of hard-coding one order.
                val skeleton = if (day.year == today.year) SKELETON_SAME_YEAR else SKELETON_OTHER_YEAR
                val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
                UiText.Raw(DateTimeFormatter.ofPattern(pattern, locale).format(day))
            }
        }
    }

    private const val SKELETON_SAME_YEAR = "dMMM"
    private const val SKELETON_OTHER_YEAR = "dMMMyyyy"
}
