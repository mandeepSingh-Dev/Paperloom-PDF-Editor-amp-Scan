/**
 * Shared localized labels for selecting, drawing and saving stamps (feature:annotate, P16.1).
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.model.annotation.StampKind
import java.text.DateFormat
import java.util.Date

/** @return labels for all standard and dynamic stamp kinds, in the app language. */
@Composable
internal fun stampLabels(): Map<StampKind, String> = StampKind.entries.associateWith {
    stringResource(
        when (it) {
            StampKind.Approved -> R.string.annotate_stamp_approved
            StampKind.Rejected -> R.string.annotate_stamp_rejected
            StampKind.Draft -> R.string.annotate_stamp_draft
            StampKind.Confidential -> R.string.annotate_stamp_confidential
            StampKind.Paid -> R.string.annotate_stamp_paid
            StampKind.Received -> R.string.annotate_stamp_received
            StampKind.Void -> R.string.annotate_stamp_void
            StampKind.Date -> R.string.annotate_stamp_date
            StampKind.DateTime -> R.string.annotate_stamp_date_time
            StampKind.Custom -> R.string.annotate_stamp_custom
        }
    )
}

/** @return the stamp wording frozen at [nowMillis], or null for a standard localized label. */
internal fun StampSelection.placedLabel(nowMillis: Long): String? = when (kind) {
    StampKind.Date -> DateFormat.getDateInstance().format(Date(nowMillis))
    StampKind.DateTime -> DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(nowMillis))
    else -> label
}

/** Maximum custom stamp label length shared by input validation and placement. */
internal const val MAX_STAMP_LABEL = 40
