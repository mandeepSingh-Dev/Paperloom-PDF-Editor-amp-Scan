/**
 * Empty state (`core:ui`, component, P3.4, ADR-009 §3).
 *
 * "No PDFs yet", "No results", "Nothing in favourites". Illustration, title, optional body and an
 * optional action that leads out of the empty state ("Open a PDF"). Every screen's empty state
 * uses this (BUILD_PLAN §2 Step DoD: loading, empty, error and success states).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Empty-state view, centred in the space it gets.
 *
 * @param title what's empty ("No PDFs yet").
 * @param modifier size and position.
 * @param body optional hint on what to do next.
 * @param icon illustration icon; an open folder by default.
 * @param actionText label of the optional primary action.
 * @param onAction called when the action is tapped; the button shows only when both this and
 *   [actionText] are set.
 */
@Composable
fun EmptyView(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    icon: Painter = painterResource(R.drawable.ic_folder_open),
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.xl, vertical = spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.xs, Alignment.CenterVertically)
    ) {
        StateIllustration(icon = icon, tint = colors.primary)
        Spacer(modifier = Modifier.height(spacing.xs))
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = PaperloomTheme.typography.titleLarge,
            color = colors.content,
            textAlign = TextAlign.Center
        )
        if (body != null) {
            Text(
                text = body,
                style = PaperloomTheme.typography.bodyMedium,
                color = colors.contentMuted,
                textAlign = TextAlign.Center
            )
        }
        if (actionText != null && onAction != null) {
            Spacer(modifier = Modifier.height(spacing.sm))
            PrimaryButton(text = actionText, onClick = onAction)
        }
    }
}

@PreviewLightDark
@Composable
private fun EmptyViewPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            EmptyView(
                title = "No PDFs yet",
                body = "PDFs you open or create will show up here.",
                actionText = "Open a PDF",
                onAction = {}
            )
        }
    }
}
