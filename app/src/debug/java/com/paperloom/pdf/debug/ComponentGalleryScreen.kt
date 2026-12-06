/**
 * Component gallery (`:app`, debug source set only, P3.5, ADR-009 rule 1).
 *
 * Shows every `core:ui` component in its main states, live (with motion and real sheets/dialogs),
 * plus an error demo that renders every `AppError` through `ErrorView`. Use it to check the
 * design on a real phone in both themes, and before writing new UI ("check the gallery first").
 * Reached from the debug entry on the Settings tab (`DebugMenu`); it doesn't exist in release.
 *
 * This is a developer tool, not a product screen: demo state lives in `remember` instead of a
 * ViewModel, and sample texts ("Merge PDFs", file names) are literals rather than strings.xml
 * entries because users never see them. The demos themselves are in `GalleryDemos.kt`.
 */
package com.paperloom.pdf.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.EmptyView
import com.paperloom.pdf.core.ui.component.ErrorView
import com.paperloom.pdf.core.ui.component.StartupMark
import com.paperloom.pdf.core.ui.component.StickyBottomCta
import com.paperloom.pdf.core.ui.error.ErrorSamples
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * The gallery screen.
 *
 * @param onBack pops the gallery off the back stack.
 * @param modifier applied to the scaffold.
 */
@Composable
fun ComponentGalleryScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    var ctaEnabled by remember { mutableStateOf(false) }
    val spacing = PaperloomTheme.spacing
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = stringResource(R.string.debug_gallery_title), onBack = onBack) },
        snackbarHost = { AppSnackbarHost(snackbarHostState) },
        bottomBar = {
            StickyBottomCta(
                text = "Continue",
                onClick = { ctaEnabled = false },
                enabled = ctaEnabled,
                disabledReason = "Turn on \"Enable sticky CTA\" above"
            )
        },
        containerColor = PaperloomTheme.colors.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + spacing.md,
                bottom = padding.calculateBottomPadding() + spacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.lg)
        ) {
            item { GallerySection("App chrome (canvas)") { AppChromeDemo() } }
            item { GallerySection("Library pieces (canvas)") { LibraryPiecesDemo() } }
            item { GallerySection("Sheets, lists & tools (canvas)") { SheetsListsDemo() } }
            item { GallerySection("Viewer page (canvas)") { ViewerPageDemo() } }
            item { GallerySection("Page tiles (canvas, 8B)") { PageTilesDemo() } }
            item { GallerySection("Size & security (canvas, Phase 9)") { SecurityToolsDemo() } }
            item { GallerySection("Text entry (P11.4)") { TextEntryDemo() } }
            item { GallerySection("Tool framework (P7.3, P7.4, P7.7)") { ToolFrameworkDemo() } }
            item {
                GallerySection("Startup mark") {
                    AnimatedMeshGradient(colors = PaperloomTheme.gradients.startupMesh, animate = false) {
                        StartupMark(modifier = Modifier.padding(spacing.lg), large = true)
                    }
                }
            }
            item { GallerySection("Hero") { HeroDemo() } }
            item { GallerySection("Buttons") { ButtonsDemo() } }
            item {
                GallerySection("Sticky CTA") {
                    AppSwitch(checked = ctaEnabled, onCheckedChange = { ctaEnabled = it }, label = "Enable sticky CTA")
                }
            }
            item { GallerySection("Selection") { SelectionDemo() } }
            item { GallerySection("Inputs") { InputsDemo() } }
            item { GallerySection("Sheets, dialogs, snackbars") { OverlaysDemo(snackbarHostState) } }
            item { GallerySection("Progress & loading") { ProgressDemo() } }
            item { GallerySection("Tool tiles") { ToolTilesDemo() } }
            item { GallerySection("Files") { FilesDemo() } }
            item { GallerySection("Options") { OptionsDemo() } }
            item {
                GallerySection("Empty state") {
                    EmptyView(title = "No PDFs yet", body = "PDFs you open or create show up here.")
                }
            }
            item { SectionTitle("Error demo: every AppError through ErrorView") }
            items(ErrorSamples.all, key = { it.code.id }) { error ->
                Column {
                    ErrorView(message = error.toUiMessage(), onAction = {})
                    HorizontalDivider(color = PaperloomTheme.colors.outline)
                }
            }
        }
    }
}

/** A titled group of demos with screen-edge padding. */
@Composable
private fun GallerySection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        SectionTitle(title)
        Column(
            modifier = Modifier.padding(horizontal = PaperloomTheme.spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm),
            content = content
        )
    }
}

/** Section heading in the brand colour. */
@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier
            .padding(horizontal = PaperloomTheme.spacing.screenHorizontal)
            .semantics { heading() },
        style = PaperloomTheme.typography.titleMedium,
        color = PaperloomTheme.colors.primary
    )
}
