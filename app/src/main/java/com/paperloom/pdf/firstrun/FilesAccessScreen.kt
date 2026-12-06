/**
 * Files access rationale (:app). Explains broad access and offers the system picker fallback before any request.
 */
package com.paperloom.pdf.firstrun

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory
import com.paperloom.pdf.core.ui.R as UiR

/**
 * Permission rationale with equal access to the grant and fallback paths.
 *
 * @param state whether access actions are available.
 * @param onEvent dispatches access choices to the startup ViewModel.
 * @param modifier applied to the background.
 */
@Composable
internal fun FilesAccessScreen(state: FirstRunState, onEvent: (FirstRunEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val colors = PaperloomTheme.colors
    val gradients = PaperloomTheme.gradients
    Box(modifier.fillMaxSize().background(colors.background)) {
        AnimatedMeshGradient(
            modifier = Modifier.fillMaxWidth().height(PaperloomTheme.sizes.welcomeArtwork)
                .graphicsLayer(alpha = gradients.filesAccessGlowOpacity),
            colors = gradients.filesAccessGlow,
            animate = false
        )
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight).padding(horizontal = spacing.lg, vertical = spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.md)
            ) {
                Spacer(Modifier.height(spacing.xl + spacing.lg))
                FilesAccessCopy()
                PrivacyCard(Modifier.fillMaxWidth())
                Spacer(Modifier.weight(1f))
                FilesAccessActions(state.busy, onEvent)
            }
        }
    }
}

@Composable
private fun FilesAccessCopy(modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)
    ) {
        Image(
            painterResource(R.drawable.ic_files_access_artwork),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(PaperloomTheme.sizes.filesAccessArtwork)
        )
        Text(
            stringResource(R.string.first_run_files_title),
            modifier = Modifier.semantics { heading() },
            style = PaperloomTheme.typography.headlineMedium,
            color = colors.content,
            textAlign = TextAlign.Center
        )
        Text(
            stringResource(R.string.first_run_files_body),
            style = PaperloomTheme.typography.bodyLarge,
            color = colors.contentMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PrivacyCard(modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val gradients = PaperloomTheme.gradients
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    Column(
        modifier.background(colors.surface, shape).border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
            .padding(horizontal = PaperloomTheme.spacing.md)
    ) {
        PrivacyRow(R.string.first_run_files_local, UiR.drawable.ic_tool_digital_id, gradients.success.linear())
        HorizontalDivider(color = colors.divider)
        PrivacyRow(
            R.string.first_run_files_no_upload,
            UiR.drawable.ic_tool_protect,
            gradients.forCategory(ToolCategory.CreateConvert).linear()
        )
    }
}

@Composable
private fun PrivacyRow(label: Int, glyph: Int, fill: Brush, modifier: Modifier = Modifier) {
    val sizes = PaperloomTheme.sizes
    val spacing = PaperloomTheme.spacing
    Row(
        modifier.heightIn(min = sizes.listRowHeight).padding(vertical = spacing.xs),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(sizes.settingsIcon).background(fill, RoundedCornerShape(PaperloomTheme.radii.md)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(glyph), null, Modifier.size(sizes.iconSm), tint = PaperloomTheme.colors.onGradient)
        }
        Text(
            stringResource(label),
            modifier = Modifier.weight(1f),
            style = PaperloomTheme.typography.bodyLarge,
            color = PaperloomTheme.colors.content
        )
    }
}

@Composable
private fun FilesAccessActions(busy: Boolean, onEvent: (FirstRunEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
        PrimaryButton(
            text = stringResource(R.string.first_run_allow_access),
            onClick = { onEvent(FirstRunEvent.Allow) },
            modifier = Modifier.fillMaxWidth().heightIn(min = PaperloomTheme.sizes.ctaHeight),
            enabled = !busy,
            gradient = PaperloomTheme.gradients.filesAccess
        )
        SecondaryButton(
            text = stringResource(R.string.first_run_pick_myself),
            onClick = { onEvent(FirstRunEvent.ContinueWithout) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy
        )
    }
}

@PreviewLightDark
@Composable
private fun FilesAccessPreview() {
    PaperloomTheme(reduceMotion = true) { FilesAccessScreen(FirstRunState(), {}) }
}
