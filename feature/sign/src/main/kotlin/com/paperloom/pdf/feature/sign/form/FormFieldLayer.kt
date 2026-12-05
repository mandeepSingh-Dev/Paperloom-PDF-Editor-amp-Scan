/**
 * The tinted field boxes over one page (`feature:sign`, P12.3 form fill, canvas `FormFill`).
 *
 * Each widget is a box at its fraction of the page (`FormWidget.bounds`), so it sits exactly on the page image at any
 * width. Looks from the canvas: paper white with an 8 % indigo tint and a pale indigo border; the focused field gets a
 * 2 dp indigo border and a soft 4 dp glow. The box is opaque, so the value stored in the file's own appearance never
 * shows through the new one. Inside: the current text (sized like 10 pt text on the page, smaller for short boxes,
 * one line unless the field is multi-line), the drop-down's chosen label, a tick for a ticked box or a dot for the
 * chosen radio option, all in ink black (same in both themes: the page is white). A tap sends `FieldTapped` with the
 * widget's "on" value. Stateless.
 */
package com.paperloom.pdf.feature.sign.form

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import com.paperloom.pdf.core.model.form.FormField
import com.paperloom.pdf.core.model.form.FormFieldKind
import com.paperloom.pdf.core.model.form.FormWidget
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.theme.PaperloomInks
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.sign.R
import com.paperloom.pdf.core.ui.R as UiR

/**
 * The field boxes of one page.
 *
 * @param widgets this page's boxes with their fields.
 * @param state values and focus.
 * @param pageWidthPt the page's width in points (for the text size).
 * @param onEvent receives `FieldTapped`.
 * @param modifier the page image's bounds.
 */
@Composable
internal fun FormFieldLayer(
    widgets: List<Pair<FormField, FormWidget>>,
    state: FormFillUiState,
    pageWidthPt: Float,
    onEvent: (FormFillEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        // Screen size of one PDF point on this page, for text that looks like it was typed on the page.
        val pointDp = maxWidth / pageWidthPt.coerceAtLeast(1f)
        for ((field, widget) in widgets) {
            val bounds = widget.bounds
            val width = maxWidth * (bounds.right - bounds.left)
            val height = maxHeight * (bounds.bottom - bounds.top)
            FieldBox(
                field = field,
                widget = widget,
                value = state.valueOf(field),
                focused = field.id == state.focusedId,
                textSize = if (field.multiline) pointDp * FIELD_TEXT_PT else min(pointDp * FIELD_TEXT_PT, height * FIT),
                onTap = { onEvent(FormEditEvent.FieldTapped(field.id, widget.onValue)) },
                modifier = Modifier
                    .offset(x = maxWidth * bounds.left, y = maxHeight * bounds.top)
                    .size(width = width, height = height)
            )
        }
    }
}

/** One widget's box (see the file header). */
@Composable
private fun FieldBox(
    field: FormField,
    widget: FormWidget,
    value: String,
    focused: Boolean,
    textSize: Dp,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(sizes.formFieldCorner)
    val label = if (field.required) stringResource(R.string.form_cd_required, field.label) else field.label
    Box(
        modifier = modifier
            .drawBehind {
                if (focused) {
                    // The canvas's glow ring, drawn outside the box.
                    val glow = sizes.formFocusGlow.toPx()
                    drawRoundRect(
                        color = PaperloomInks.formField.copy(alpha = PaperloomInks.FORM_FOCUS_GLOW_OPACITY),
                        topLeft = Offset(-glow, -glow),
                        size = Size(size.width + glow * 2, size.height + glow * 2),
                        cornerRadius = CornerRadius(sizes.formFieldCorner.toPx() + glow)
                    )
                }
            }
            .clip(shape)
            .background(PaperloomInks.paper)
            .background(PaperloomInks.formField.copy(alpha = if (focused) 0f else FILL_OPACITY))
            .border(
                width = if (focused) sizes.borderSelected else sizes.border,
                color = if (focused) PaperloomInks.formField else PaperloomInks.formFieldBorder,
                shape = shape
            )
            .debouncedClickable(role = roleOf(field.kind), onClickLabel = field.label, onClick = onTap)
            .semantics { contentDescription = label },
        contentAlignment = if (field.multiline) Alignment.TopStart else Alignment.CenterStart
    ) {
        FieldMark(field = field, widget = widget, value = value, textSize = textSize)
    }
}

/** What a box shows: text, the chosen option's label, a tick or a radio dot. */
@Composable
private fun BoxScope.FieldMark(field: FormField, widget: FormWidget, value: String, textSize: Dp) {
    when (field.kind) {
        FormFieldKind.CheckBox -> if (value.isNotEmpty()) {
            Icon(
                painter = painterResource(UiR.drawable.ic_check),
                contentDescription = null,
                tint = PaperloomInks.formText,
                modifier = Modifier
                    .fillMaxSize(MARK_FRACTION)
                    .align(Alignment.Center)
            )
        }
        FormFieldKind.Radio -> if (value.isNotEmpty() && value == widget.onValue) {
            Box(
                modifier = Modifier
                    .fillMaxSize(DOT_FRACTION)
                    .align(Alignment.Center)
                    .clip(CircleShape)
                    .background(PaperloomInks.formText)
            )
        }
        else -> {
            Text(
                text = shownText(field, value),
                color = PaperloomInks.formText,
                // Page text, so it follows the page's scale, not the system font size.
                fontSize = with(LocalDensity.current) { textSize.toSp() },
                maxLines = if (field.multiline) Int.MAX_VALUE else 1,
                softWrap = field.multiline,
                overflow = TextOverflow.Clip,
                modifier = Modifier.padding(horizontal = PaperloomTheme.sizes.border * 2)
            )
        }
    }
}

/** The text a text, date or drop-down box shows: a drop-down's chosen label, else the value itself. */
private fun shownText(field: FormField, value: String): String =
    field.choices.firstOrNull { it.value == value }?.label.takeIf { field.kind == FormFieldKind.Dropdown } ?: value

/** The accessibility role of a box. */
private fun roleOf(kind: FormFieldKind): Role = when (kind) {
    FormFieldKind.CheckBox -> Role.Checkbox
    FormFieldKind.Radio -> Role.RadioButton
    FormFieldKind.Dropdown, FormFieldKind.Text, FormFieldKind.Date -> Role.Button
}

/** The resting tint of a box (canvas `#EEF2FF` on white). */
private const val FILL_OPACITY = PaperloomInks.FORM_FIELD_FILL_OPACITY

/** Text size of field values, in PDF points (a common form font size). */
private const val FIELD_TEXT_PT = 10f

/** Largest share of a one-line box's height the text may take. */
private const val FIT = 0.7f

/** Share of a tick box the tick fills. */
private const val MARK_FRACTION = 0.8f

/** Share of a radio box the dot fills. */
private const val DOT_FRACTION = 0.5f
