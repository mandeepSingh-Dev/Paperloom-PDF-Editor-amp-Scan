/**
 * Builds the "2.4 MB · Today" line under each file name (`feature:files`, P5.1).
 *
 * Page counts from the canvas ("3 pages") are left out on purpose: counting pages means opening
 * every PDF, too slow for a 500-file library. They show in the file actions sheet (P5.2) instead.
 */
package com.paperloom.pdf.feature.files

import android.text.format.DateFormat
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.model.file.FileEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formats file details for the list. */
internal object FileDetailsFormatter {

    /**
     * "size · date", or just one of them when the provider didn't report the other.
     *
     * @param nowMillis current time, for "Today" / "Yesterday".
     */
    fun details(
        entry: FileEntry,
        nowMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): UiText {
        val size = entry.sizeBytes.takeIf { it >= 0 }?.let { UiText.FileSize(it) }
        val date = date(entry.lastModifiedMillis, nowMillis, zone, locale)
        return when {
            size != null && date != null -> UiText.Resource(R.string.files_details, listOf(size, date))
            size != null -> size
            date != null -> date
            else -> UiText.Raw("")
        }
    }

    /**
     * "Today", "Yesterday", "27 Nov" (this year) or "27 Nov 2025", in the user's locale order.
     *
     * @return null for an unknown date.
     */
    fun date(modifiedMillis: Long, nowMillis: Long, zone: ZoneId, locale: Locale): UiText? {
        if (modifiedMillis <= 0) return null
        val day = Instant.ofEpochMilli(modifiedMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return when {
            day == today -> UiText.Resource(R.string.files_date_today)

            day == today.minusDays(1) -> UiText.Resource(R.string.files_date_yesterday)

            else -> {
                // getBestDateTimePattern orders day/month the way the locale expects ("27 Nov" in
                // en-IN, "Nov 27" in en-US) instead of hard-coding one order.
                val skeleton = if (day.year == today.year) SKELETON_SAME_YEAR else SKELETON_OTHER_YEAR
                val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
                UiText.Raw(DateTimeFormatter.ofPattern(pattern, locale).format(day))
            }
        }
    }

    private const val SKELETON_SAME_YEAR = "dMMM"
    private const val SKELETON_OTHER_YEAR = "dMMMyyyy"
}
