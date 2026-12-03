/**
 * The individual demos shown by `ComponentGalleryScreen` (`:app`, debug source set only, P3.5).
 *
 * Each demo is interactive with local `remember` state so states can be tried by hand: loading
 * buttons, chips, the shaking password field, live page-range validation, real sheets, dialogs
 * and snackbars, an adjustable progress ring. Sample texts are literals: debug-only, never shown
 * to users.
 */
package com.paperloom.pdf.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.pagerange.PageRangeParser
import com.paperloom.pdf.core.common.result.errorOrNull
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.FileCard
import com.paperloom.pdf.core.ui.component.FileNameDialog
import com.paperloom.pdf.core.ui.component.FileRow
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.PageRangeField
import com.paperloom.pdf.core.ui.component.PasswordField
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.ProgressRing
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.SliderWithValue
import com.paperloom.pdf.core.ui.component.ToolTile
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Animated mesh gradient hero header. */
@Composable
internal fun HeroDemo() {
    AnimatedMeshGradient(modifier = Modifier.fillMaxWidth().height(PaperloomTheme.sizes.illustration)) {
        Text(
            text = "Paperloom",
            modifier = Modifier.padding(PaperloomTheme.spacing.lg),
            style = PaperloomTheme.typography.headlineMedium,
            color = PaperloomTheme.colors.onGradient
        )
    }
}

/** Every button in its states; the first primary button toggles the loading one. */
@Composable
internal fun ButtonsDemo() {
    var loading by remember { mutableStateOf(true) }
    PrimaryButton(text = "Primary: toggle loading below", onClick = { loading = !loading })
    PrimaryButton(text = "Merge PDFs", onClick = {}, loading = loading)
    PrimaryButton(text = "Disabled", onClick = {}, enabled = false)
    SecondaryButton(text = "Secondary", onClick = {})
    SecondaryButton(text = "Secondary disabled", onClick = {}, enabled = false)
    Row {
        AppTextButton(text = "Text button", onClick = {})
        AppTextButton(text = "Delete", onClick = {}, color = PaperloomTheme.colors.accent)
        AppIconButton(
            icon = painterResource(R.drawable.ic_more_vert),
            contentDescription = stringResource(R.string.cd_more_options),
            onClick = {}
        )
    }
}

/** Chips, segmented control, switch and slider, all live. */
@Composable
internal fun SelectionDemo() {
    var chip by remember { mutableIntStateOf(0) }
    var segment by remember { mutableIntStateOf(1) }
    var switchOn by remember { mutableStateOf(true) }
    var quality by remember { mutableFloatStateOf(Demo.DEFAULT_QUALITY) }
    ChipRow(labels = listOf("All", "Recent", "Favourites", "Shared"), selectedIndex = chip, onSelect = { chip = it })
    SegmentedControl(options = listOf("Low", "Medium", "High"), selectedIndex = segment, onSelect = { segment = it })
    AppSwitch(checked = switchOn, onCheckedChange = { switchOn = it }, label = "Keep screen on")
    SliderWithValue(
        label = "Image quality",
        value = quality,
        valueText = Demo.percent(quality),
        onValueChange = { quality = it }
    )
}

/** Password field (shake on Done or button) and page-range field with live validation. */
@Composable
internal fun InputsDemo() {
    var password by remember { mutableStateOf("") }
    var wrongCount by remember { mutableIntStateOf(0) }
    var range by remember { mutableStateOf("1-3, 7") }
    // A real screen validates in its ViewModel; inline here because this is a demo.
    val rangeError = PageRangeParser.parse(range, Demo.PAGES).errorOrNull()?.toUiMessage()?.body
    val wrongPassword = if (wrongCount > 0) AppError.WrongPassword().toUiMessage().body else null
    PasswordField(
        value = password,
        onValueChange = { password = it },
        error = wrongPassword,
        shakeTrigger = wrongCount,
        onImeAction = { wrongCount++ }
    )
    AppTextButton(text = "Simulate wrong password", onClick = { wrongCount++ })
    PageRangeField(value = range, onValueChange = { range = it }, pageCount = Demo.PAGES, error = rangeError)
}

/** Opens the real bottom sheet, the dialogs (incl. the file-name dialog, P5.3) and a snackbar. */
@Composable
internal fun OverlaysDemo(snackbarHostState: SnackbarHostState) {
    var sheetOpen by remember { mutableStateOf(false) }
    var dialogOpen by remember { mutableStateOf(false) }
    var errorDialogOpen by remember { mutableStateOf(false) }
    var nameDialogOpen by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("Invoice_March_2026") }
    val scope = rememberCoroutineScope()
    SecondaryButton(text = "Open bottom sheet", onClick = { sheetOpen = true })
    SecondaryButton(text = "Open dialog", onClick = { dialogOpen = true })
    SecondaryButton(text = "Open error dialog (E07)", onClick = { errorDialogOpen = true })
    SecondaryButton(text = "Open file-name dialog", onClick = { nameDialogOpen = true })
    SecondaryButton(
        text = "Show snackbar",
        onClick = { scope.launch { snackbarHostState.showSnackbar("3 files deleted", actionLabel = "Undo") } }
    )
    if (sheetOpen) {
        AppBottomSheet(onDismissRequest = { sheetOpen = false }, title = "Sort by") {
            SegmentedControl(options = listOf("Name", "Date", "Size"), selectedIndex = 0, onSelect = {})
        }
    }
    if (dialogOpen) {
        AppDialog(
            title = "Delete 3 files?",
            confirmText = "Delete",
            onConfirm = { dialogOpen = false },
            onDismissRequest = { dialogOpen = false },
            body = "They'll be removed from this phone.",
            dismissText = "Cancel",
            destructive = true
        )
    }
    if (nameDialogOpen) {
        FileNameDialog(
            title = "Rename file",
            value = name,
            onValueChange = { name = it },
            confirmText = "Rename",
            onConfirm = { nameDialogOpen = false },
            onDismissRequest = { nameDialogOpen = false }
        )
    }
    if (errorDialogOpen) {
        AppDialog(
            message = AppError.NameExists().toUiMessage(),
            onAction = { errorDialogOpen = false },
            onDismissRequest = { errorDialogOpen = false }
        )
    }
}

/** Determinate and indeterminate rings, a slider to drive them, and the skeleton loader. */
@Composable
internal fun ProgressDemo() {
    var progress by remember { mutableFloatStateOf(Demo.DEFAULT_PROGRESS) }
    Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.lg)) {
        ProgressRing(progress = progress)
        ProgressRing(progress = null)
    }
    SliderWithValue(
        label = "Progress",
        value = progress,
        valueText = Demo.percent(progress),
        onValueChange = { progress = it }
    )
    SkeletonLoader(rowCount = 2)
}

/** One tile per tool category, two per row. */
@Composable
internal fun ToolTilesDemo() {
    val icon = painterResource(R.drawable.ic_description)
    ToolCategory.entries.chunked(Demo.TILES_PER_ROW).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
            row.forEach { category ->
                ToolTile(
                    title = category.name,
                    icon = icon,
                    category = category,
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    badge = if (category == ToolCategory.SecurityOptimize) "PRO" else null
                )
            }
        }
    }
}

/** File rows (one selectable) and file cards. */
@Composable
internal fun FilesDemo() {
    var selected by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        FileRow(name = "Invoice-March.pdf", details = "2.4 MB · 12 pages · Today", onClick = {}, onMoreClick = {})
        FileRow(
            name = "Lease agreement (tap to select).pdf",
            details = "880 KB · 4 pages",
            onClick = { selected = !selected },
            selected = selected
        )
        Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
            FileCard(
                name = "Invoice-March.pdf",
                details = "12 pages",
                onClick = {},
                modifier = Modifier.weight(1f),
                onMoreClick = {}
            )
            FileCard(name = "Lease.pdf", details = "4 pages", onClick = {}, modifier = Modifier.weight(1f))
        }
    }
}

/** Radio-style option cards. */
@Composable
internal fun OptionsDemo() {
    var option by remember { mutableIntStateOf(0) }
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)
    ) {
        OptionCard(
            title = "Recommended",
            description = "Good quality, smaller file",
            selected = option == 0,
            onClick = { option = 0 }
        )
        OptionCard(
            title = "Extreme",
            description = "Smallest file, lower image quality",
            selected = option == 1,
            onClick = { option = 1 },
            badge = "PRO"
        )
        OptionCard(title = "Disabled", description = null, selected = false, onClick = {}, enabled = false)
    }
}

/** Demo values. */
private object Demo {
    const val DEFAULT_QUALITY = 0.8f
    const val DEFAULT_PROGRESS = 0.42f
    const val PAGES = 24
    const val TILES_PER_ROW = 2
    private const val PERCENT = 100

    /** "80 %" for 0.8. */
    fun percent(fraction: Float): String = "${(fraction * PERCENT).roundToInt()} %"
}
