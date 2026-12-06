/**
 * Reusable stamp selection and custom label entry in feature:annotate.
 */
package com.paperloom.pdf.feature.annotate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.paperloom.pdf.core.model.annotation.StampKind
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Offers built-in, dated and saved custom stamps.
 * @param labels saved custom wording.
 * @param onEvent sends the selected stamp or dismisses the picker.
 * @param modifier applied to the sheet.
 */
@Composable
internal fun StampPicker(labels: List<String>, onEvent: (AnnotateEvent) -> Unit, modifier: Modifier = Modifier) {
    AppBottomSheet(
        title = stringResource(R.string.annotate_stamp_picker),
        onDismissRequest = { onEvent(AnnotatePanelEvent.Close) },
        modifier = modifier
    ) {
        StampPickerContent(labels, onEvent)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StampPickerContent(labels: List<String>, onEvent: (AnnotateEvent) -> Unit, modifier: Modifier = Modifier) {
    var tab by remember { mutableIntStateOf(STANDARD_TAB) }
    val builtIn = stampLabels()
    val options = when (tab) {
        STANDARD_TAB -> standardStamps.map { StampSelection(it) }
        DYNAMIC_TAB -> listOf(StampSelection(StampKind.Date), StampSelection(StampKind.DateTime))
        else -> labels.map { StampSelection(StampKind.Custom, it) }
    }
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        SegmentedControl(
            options = listOf(
                stringResource(R.string.annotate_stamp_standard),
                stringResource(R.string.annotate_stamp_dynamic),
                stringResource(R.string.annotate_stamp_custom)
            ),
            selectedIndex = tab,
            onSelect = { tab = it }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalArrangement = Arrangement.spacedBy(spacing.xs)
        ) {
            options.forEach { stamp ->
                SecondaryButton(
                    text = stamp.label ?: builtIn.getValue(stamp.kind),
                    onClick = { onEvent(AnnotatePanelEvent.ChooseStamp(stamp)) },
                    color = stampTint(stamp.kind)
                )
            }
        }
        if (tab == CUSTOM_TAB) CustomStampEntry(onEvent)
    }
}

@Composable
private fun CustomStampEntry(onEvent: (AnnotateEvent) -> Unit, modifier: Modifier = Modifier) {
    var editing by remember { mutableStateOf(false) }
    var label by remember { mutableStateOf("") }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        if (editing) {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it.take(MAX_STAMP_LABEL) },
                label = { Text(stringResource(R.string.annotate_stamp_label)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        PrimaryButton(
            text = stringResource(R.string.annotate_stamp_create),
            enabled = !editing || label.isNotBlank(),
            onClick = {
                if (editing) onEvent(AnnotatePanelEvent.CreateStamp(label)) else editing = true
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun stampTint(kind: StampKind) = when (kind) {
    StampKind.Approved, StampKind.Paid -> PaperloomTheme.colors.success
    StampKind.Draft -> PaperloomTheme.colors.warning
    StampKind.Rejected, StampKind.Confidential, StampKind.Void -> PaperloomTheme.colors.error
    else -> PaperloomTheme.colors.primary
}

@Preview
@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StampPickerPreview() {
    PaperloomTheme { StampPickerContent(emptyList(), {}) }
}

private const val STANDARD_TAB = 0
private const val DYNAMIC_TAB = 1
private const val CUSTOM_TAB = 2

private val standardStamps = listOf(
    StampKind.Approved, StampKind.Paid, StampKind.Draft, StampKind.Confidential,
    StampKind.Received, StampKind.Void, StampKind.Rejected
)
