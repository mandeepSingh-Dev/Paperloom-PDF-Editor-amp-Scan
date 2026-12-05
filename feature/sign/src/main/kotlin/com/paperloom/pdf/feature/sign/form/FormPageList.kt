/**
 * The form's pages (`feature:sign`, P12.3 form fill, canvas `FormFill`).
 *
 * - [FormBody]: the kit `SkeletonLoader` while the file opens, the kit `ErrorView` when it can't be opened (an XFA
 *   form shows catalogue E23 "Form not supported"), the kit `EmptyView` when the PDF has no fillable fields, else
 *   the page list.
 * - The page list: the canvas banner ("This PDF has 6 fillable fields", kit `NoticeCard`) then every page as a kit
 *   `PdfPageImage` in a `LazyColumn` (only visible pages render) with a `FormFieldLayer` on top. When the ViewModel
 *   asks (previous / next, the required-field check) the list scrolls so the focused field's first box sits near the
 *   top, above the keyboard. Tapping a field doesn't scroll (it is already in view).
 */
package com.paperloom.pdf.feature.sign.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.form.FormWidget
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.NoticeCard
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.sign.R
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Loading skeleton, error view, "no fields" view, or the pages.
 *
 * @param state what to show.
 * @param onEvent taps on fields and the views' buttons.
 * @param modifier size and position.
 */
@Composable
internal fun FormBody(state: FormFillUiState, onEvent: (FormFillEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val error = state.error
    val viewModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = spacing.screenHorizontal, vertical = spacing.lg)
    when {
        state.isLoading -> SkeletonLoader(rowCount = SKELETON_ROWS, modifier = viewModifier)

        error != null -> ErrorView(
            message = error,
            onAction = { onEvent(FormFillEvent.ErrorAction(it)) },
            modifier = viewModifier
        )

        state.fields.isEmpty() -> EmptyView(
            title = stringResource(R.string.form_empty_title),
            modifier = viewModifier,
            body = stringResource(R.string.form_empty_body),
            icon = painterResource(UiR.drawable.ic_tool_form),
            actionText = stringResource(R.string.form_close),
            onAction = { onEvent(FormFillEvent.Close) }
        )

        else -> FormPageList(state = state, onEvent = onEvent, modifier = modifier)
    }
}

/** The banner and every page with its field boxes (see the file header). */
@Composable
private fun FormPageList(state: FormFillUiState, onEvent: (FormFillEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val density = LocalDensity.current
    val listState = rememberLazyListState()
    var widthPx by remember { mutableIntStateOf(0) }
    val currentState by rememberUpdatedState(state)
    // Each field's boxes grouped by page, rebuilt only when the fields change (not on every keystroke).
    val byPage = remember(state.fields) { widgetsByPage(state.fields) }
    LaunchedEffect(state.scrollRequest) {
        val target = currentState.focused?.widgets?.firstOrNull() ?: return@LaunchedEffect
        val page = currentState.pages.getOrNull(target.pageIndex) ?: return@LaunchedEffect
        // The page item is the list width minus its side padding; its height follows the page's shape.
        val pageWidthPx = widthPx - with(density) { (spacing.md * 2).toPx() }
        val boxTopPx = target.bounds.top * pageWidthPx / page.aspectRatio
        val marginPx = with(density) { spacing.xl.toPx() }
        listState.animateScrollToItem(target.pageIndex + PAGES_OFFSET, (boxTopPx - marginPx).toInt().coerceAtLeast(0))
    }
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { widthPx = it.width },
        contentPadding = PaddingValues(vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        item(key = BANNER_KEY) {
            NoticeCard(
                text = pluralStringResource(R.plurals.form_banner, state.fields.size, state.fields.size),
                modifier = Modifier.padding(horizontal = spacing.md)
            )
        }
        items(count = state.pages.size, key = { it }) { index ->
            val page = state.pages[index]
            Box(modifier = Modifier.padding(horizontal = spacing.md)) {
                PdfPageImage(
                    model = if (widthPx > 0) state.pageImage(index, widthPx) else null,
                    aspectRatio = page.aspectRatio,
                    contentDescription = stringResource(R.string.sign_cd_page, index + 1, state.pages.size)
                )
                FormFieldLayer(
                    widgets = byPage[index].orEmpty(),
                    state = state,
                    pageWidthPt = page.widthPt,
                    onEvent = onEvent,
                    modifier = Modifier.matchParentSize()
                )
            }
        }
    }
}

/** Every field's boxes, grouped by page index. */
private fun widgetsByPage(fields: List<FormField>): Map<Int, List<Pair<FormField, FormWidget>>> =
    fields.flatMap { field -> field.widgets.map { field to it } }.groupBy { it.second.pageIndex }

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 4

/** List key of the banner item. */
private const val BANNER_KEY = "banner"

/** Items before the first page (the banner). */
private const val PAGES_OFFSET = 1
