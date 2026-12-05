/**
 * The placement layout of Fill & Sign (`feature:sign`, P12.2 signature placement, canvas
 * `SignPlacement`).
 *
 * Shown by `SignContent` when the route names a document: the top bar (back, "Place signature",
 * "Pinch to resize · drag to move"), the pages with their placed signatures (`SignPageList`) on the
 * canvas's grey backdrop, and the floating dark dock (`SignDock`) at the bottom. While the file
 * opens, the kit `SkeletonLoader`; when it can't be opened, the kit `ErrorView`. Stateless.
 */
package com.paperloom.pdf.feature.sign

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.R as UiR

/**
 * The placement screen's layout.
 *
 * @param state the whole screen state (for the ink dot: the sheet's selected signature).
 * @param doc the document part of [state].
 * @param onEvent every tap and gesture.
 * @param modifier position; fills the screen.
 * @param snackbarHostState host for the screen's messages (above the dock), or null (previews).
 */
@Composable
internal fun SignPlacementContent(
    state: SignUiState,
    doc: SignDocumentState,
    onEvent: (SignEvent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState? = null
) {
    val spacing = PaperloomTheme.spacing
    val ink = state.signatures.firstOrNull { it.id == state.selectedId }?.let { Color(it.drawing.colorArgb) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PaperloomTheme.colors.surfaceVariant)
    ) {
        PlacementTopBar(onBack = { onEvent(SignEvent.Close) })
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            PlacementBody(doc = doc, onEvent = onEvent)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.sm)
            ) {
                snackbarHostState?.let { AppSnackbarHost(hostState = it) }
                if (doc.pages.isNotEmpty()) SignDock(doc = doc, inkColor = ink, onEvent = onEvent)
            }
        }
    }
}

/** Back, "Place signature" and the hint line (canvas top bar). */
@Composable
private fun PlacementTopBar(onBack: () -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .statusBarsPadding()
            .padding(start = spacing.xs, end = spacing.md, top = spacing.xs, bottom = spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_arrow_back),
            contentDescription = stringResource(UiR.string.cd_navigate_back),
            onClick = onBack
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.sign_place_title),
                style = PaperloomTheme.textStyles.sectionTitle,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.sign_place_hint),
                style = PaperloomTheme.typography.bodySmall,
                color = colors.contentMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Loading skeleton, error view, or the pages. */
@Composable
private fun PlacementBody(doc: SignDocumentState, onEvent: (SignEvent) -> Unit) {
    val spacing = PaperloomTheme.spacing
    val error = doc.error
    when {
        doc.isLoading -> SkeletonLoader(
            rowCount = SKELETON_ROWS,
            modifier = Modifier.padding(vertical = spacing.lg)
        )

        error != null -> ErrorView(
            message = error,
            onAction = { onEvent(SignEvent.ErrorAction(it)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg)
        )

        else -> {
            // Room under the last page for the floating dock (two touch targets) and the nav bar.
            val navBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            SignPageList(
                doc = doc,
                onEvent = onEvent,
                contentPadding = PaddingValues(
                    top = spacing.lg,
                    bottom = navBar + spacing.minTouchTarget * 2 + spacing.lg
                )
            )
        }
    }
}

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 4
