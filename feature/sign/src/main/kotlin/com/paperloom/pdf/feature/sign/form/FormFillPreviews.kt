/**
 * Light/dark previews of form fill (`feature:sign`, P12.3, canvas `FormFill`): the canvas's rental application with a
 * filled name, a focused address field (the bar shows its text box), a radio group, a date field and a tick box; and
 * the "no fillable fields" view. Sample data only (the page image itself doesn't render in previews).
 */
package com.paperloom.pdf.feature.sign.form

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.form.FormFieldKind
import com.paperloom.pdf.core.model.form.FormWidget
import com.paperloom.pdf.core.model.pdf.PageSize
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.search.NormalizedRect
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Height of a one-line sample box, as a fraction of the page. */
private const val BOX_HEIGHT = 0.035f

/** A one-line box from [left] to [right] at [top] (fractions of the page; named arguments: detekt MagicNumber). */
private fun previewBox(top: Float, left: Float, right: Float) =
    NormalizedRect(left = left, top = top, right = right, bottom = top + BOX_HEIGHT)

/** The canvas's fields. */
private val previewFields = listOf(
    FormField(
        id = "name",
        label = "Full name",
        kind = FormFieldKind.Text,
        widgets = listOf(FormWidget(pageIndex = 0, bounds = previewBox(top = 0.12f, left = 0.1f, right = 0.9f))),
        value = "Aarav Mehta",
        required = true
    ),
    FormField(
        id = "address",
        label = "Current address",
        kind = FormFieldKind.Text,
        widgets = listOf(FormWidget(pageIndex = 0, bounds = previewBox(top = 0.2f, left = 0.1f, right = 0.9f))),
        required = true
    ),
    FormField(
        id = "work",
        label = "Employment",
        kind = FormFieldKind.Radio,
        widgets = listOf(
            FormWidget(
                pageIndex = 0,
                bounds = previewBox(top = 0.28f, left = 0.1f, right = 0.14f),
                onValue = "Salaried"
            ),
            FormWidget(pageIndex = 0, bounds = previewBox(top = 0.28f, left = 0.4f, right = 0.44f), onValue = "Self")
        ),
        value = "Salaried"
    ),
    FormField(
        id = "move_in_date",
        label = "Move-in date",
        kind = FormFieldKind.Date,
        widgets = listOf(FormWidget(pageIndex = 0, bounds = previewBox(top = 0.36f, left = 0.1f, right = 0.9f))),
        required = true,
        dateFormat = "dd/mm/yyyy"
    ),
    FormField(
        id = "pets",
        label = "I have pets",
        kind = FormFieldKind.CheckBox,
        widgets = listOf(
            FormWidget(pageIndex = 0, bounds = previewBox(top = 0.44f, left = 0.1f, right = 0.14f), onValue = "Yes")
        )
    )
)

/** The canvas state: one A4 page, the address focused and half typed. */
private val previewState = FormFillUiState(
    document = PdfDocumentRef("file:///preview/rental.pdf"),
    pages = listOf(PageSize(widthPt = 595f, heightPt = 842f)),
    isLoading = false,
    fields = previewFields,
    values = mapOf("address" to "Lajpat Nagar, New Delhi"),
    focusedId = "address"
)

@PreviewLightDark
@Composable
private fun FormFillPreview() {
    PaperloomTheme {
        FormFillContent(state = previewState, onEvent = {})
    }
}

@PreviewLightDark
@Composable
private fun FormFillNoFieldsPreview() {
    PaperloomTheme {
        FormFillContent(state = previewState.copy(fields = emptyList(), focusedId = null), onEvent = {})
    }
}
