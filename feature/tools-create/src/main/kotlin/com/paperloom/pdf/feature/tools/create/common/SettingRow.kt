/**
 * A small label over a segmented control (`feature:tools-create`, Phase 10).
 *
 * The settings rows of the create tools: Images to PDF's Page size / Margin / Quality card (canvas
 * `ImagesToPdf`), Scan review's Page size / Quality and Blank PDF's options. Only this module uses
 * it, so it stays here rather than in the kit.
 */
package com.paperloom.pdf.feature.tools.create.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.paperloom.pdf.core.ui.component.SegmentedControl
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Labelled segmented control.
 *
 * @param label the setting's name ("Page size").
 * @param options segment labels, in order.
 * @param selectedIndex the selected segment.
 * @param onSelect called with the tapped segment's index.
 * @param modifier position; fills the width.
 * @param enabled false dims it (e.g. Margin while Fit image is chosen).
 */
@Composable
internal fun SettingRow(
    label: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
        Text(text = label, style = PaperloomTheme.typography.labelMedium, color = PaperloomTheme.colors.contentMuted)
        SegmentedControl(options = options, selectedIndex = selectedIndex, onSelect = onSelect, enabled = enabled)
    }
}
