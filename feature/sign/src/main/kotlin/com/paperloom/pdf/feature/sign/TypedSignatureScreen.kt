/**
 * Full-screen typed signature editor (P16.2, canvas TypeSignature) in Fill & Sign.
 */
package com.paperloom.pdf.feature.sign

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.model.signature.TypedSignatureStyle
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Edits a [draft] with live styles and the same inks as the drawing pad.
 *
 * @param saving whether the library is writing the signature.
 * @param onEvent receives all editor actions.
 * @param modifier controls the editor's placement.
 */
@Composable
internal fun TypedSignatureScreen(
    draft: TypedSignatureDraft,
    saving: Boolean,
    onEvent: (TypedSignatureEvent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PaperloomTheme.colors.background)
            .imePadding()
            .navigationBarsPadding()
    ) {
        TypedSignatureHeader(saving = saving, onClose = { onEvent(TypedSignatureEvent.Close) })
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { onEvent(TypedSignatureEvent.NameChanged(it)) },
                label = { Text(stringResource(R.string.sign_type_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = !saving,
                shape = RoundedCornerShape(PaperloomTheme.radii.md)
            )
            StyleChoices(draft, saving, onEvent)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.sign_type_ink), style = PaperloomTheme.typography.labelLarge)
                InkDots(selectedIndex = draft.inkIndex, onSelect = { onEvent(TypedSignatureEvent.InkSelected(it)) })
            }
        }
        PrimaryButton(
            text = stringResource(R.string.sign_save),
            onClick = { onEvent(TypedSignatureEvent.Save) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.md, vertical = spacing.sm),
            enabled = draft.canSave && !saving,
            loading = saving
        )
    }
}

/** Screen title with the canvas's leading close action. */
@Composable
private fun TypedSignatureHeader(saving: Boolean, onClose: () -> Unit) {
    Row(
        modifier = Modifier.statusBarsPadding().padding(PaperloomTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconButton(
            icon = painterResource(UiR.drawable.ic_close),
            contentDescription = stringResource(R.string.sign_type_close),
            onClick = onClose,
            enabled = !saving
        )
        Text(
            text = stringResource(R.string.sign_type_title),
            style = PaperloomTheme.typography.titleLarge,
            color = PaperloomTheme.colors.content
        )
    }
}

/** Four accessible radio rows preview the entered name or an example. */
@Composable
private fun StyleChoices(draft: TypedSignatureDraft, saving: Boolean, onEvent: (TypedSignatureEvent) -> Unit) {
    val example = stringResource(R.string.sign_type_example)
    val name = draft.name.trim().ifBlank { example }
    val ink = PaperloomTheme.inks.signatureSwatches[draft.inkIndex]
    Text(stringResource(R.string.sign_type_choose_style), style = PaperloomTheme.typography.labelLarge)
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        TypedSignatureStyle.entries.forEach { style ->
            StyleRow(name, style, ink, draft.style == style, !saving) {
                onEvent(TypedSignatureEvent.StyleSelected(style))
            }
        }
    }
}

/** A paper-backed preview keeps signature ink legible in either app theme. */
@Composable
private fun StyleRow(
    name: String,
    style: TypedSignatureStyle,
    ink: Color,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val colors = PaperloomTheme.colors
    val sizes = PaperloomTheme.sizes
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val interaction = remember { MutableInteractionSource() }
    val label = stringResource(style.label())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(sizes.signatureTile)
            .pressScale(interaction)
            .clip(shape)
            .background(colors.surface)
            .border(
                width = if (selected) sizes.borderSelected else sizes.border,
                color = if (selected) colors.primary else colors.outlineSubtle,
                shape = shape
            )
            .debouncedClickable(
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interaction,
                onClick = onClick
            )
            .semantics {
                contentDescription = label
                this.selected = selected
            }
            .padding(horizontal = PaperloomTheme.spacing.md),
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled)
        SignatureStylePreview(name, style, ink, Modifier.weight(1f))
    }
}

/** Draws [name] in [style] with [ink] and scales long names to fit the preview. */
@Composable
private fun SignatureStylePreview(name: String, style: TypedSignatureStyle, ink: Color, modifier: Modifier) {
    val previewSize = PaperloomTheme.typography.headlineMedium.fontSize
    val paper = PaperloomTheme.inks.paper
    val inset = PaperloomTheme.spacing.xs
    val paint = remember(style, ink) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink.toArgb()
            val weight = if (style.bold) Typeface.BOLD else Typeface.NORMAL
            val slant = if (style.italic) Typeface.ITALIC else Typeface.NORMAL
            typeface = Typeface.create(style.family, weight or slant)
        }
    }
    val bounds = remember { Rect() }
    Canvas(modifier.height(PaperloomTheme.sizes.signatureTile - inset * 2).background(paper)) {
        paint.textSize = previewSize.toPx()
        paint.getTextBounds(name, 0, name.length, bounds)
        val padding = inset.toPx()
        val width = (size.width - 2f * padding).coerceAtLeast(0f)
        val height = (size.height - 2f * padding).coerceAtLeast(0f)
        val fit = minOf(1f, width / bounds.width().coerceAtLeast(1), height / bounds.height().coerceAtLeast(1))
        paint.textSize *= fit
        paint.getTextBounds(name, 0, name.length, bounds)
        val baseline = (size.height - bounds.height()) / 2f - bounds.top
        drawContext.canvas.nativeCanvas.drawText(name, padding - bounds.left, baseline, paint)
    }
}

/** The localized name of [this] style for accessibility. */
private fun TypedSignatureStyle.label(): Int = when (this) {
    TypedSignatureStyle.Script -> R.string.sign_type_script
    TypedSignatureStyle.BoldScript -> R.string.sign_type_bold_script
    TypedSignatureStyle.Handwritten -> R.string.sign_type_handwritten
    TypedSignatureStyle.Serif -> R.string.sign_type_serif
}

/** The typed editor in both themes, including a selected style and ink. */
@PreviewLightDark
@Composable
private fun TypedSignaturePreview() {
    PaperloomTheme {
        TypedSignatureScreen(TypedSignatureDraft(name = stringResource(R.string.sign_type_example)), false, {})
    }
}
