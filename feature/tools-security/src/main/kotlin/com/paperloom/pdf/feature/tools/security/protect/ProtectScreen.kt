/**
 * The Protect screen (`feature:tools-security`, P9.2, canvas `Protect`).
 *
 * [ProtectScreen] is the NavHost entry (ViewModel + effects); [ProtectContent] is the stateless
 * layout on kit `ToolScaffold` (the shared configure layout P7.4 made for Merge, Compress and
 * Protect): "Protect with password", the file card ("1.9 MB"), kit `PasswordField`s for the
 * password and its confirmation, the 4-segment strength meter, "Passwords match", the amber kit
 * `NoticeCard` warning, the Advanced row (AES-256 · no print or copy limits) that opens an
 * encryption choice, and the sticky "Protect PDF" button. A file that can't be read shows the kit
 * `ErrorView` instead.
 */
package com.paperloom.pdf.feature.tools.security.protect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.NoticeCard
import com.paperloom.pdf.core.ui.component.NoticeTone
import com.paperloom.pdf.core.ui.component.PasswordField
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient
import com.paperloom.pdf.feature.tools.security.R
import com.paperloom.pdf.feature.tools.security.common.SecurityToolFile
import com.paperloom.pdf.feature.tools.security.common.cardInfo
import com.paperloom.pdf.core.ui.R as UiR

/** Rows of the loading skeleton. */
private const val SKELETON_ROWS = 3

/** Segments of the strength meter (canvas: 4). */
private const val METER_SEGMENTS = 4

/** The Advanced chevron points down (90°) when open. */
private const val CHEVRON_OPEN_DEGREES = 90f

/**
 * Protect destination.
 *
 * @param onBack leaves the tool (back to the picker); also used after a load error's "Choose
 *   another file".
 * @param onStart the button: `:app` starts Processing with the file and the options.
 * @param viewModel injected by Hilt; reads the file from the route.
 */
@Composable
fun ProtectScreen(
    onBack: () -> Unit,
    onStart: (ToolId, List<PdfDocumentRef>, ToolOptions) -> Unit,
    viewModel: ProtectViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ProtectEffect.Start -> onStart(ToolId.Protect, listOf(effect.file), effect.options)
            ProtectEffect.Back -> onBack()
        }
    }
    ProtectContent(state = state, onEvent = viewModel::onEvent, onBack = onBack)
}

/**
 * Stateless Protect layout.
 *
 * @param state what to show.
 * @param onEvent every keystroke and tap.
 * @param onBack the back arrow.
 * @param modifier position; fills the screen.
 */
@Composable
fun ProtectContent(
    state: ProtectUiState,
    onEvent: (ProtectEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val file = state.file
    ToolScaffold(
        title = stringResource(R.string.protect_title),
        onBack = onBack,
        cta = ToolCta(
            text = stringResource(R.string.protect_cta),
            enabled = state.canStart,
            loading = state.isStarting,
            disabledReason = state.disabledReason?.asString()
        ),
        onCta = { onEvent(ProtectEvent.Start) },
        modifier = modifier,
        gradient = state.tool.group.gradient,
        selectedFile = file?.let { it.cardInfo(details = state.cardDetails) },
        validationError = state.validationError?.asString(),
        errorShakeTrigger = state.shakeTrigger
    ) {
        when {
            state.loadError != null -> ErrorView(
                message = state.loadError,
                onAction = { onEvent(ProtectEvent.ErrorAction(it)) },
                modifier = Modifier.fillMaxWidth()
            )

            file == null -> SkeletonLoader(rowCount = SKELETON_ROWS)

            else -> {
                PasswordSection(state = state, onEvent = onEvent)
                NoticeCard(text = stringResource(R.string.protect_warning), tone = NoticeTone.Warning)
                AdvancedSection(state = state, onEvent = onEvent)
            }
        }
    }
}

/** Password, strength meter, confirmation and the match line. */
@Composable
private fun PasswordSection(state: ProtectUiState, onEvent: (ProtectEvent) -> Unit) {
    // The field's keyboard action replaces the default "Next" focus move, so do it here.
    val focusManager = LocalFocusManager.current
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        PasswordField(
            value = state.password,
            onValueChange = { onEvent(ProtectEvent.PasswordChanged(it)) },
            label = stringResource(R.string.protect_password),
            imeAction = ImeAction.Next,
            onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
        )
        StrengthMeter(strength = state.strength, visible = state.password.isNotEmpty())
        PasswordField(
            value = state.confirm,
            onValueChange = { onEvent(ProtectEvent.ConfirmChanged(it)) },
            label = stringResource(R.string.protect_confirm),
            error = state.confirmError,
            shakeTrigger = state.shakeTrigger,
            onImeAction = { onEvent(ProtectEvent.ConfirmDone) }
        )
        if (state.matches) MatchLine()
    }
}

/** Four segments filled by strength, with the word ("Strong") next to them. */
@Composable
private fun StrengthMeter(strength: PasswordStrength, visible: Boolean) {
    val colors = PaperloomTheme.colors
    val label = stringResource(strength.labelRes)
    val description = stringResource(R.string.protect_strength_description, label)
    val tone = strength.color()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xxs)
        ) {
            repeat(METER_SEGMENTS) { index ->
                val filled = visible && index < strength.bars
                val segment by animateColorAsState(
                    targetValue = if (filled) tone else colors.outlineSubtle,
                    animationSpec = PaperloomTheme.motion.standard(),
                    label = "strengthSegment"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(PaperloomTheme.sizes.strengthBarHeight)
                        .background(segment, RoundedCornerShape(PaperloomTheme.radii.sm))
                )
            }
        }
        Text(
            text = if (visible) label else "",
            style = PaperloomTheme.typography.labelMedium,
            color = tone
        )
    }
}

/** Green tick + "Passwords match". */
@Composable
private fun MatchLine() {
    val success = PaperloomTheme.colors.success
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)
    ) {
        Icon(
            painter = painterResource(UiR.drawable.ic_check),
            contentDescription = null,
            modifier = Modifier.size(PaperloomTheme.sizes.iconSm),
            tint = success
        )
        Text(
            text = stringResource(R.string.protect_match),
            style = PaperloomTheme.typography.labelMedium,
            color = success
        )
    }
}

/** The Advanced row (summary + chevron) and, when open, the encryption choice. */
@Composable
private fun AdvancedSection(state: ProtectUiState, onEvent: (ProtectEvent) -> Unit) {
    val colors = PaperloomTheme.colors
    val spacing = PaperloomTheme.spacing
    val shape = RoundedCornerShape(PaperloomTheme.radii.lg)
    val expandedText = stringResource(
        if (state.advancedOpen) R.string.security_expanded else R.string.security_collapsed
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, shape)
            .border(PaperloomTheme.sizes.border, colors.outlineSubtle, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = PaperloomTheme.spacing.minTouchTarget)
                .debouncedClickable(role = Role.Button) { onEvent(ProtectEvent.ToggleAdvanced) }
                .semantics { stateDescription = expandedText }
                .padding(horizontal = spacing.md, vertical = spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xxs / 2)) {
                Text(
                    text = stringResource(R.string.protect_advanced),
                    style = PaperloomTheme.typography.titleSmall,
                    color = colors.content
                )
                Text(
                    text = state.advancedSummary.asString(),
                    style = PaperloomTheme.typography.bodySmall,
                    color = colors.contentMuted
                )
            }
            Icon(
                painter = painterResource(UiR.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier
                    .size(PaperloomTheme.sizes.iconSm)
                    .rotate(if (state.advancedOpen) CHEVRON_OPEN_DEGREES else 0f),
                tint = colors.contentSubtle
            )
        }
        AnimatedVisibility(
            visible = state.advancedOpen,
            enter = fadeIn(PaperloomTheme.motion.enter()) + expandVertically(PaperloomTheme.motion.enter()),
            exit = fadeOut(PaperloomTheme.motion.exit()) + shrinkVertically(PaperloomTheme.motion.exit())
        ) {
            Column(
                modifier = Modifier.padding(start = spacing.md, end = spacing.md, bottom = spacing.md),
                verticalArrangement = Arrangement.spacedBy(spacing.xs)
            ) {
                Text(
                    text = stringResource(R.string.protect_encryption),
                    style = PaperloomTheme.typography.labelLarge,
                    color = colors.content
                )
                SegmentedControl(
                    options = listOf(stringResource(R.string.protect_aes256), stringResource(R.string.protect_aes128)),
                    selectedIndex = if (state.aes128) 1 else 0,
                    onSelect = { onEvent(ProtectEvent.SetAes128(it == 1)) }
                )
            }
        }
    }
}

/** The meter's word. */
private val PasswordStrength.labelRes: Int
    get() = when (this) {
        PasswordStrength.TooShort -> R.string.protect_strength_too_short
        PasswordStrength.Weak -> R.string.protect_strength_weak
        PasswordStrength.Fair -> R.string.protect_strength_fair
        PasswordStrength.Strong -> R.string.protect_strength_strong
        PasswordStrength.VeryStrong -> R.string.protect_strength_very_strong
    }

/** Meter colour: red while too short or weak, amber for fair, green for strong. */
@Composable
private fun PasswordStrength.color(): Color {
    val colors = PaperloomTheme.colors
    return when (this) {
        PasswordStrength.TooShort, PasswordStrength.Weak -> colors.error
        PasswordStrength.Fair -> colors.warning
        PasswordStrength.Strong, PasswordStrength.VeryStrong -> colors.success
    }
}

@PreviewLightDark
@Composable
private fun ProtectContentPreview() {
    PaperloomTheme {
        Surface(color = PaperloomTheme.colors.background) {
            val ref = PdfDocumentRef("file:///preview.pdf")
            ProtectContent(
                state = ProtectUiState(
                    tool = ToolRegistry[ToolId.Protect],
                    ref = ref,
                    file = SecurityToolFile(ref, "Bank_Statement_Oct.pdf", 1_900_000),
                    password = "Delhi@2026",
                    confirm = "Delhi@2026"
                ),
                onEvent = {},
                onBack = {}
            )
        }
    }
}
