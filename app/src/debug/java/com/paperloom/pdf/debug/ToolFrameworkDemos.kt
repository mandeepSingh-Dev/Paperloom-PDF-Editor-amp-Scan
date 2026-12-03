/**
 * Gallery demo for the tool framework pieces in `core:ui` (`:app` debug, Phase 7): the file
 * picker row with order badges and a disabled reason (P7.3), `ToolScaffold` (P7.4) with a
 * validation line you can shake, and the Save as name field `FileNameField` (P7.7; "?" in the
 * name shows the error and shakes). Debug-only: the gallery never ships in release builds.
 */
package com.paperloom.pdf.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.model.tool.ToolGroup
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.FileNameField
import com.paperloom.pdf.core.ui.component.PickerFileRow
import com.paperloom.pdf.core.ui.component.SelectedFileInfo
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.tool.gradient

/**
 * P7.3 + P7.4 + P7.7: picker rows (tap to toggle order), a ToolScaffold whose button shakes an
 * error, and the Save as name field.
 */
@Composable
internal fun ToolFrameworkDemo() {
    var picked by remember { mutableStateOf(listOf(0)) }
    var shake by remember { mutableIntStateOf(0) }
    var keepOriginal by remember { mutableStateOf(true) }
    var saveName by remember { mutableStateOf("Invoice_March_2026_compressed") }
    var nameShake by remember { mutableIntStateOf(0) }
    val gradient = ToolGroup.MergeSplit.gradient
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
        Column {
            listOf("Invoice_March.pdf", "Offer_Letter.pdf", "Bank_Statement.pdf").forEachIndexed { index, name ->
                PickerFileRow(
                    name = name,
                    details = "1.2 MB · Today",
                    onClick = { picked = if (index in picked) picked - index else picked + index },
                    showOrderBadge = true,
                    order = picked.indexOf(index).takeIf { it >= 0 }?.plus(1),
                    badgeGradient = gradient
                )
            }
            PickerFileRow(
                name = "Electricity_Bill.pdf",
                details = "340 KB",
                onClick = {},
                disabledReason = "Not password-protected"
            )
        }
        // A fixed height: ToolScaffold fills the screen and can't sit in a lazy list unbounded.
        Box(modifier = Modifier.fillMaxWidth().height(PaperloomTheme.sizes.toolGlowHeight * 2)) {
            ToolScaffold(
                title = "Compress PDF",
                onBack = {},
                cta = ToolCta(text = "Compress"),
                onCta = { shake++ },
                gradient = ToolGroup.SecurityOptimize.gradient,
                selectedFile = SelectedFileInfo(name = "Project_Proposal_v3.pdf", details = "24.6 MB · 24 pages"),
                onChangeFile = {},
                validationError = if (shake > 0) "File not found" else null,
                errorShakeTrigger = shake
            ) {
                SettingsGroup {
                    AppSwitch(
                        checked = keepOriginal,
                        onCheckedChange = { keepOriginal = it },
                        label = "Keep the original"
                    )
                }
            }
        }
        val nameInvalid = '?' in saveName
        FileNameField(
            value = saveName,
            onValueChange = {
                saveName = it
                if ('?' in it) nameShake++
            },
            label = "File name",
            error = if (nameInvalid) AppError.NameInvalid().toUiMessage().body else null,
            shakeTrigger = nameShake
        )
    }
}
