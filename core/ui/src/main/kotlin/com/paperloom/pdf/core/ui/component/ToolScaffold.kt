/**
 * The shared configure layout of every tool (`core:ui`, component, P7.4, ADR-009; canvas `Merge`,
 * `Compress`, `Protect`).
 *
 * Step 2 of the four-step tool flow (pick → **configure** → process → result). Every tool screen
 * (Phases 8–18) renders its options inside this scaffold instead of laying out its own page:
 * - [ToolScreenHeader]: back arrow (+ optional actions), soft glow in the tool group's gradient,
 *   big tool title and an optional hint.
 * - [SelectedFileCard] with a "Change" button that returns to the file picker (P7.3).
 * - The tool's own options (the `options` slot): `SettingsGroup` + `AppSwitch`, `OptionCard`s,
 *   chips, fields…
 * - An inline validation line (error colour, shakes when [ToolScaffold]'s `errorShakeTrigger`
 *   changes) for problems that aren't tied to one field.
 * - [StickyBottomCta] in the group's gradient; when disabled it says why ("Select at least 2
 *   files") so the button is never a dead end.
 *
 * Draws edge to edge: it pads for the status bar (header) and navigation bar (CTA) itself, so the
 * NavHost must not pad tool destinations. It is stateless; the tool's ViewModel owns everything.
 * Lives in `core:ui` (not `feature:tools`) because tool features (`feature:tools-pages`, …) may
 * not depend on another feature (ADR-005).
 */
package com.paperloom.pdf.core.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.motion.shake
import com.paperloom.pdf.core.ui.theme.GradientPair
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory

/**
 * The bottom button of a tool screen.
 *
 * @property text label ("Compress to ~ 8.4 MB", "Merge 3 files").
 * @property enabled false greys it out and shows [disabledReason].
 * @property loading spinner while the job is being queued (P7.5).
 * @property disabledReason one short line saying why the button is disabled.
 */
@Immutable
data class ToolCta(
    val text: String,
    val enabled: Boolean = true,
    val loading: Boolean = false,
    val disabledReason: String? = null
)

/**
 * What the selected-file card shows. User data: never log it (ADR-007).
 *
 * @property name file name, or a summary such as "3 files" for multi-file tools.
 * @property details muted line ("24 pages", "2.4 MB · Today").
 * @property thumbnail Coil model for the first page (a `PdfThumbnailRequest`), or null.
 * @property value optional big value on the right ("24.6 MB"); hidden while "Change" is shown.
 */
@Immutable
data class SelectedFileInfo(
    val name: String,
    val details: String,
    val thumbnail: Any? = null,
    val value: String? = null
) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "SelectedFileInfo(<redacted>)"
}

/**
 * Tool configure scaffold.
 *
 * @param title tool name, shown big under the back arrow (heading).
 * @param onBack leaves the tool (back to the picker or the screen that opened it).
 * @param cta the bottom button's state.
 * @param onCta starts the tool (debounced by the button; never called while disabled/loading).
 * @param modifier position; fills the screen.
 * @param gradient the tool group's gradient (`ToolGroup.gradient`): header glow and CTA fill.
 *   Null = no glow and the brand gradient.
 * @param subtitle optional one-line hint under the title.
 * @param selectedFile the file card, or null for tools without an input file (e.g. Scan review).
 * @param onChangeFile shows "Change" on the card and calls this (back to the picker); null hides it.
 * @param validationError a problem to show inline above the CTA (catalogue text or a field
 *   summary), or null.
 * @param errorShakeTrigger change it (e.g. +1) to shake the validation line again.
 * @param snackbarHostState host for the screen's snackbars, or null.
 * @param scrollable true (default) scrolls header + options together. Pass false when the
 *   options hold their own lazy list (Merge's reorderable files); the options then fill the rest
 *   of the screen.
 * @param headerActions trailing buttons on the back-arrow row ("Add files").
 * @param options the tool's own settings.
 */
@Composable
fun ToolScaffold(
    title: String,
    onBack: () -> Unit,
    cta: ToolCta,
    onCta: () -> Unit,
    modifier: Modifier = Modifier,
    gradient: GradientPair? = null,
    subtitle: String? = null,
    selectedFile: SelectedFileInfo? = null,
    onChangeFile: (() -> Unit)? = null,
    validationError: String? = null,
    errorShakeTrigger: Int = 0,
    snackbarHostState: SnackbarHostState? = null,
    scrollable: Boolean = true,
    headerActions: @Composable RowScope.() -> Unit = {},
    options: @Composable ColumnScope.() -> Unit = {}
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PaperloomTheme.colors.background,
        // Insets are handled by the header (status bar) and the CTA (navigation bar).
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { snackbarHostState?.let { AppSnackbarHost(it) } },
        bottomBar = {
            StickyBottomCta(
                text = cta.text,
                onClick = onCta,
                enabled = cta.enabled,
                loading = cta.loading,
                disabledReason = cta.disabledReason,
                gradient = gradient
            )
        }
    ) { padding ->
        val scroll = if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .then(scroll)
        ) {
            ToolScreenHeader(
                title = title,
                onBack = onBack,
                modifier = Modifier.statusBarsPadding(),
                subtitle = subtitle,
                glow = gradient,
                actions = headerActions
            )
            ToolBody(
                modifier = if (scrollable) Modifier else Modifier.weight(1f),
                selectedFile = selectedFile,
                onChangeFile = onChangeFile,
                validationError = validationError,
                errorShakeTrigger = errorShakeTrigger,
                options = options
            )
        }
    }
}

/** Selected-file card, the tool's options and the validation line, with screen-edge padding. */
@Composable
private fun ToolBody(
    modifier: Modifier,
    selectedFile: SelectedFileInfo?,
    onChangeFile: (() -> Unit)?,
    validationError: String?,
    errorShakeTrigger: Int,
    options: @Composable ColumnScope.() -> Unit
) {
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        if (selectedFile != null) {
            SelectedFileCard(
                name = selectedFile.name,
                details = selectedFile.details,
                thumbnail = selectedFile.thumbnail,
                value = selectedFile.value,
                changeLabel = onChangeFile?.let { stringResource(R.string.tool_change) },
                onChange = onChangeFile
            )
        }
        options()
        ValidationLine(message = validationError, shakeTrigger = errorShakeTrigger)
    }
}

/**
 * Inline validation message: error icon + text in the error colour, faded in, announced politely
 * by TalkBack, and shaken whenever [shakeTrigger] changes.
 */
@Composable
private fun ValidationLine(message: String?, shakeTrigger: Int) {
    val colors = PaperloomTheme.colors
    val motion = PaperloomTheme.motion
    AnimatedVisibility(visible = message != null, enter = fadeIn(motion.enter()), exit = fadeOut(motion.exit())) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shake(shakeTrigger)
                .semantics { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_error_outline),
                contentDescription = null,
                modifier = Modifier.size(PaperloomTheme.sizes.iconSm),
                tint = colors.error
            )
            Text(text = message.orEmpty(), style = PaperloomTheme.typography.bodySmall, color = colors.error)
        }
    }
}

@PreviewLightDark
@Composable
private fun ToolScaffoldPreview() {
    PaperloomTheme {
        ToolScaffold(
            title = "Compress PDF",
            onBack = {},
            cta = ToolCta(text = "Compress to ~ 8.4 MB"),
            onCta = {},
            gradient = PaperloomTheme.gradients.forCategory(ToolCategory.SecurityOptimize),
            selectedFile = SelectedFileInfo(name = "Project_Proposal_v3.pdf", details = "24 pages"),
            onChangeFile = {}
        ) {
            SettingsGroup {
                AppSwitch(checked = true, onCheckedChange = {}, label = "Keep the original")
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ToolScaffoldDisabledPreview() {
    PaperloomTheme {
        ToolScaffold(
            title = "Merge PDFs",
            onBack = {},
            cta = ToolCta(text = "Merge", enabled = false, disabledReason = "Select at least 2 files"),
            onCta = {},
            gradient = PaperloomTheme.gradients.forCategory(ToolCategory.MergeSplit),
            subtitle = "Drag to set the order.",
            selectedFile = SelectedFileInfo(name = "1 file", details = "Invoice_March.pdf"),
            onChangeFile = {},
            validationError = "Select at least 2 files"
        )
    }
}
