/**
 * Pro presentation (:app). Provides the mesh paywall hero, feature-locked sheet and purchase welcome screen.
 */
package com.paperloom.pdf.premium

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.R
import com.paperloom.pdf.core.model.tool.Tool
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.ProBadge
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.core.ui.R as UiR

/** Canvas hero with a close action [onClose], positioned by [modifier]. */
@Composable
internal fun PaywallHero(onClose: () -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val ink = PaperloomTheme.colors.onGradient
    AnimatedMeshGradient(modifier.fillMaxWidth(), colors = PaperloomTheme.gradients.startupMesh) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.lg).padding(bottom = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            AppIconButton(
                icon = painterResource(UiR.drawable.ic_close),
                contentDescription = stringResource(R.string.paywall_close),
                onClick = onClose,
                tint = ink,
                modifier = Modifier.align(Alignment.End)
            )
            ProBadge()
            Text(
                text = stringResource(R.string.paywall_title),
                style = PaperloomTheme.typography.displaySmall,
                color = ink
            )
            Text(
                text = stringResource(R.string.paywall_body),
                style = PaperloomTheme.typography.bodyMedium,
                color = ink
            )
        }
    }
}

/**
 * Explains the Pro requirement and separately indicates a tool's release status.
 *
 * @param tool registry entry for the selected tool.
 * @param isPro whether the user already has Pro.
 * @param onPlans opens the paywall.
 * @param onDismiss dismisses the sheet.
 * @param modifier applied to the sheet.
 */
@Composable
internal fun FeatureLockedSheet(
    tool: Tool,
    isPro: Boolean,
    onPlans: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val name = stringResource(tool.id.labelRes)
    val title = if (isPro) R.string.paywall_tool_planned_title else R.string.paywall_locked_title
    AppBottomSheet(onDismissRequest = onDismiss, modifier = modifier, title = stringResource(title, name)) {
        Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
            Icon(
                painter = painterResource(UiR.drawable.ic_tool_protect),
                contentDescription = null,
                modifier = Modifier.size(PaperloomTheme.sizes.icon),
                tint = PaperloomTheme.colors.primary
            )
            Text(
                text = stringResource(
                    if (tool.isAvailable) R.string.paywall_locked_body else R.string.paywall_tool_planned_body
                ),
                color = PaperloomTheme.colors.contentMuted,
                style = PaperloomTheme.typography.bodyLarge
            )
            if (!isPro) {
                PrimaryButton(
                    text = stringResource(R.string.paywall_view_plans),
                    onClick = onPlans,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            AppTextButton(
                text = stringResource(if (isPro) android.R.string.ok else R.string.paywall_not_now),
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

/** Celebrates verified Pro and invokes [onContinue] on its primary button. [modifier] positions the screen. */
@Composable
internal fun ProWelcomeScreen(onContinue: () -> Unit, modifier: Modifier = Modifier) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    AnimatedMeshGradient(modifier.fillMaxSize(), colors = PaperloomTheme.gradients.startupMesh) {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.md, Alignment.CenterVertically)
        ) {
            Box(
                modifier = Modifier.size(PaperloomTheme.sizes.illustration)
                    .background(PaperloomTheme.gradients.pro.linear(), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(UiR.drawable.ic_crown),
                    contentDescription = null,
                    tint = colors.onGradient,
                    modifier = Modifier.size(PaperloomTheme.sizes.iconXl)
                )
            }
            Text(
                text = stringResource(R.string.paywall_welcome_title),
                color = colors.onGradient,
                style = PaperloomTheme.typography.displaySmall,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.paywall_welcome_body),
                color = colors.onGradient,
                style = PaperloomTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.heightIn(min = spacing.lg))
            PrimaryButton(
                text = stringResource(R.string.paywall_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ProWelcomePreview() {
    PaperloomTheme(reduceMotion = true) { ProWelcomeScreen({}) }
}

@PreviewLightDark
@Composable
private fun FeatureLockedPreview() {
    PaperloomTheme(reduceMotion = true) { FeatureLockedSheet(ToolRegistry[ToolId.Ocr], false, {}, {}) }
}
