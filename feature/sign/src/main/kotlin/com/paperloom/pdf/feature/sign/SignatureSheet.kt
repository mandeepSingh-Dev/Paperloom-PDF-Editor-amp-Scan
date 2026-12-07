/**
 * The "Your signatures" sheet body (`feature:sign`, P12.1, canvas `Sign`).
 *
 * Laid out like the canvas sheet: the title with the Manage pill, the saved tiles, the pad, then
 * Clear and the gradient Save button. The canvas's Draw / Type / Image tabs are left out: the plan
 * builds only drawing (Type and Image are a follow-up). Hosted by the kit `AppBottomSheet` in
 * [SignContent]; stateless, so previews render it without a window.
 *
 * P12.2: with a document open the main button places a signature: "Save & place signature" when
 * the pad holds ink (saves it, then drops it on the page in view), else "Place signature" for the
 * selected saved one.
 */
package com.paperloom.pdf.feature.sign

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.motion.pressScale
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * The sheet's content.
 *
 * @param state the screen state (saved list, selection, pad, saving).
 * @param onEvent receives every sheet and pad event.
 * @param modifier width and position.
 */
@Composable
internal fun SignatureSheetBody(state: SignUiState, onEvent: (SignEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
        SheetHeader(isManaging = state.isManaging, canManage = state.signatures.isNotEmpty(), onEvent = onEvent)
        if (state.isManaging) {
            Text(
                text = stringResource(R.string.sign_manage_hint),
                style = PaperloomTheme.typography.bodyMedium,
                color = PaperloomTheme.colors.contentMuted
            )
        }
        SignatureTileRow(
            signatures = state.signatures,
            selectedId = state.selectedId,
            isManaging = state.isManaging,
            onEvent = onEvent,
            modifier = Modifier.fillMaxWidth()
        )
        if (!state.isManaging) {
            SecondaryButton(
                text = stringResource(R.string.sign_type_title),
                onClick = { onEvent(TypedSignatureEvent.Open) },
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )
        }
        SignaturePad(strokes = state.strokes, inkIndex = state.inkIndex, onEvent = onEvent)
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            SecondaryButton(
                text = stringResource(R.string.sign_clear),
                onClick = { onEvent(SignEvent.Clear) },
                enabled = state.hasInk && !state.isSaving
            )
            val action = state.mainAction()
            PrimaryButton(
                text = stringResource(action.label),
                onClick = { onEvent(action.event) },
                modifier = Modifier.weight(1f),
                enabled = action.enabled,
                loading = state.isSaving
            )
        }
    }
}

/** "Your signatures" with the Manage / Done pill (canvas: 36 dp grey pill, 48 dp touch target). */
@Composable
private fun SheetHeader(isManaging: Boolean, canManage: Boolean, onEvent: (SignEvent) -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val label = stringResource(if (isManaging) R.string.sign_manage_done else R.string.sign_manage)
    val interaction = remember { MutableInteractionSource() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.sign_sheet_title),
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = PaperloomTheme.typography.titleLarge,
            color = colors.content
        )
        if (canManage || isManaging) {
            Box(
                modifier = Modifier
                    .heightIn(min = spacing.minTouchTarget)
                    .pressScale(interaction)
                    .clip(PaperloomTheme.radii.pill)
                    .debouncedClickable(
                        role = Role.Button,
                        interactionSource = interaction,
                        onClick = { onEvent(SignEvent.ToggleManage) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    modifier = Modifier
                        .clip(PaperloomTheme.radii.pill)
                        .background(colors.surfaceVariant)
                        .padding(horizontal = spacing.sm, vertical = spacing.xs),
                    style = PaperloomTheme.typography.labelLarge,
                    color = colors.content
                )
            }
        }
    }
}

/**
 * What the sheet's main button says and does.
 *
 * @property label its text.
 * @property event what a tap sends.
 * @property enabled false when there is nothing to save or place.
 */
private class MainAction(@param:StringRes val label: Int, val event: SignEvent, val enabled: Boolean)

/**
 * The main button for this state: "Save signature" without a document (P12.1); with one (P12.2)
 * "Save & place signature" when the pad holds ink, else "Place signature" for the selected tile.
 */
private fun SignUiState.mainAction(): MainAction = when {
    doc == null -> MainAction(R.string.sign_save, SignEvent.Save, hasInk)
    hasInk -> MainAction(R.string.sign_save_place, SignEvent.Save, enabled = true)
    else -> MainAction(R.string.sign_place, SignPlaceEvent.Place, enabled = selectedId != null)
}
