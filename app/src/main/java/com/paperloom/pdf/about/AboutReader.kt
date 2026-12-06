/**
 * Offline About document reader (:app). Displays packaged texts using the shared sheet and error view.
 */
package com.paperloom.pdf.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

private const val SHEET_FRACTION = 0.75f
private val paragraphBreak = Regex("\\n[ \\t]*\\n")

/**
 * Displays the selected offline document or an activity launch error.
 *
 * @param state loading, document content or error.
 * @param onEvent closes or retries the reader.
 * @param modifier applied to the visible sheet or dialog.
 */
@Composable
internal fun AboutReader(state: AboutState, onEvent: (AboutEvent) -> Unit, modifier: Modifier = Modifier) {
    val dismiss = { onEvent(AboutEvent.Dismiss) }
    val document = state.document
    if (document != null) {
        AppBottomSheet(onDismissRequest = dismiss, modifier = modifier, title = stringResource(document.titleRes)) {
            val error = state.error
            val sections = state.sections
            when {
                error != null -> ErrorView(message = error, onAction = { onEvent(AboutEvent.Read(document)) })
                sections != null -> NoticeText(sections)
                else -> SkeletonLoader()
            }
        }
    } else {
        state.error?.let {
            AppDialog(
                message = it.copy(primaryAction = null, secondaryAction = null),
                onAction = { dismiss() },
                onDismissRequest = dismiss,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun NoticeText(sections: List<String>, modifier: Modifier = Modifier) {
    val paragraphs = remember(sections) {
        sections.flatMap { section -> section.trim().split(paragraphBreak) }
    }
    LazyColumn(
        modifier = modifier.fillMaxHeight(SHEET_FRACTION),
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        items(paragraphs) { paragraph ->
            Text(
                text = paragraph,
                color = PaperloomTheme.colors.content,
                style = PaperloomTheme.typography.bodyMedium
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun AboutErrorPreview() {
    PaperloomTheme(reduceMotion = true) {
        AboutReader(AboutState(error = AppError.Unknown().toUiMessage()), {})
    }
}
