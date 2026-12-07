/** Permissions, Bates numbering and N-up configuration screens. */
package com.paperloom.pdf.batch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.BatesNumbering
import com.paperloom.pdf.core.model.tool.PageNumberPosition
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/** Applies reader-enforced PDF permissions with an owner password. */
@Composable
internal fun PermissionsScreen(
    onBack: () -> Unit,
    onStart: (ToolOptions.Permissions) -> Unit,
    modifier: Modifier = Modifier,
    model: BatchCViewModel = hiltViewModel()
) {
    var print by rememberSaveable { mutableStateOf(true) }
    var highQuality by rememberSaveable { mutableStateOf(false) }
    var copy by rememberSaveable { mutableStateOf(false) }
    var edit by rememberSaveable { mutableStateOf(false) }
    var comments by rememberSaveable { mutableStateOf(true) }
    var forms by rememberSaveable { mutableStateOf(true) }
    var owner by remember { mutableStateOf("") }
    val valid = owner.isNotBlank() && owner.toByteArray(Charsets.UTF_8).size <= PASSWORD_BYTES
    BatchScaffold(R.string.batch_c_permissions, onBack, modifier) {
        Text(stringResource(R.string.batch_c_allowed_actions))
        BatchCCheck(R.string.batch_c_print, print) { print = it }
        BatchCCheck(R.string.batch_c_high_quality, print && highQuality, enabled = print) { highQuality = it }
        BatchCCheck(R.string.batch_c_copy, copy) { copy = it }
        BatchCCheck(R.string.batch_c_edit, edit) { edit = it }
        BatchCCheck(R.string.batch_c_comments, comments) { comments = it }
        BatchCCheck(R.string.batch_c_forms, forms) { forms = it }
        Text(stringResource(R.string.batch_c_screen_reader))
        BatchCPassword(R.string.batch_c_owner, owner, { owner = it }, isError = owner.isNotEmpty() && !valid)
        Text(stringResource(R.string.batch_c_permissions_warning))
        PrimaryButton(
            stringResource(R.string.batch_c_apply_permissions),
            { onStart(ToolOptions.Permissions(model.stage(owner), print, highQuality, copy, edit, comments, forms)) },
            modifier = Modifier.fillMaxWidth(),
            enabled = valid
        )
    }
}

private data class BatesFiles(val names: List<String>, val pages: List<Int>)

/** Previews a Bates sequence for the chosen file order and styles. */
@Composable
internal fun BatesScreen(
    refs: List<PdfDocumentRef>,
    onBack: () -> Unit,
    onStart: (ToolOptions.Bates) -> Unit,
    modifier: Modifier = Modifier,
    model: BatchCViewModel = hiltViewModel()
) {
    var prefix by remember { mutableStateOf("") }
    var suffix by remember { mutableStateOf("") }
    var start by rememberSaveable { mutableStateOf("1") }
    var digits by rememberSaveable { mutableStateOf("6") }
    var position by rememberSaveable { mutableStateOf(PageNumberPosition.BottomRight) }
    var continuous by rememberSaveable { mutableStateOf(true) }
    val facts by produceState<BatesFiles?>(null, refs) {
        val names = refs.map { model.describe(it).getOrNull()?.displayName.orEmpty() }
        val pages = refs.map { model.inspect(it).getOrNull()?.pageCount ?: 0 }
        value = BatesFiles(names, pages)
    }
    val first = start.toLongOrNull()?.takeIf { it in 0..BatesNumbering.MAX_START }
    val padding = digits.toIntOrNull()?.takeIf { it in 1..BatesNumbering.MAX_DIGITS }
    val valid = first != null && padding != null && BatesNumbering.accepts(prefix) && BatesNumbering.accepts(suffix)
    BatchScaffold(R.string.batch_c_bates, onBack, modifier) {
        val pages = facts?.pages.orEmpty()
        if (valid && first != null && padding != null && pages.isNotEmpty() && pages.all { it > 0 }) {
            val length = if (continuous) pages.sumOf { it.toLong() } else pages.max().toLong()
            Text(stringResource(R.string.batch_c_bates_range,
                BatesNumbering.label(prefix, first, padding, suffix),
                BatesNumbering.label(prefix, first + length - 1, padding, suffix)
            ), style = PaperloomTheme.typography.titleMedium)
        }
        BatesFields(
            prefix, { prefix = it.take(BatesNumbering.MAX_AFFIX) },
            suffix, { suffix = it.take(BatesNumbering.MAX_AFFIX) },
            start, { start = it.take(MAX_START_LENGTH) }, digits, { digits = it.take(DIGITS_LENGTH) }
        )
        BatesPositions(position) { position = it }
        if (refs.size > 1) BatchCCheck(R.string.batch_c_continue, continuous) { continuous = it }
        facts?.names?.forEachIndexed { index, name ->
            val title = name.ifBlank { stringResource(R.string.batch_selected_pdf) }
            Text(stringResource(R.string.batch_c_file_in_order, index + 1, title))
        }
        PrimaryButton(
            stringResource(R.string.batch_c_apply_bates),
            {
                if (first != null && padding != null) onStart(
                    ToolOptions.Bates(model.stage(prefix), model.stage(suffix), first, padding, position, continuous)
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = valid
        )
    }
}

@Composable
private fun BatesFields(
    prefix: String,
    onPrefix: (String) -> Unit,
    suffix: String,
    onSuffix: (String) -> Unit,
    start: String,
    onStart: (String) -> Unit,
    digits: String,
    onDigits: (String) -> Unit
) {
    BatchCField(R.string.batch_c_prefix, prefix, onPrefix, error = !BatesNumbering.accepts(prefix))
    BatchCField(R.string.batch_c_suffix, suffix, onSuffix, error = !BatesNumbering.accepts(suffix))
    Text(stringResource(R.string.batch_c_affix_help))
    BatchCField(R.string.batch_c_start, start, onStart, numeric = true)
    BatchCField(R.string.batch_c_digits, digits, onDigits, numeric = true)
}

@Composable
private fun BatesPositions(position: PageNumberPosition, select: (PageNumberPosition) -> Unit) {
    val choices = listOf(
        PageNumberPosition.BottomRight to R.string.batch_c_bottom_right,
        PageNumberPosition.BottomLeft to R.string.batch_c_bottom_left,
        PageNumberPosition.TopRight to R.string.batch_c_top_right
    )
    Column {
        Text(stringResource(R.string.batch_c_position))
        for ((value, label) in choices) {
            FilterChip(position == value, { select(value) }, label = { Text(stringResource(label)) })
        }
    }
}

/** Configures A4 landscape imposition and previews the arrangement. */
@Composable
internal fun NupScreen(
    ref: PdfDocumentRef,
    onBack: () -> Unit,
    onStart: (ToolOptions.Nup) -> Unit,
    modifier: Modifier = Modifier,
    model: BatchCViewModel = hiltViewModel()
) {
    var count by rememberSaveable { mutableStateOf(2) }
    var border by rememberSaveable { mutableStateOf(false) }
    var downFirst by rememberSaveable { mutableStateOf(false) }
    val result by produceState<AppResult<PdfDocumentInfo>?>(null, ref) { value = model.inspect(ref) }
    val file by produceState<FileEntry?>(null, ref) { value = model.describe(ref).getOrNull() }
    BatchScaffold(R.string.batch_c_nup, onBack, modifier) {
        PdfName(file)
        val info = (result as? AppResult.Success)?.value
        val error = (result as? AppResult.Failure)?.error
        if (error != null) BatchBError(error)
        if (info != null) {
            val sheets = (info.pageCount - 1) / count + 1
            Text(stringResource(R.string.batch_c_nup_summary, info.pageCount, sheets))
        }
        NupControls(count, { count = it }, border, { border = it }, downFirst, { downFirst = it })
        Text(stringResource(R.string.batch_c_nup_content))
        PrimaryButton(
            stringResource(R.string.batch_c_create_sheets),
            { onStart(ToolOptions.Nup(count, border, downFirst)) },
            modifier = Modifier.fillMaxWidth(),
            enabled = info != null
        )
    }
}

@Composable
private fun NupControls(
    count: Int,
    choose: (Int) -> Unit,
    border: Boolean,
    onBorder: (Boolean) -> Unit,
    downFirst: Boolean,
    onOrder: (Boolean) -> Unit
) {
    val spacing = PaperloomTheme.spacing
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        for (choice in NUP_COUNTS) {
            FilterChip(count == choice, { choose(choice) }, label = { Text(choice.toString()) })
        }
    }
    val columns = if (count <= 4) 2 else 3
    val rows = count / columns
    Surface(color = PaperloomTheme.colors.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
            for (row in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    for (column in 0 until columns) {
                        val page = 1 + if (downFirst) column * rows + row else row * columns + column
                        Surface(modifier = Modifier.weight(1f), color = PaperloomTheme.colors.surface) {
                            Text(page.toString(), modifier = Modifier.padding(spacing.sm))
                        }
                    }
                }
            }
        }
    }
    BatchCCheck(R.string.batch_c_border, border, onChange = onBorder)
    BatchCCheck(R.string.batch_c_down_first, downFirst, onChange = onOrder)
}

/** Accessible shared toggle for Batch C configuration. */
@Composable
internal fun BatchCCheck(label: Int, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Row(
        Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget)
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked, onCheckedChange = null, enabled = enabled)
        Text(stringResource(label))
    }
}

/** One labelled text or numeric input used by Batch C. */
@Composable
internal fun BatchCField(
    label: Int,
    value: String,
    change: (String) -> Unit,
    numeric: Boolean = false,
    error: Boolean = false
) {
    OutlinedTextField(
        value = value, onValueChange = change, singleLine = true, isError = error,
        label = { Text(stringResource(label)) },
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
        modifier = Modifier.fillMaxWidth()
    )
}

private const val PASSWORD_BYTES = 127
private const val MAX_START_LENGTH = 9
private const val DIGITS_LENGTH = 2
private val NUP_COUNTS = listOf(2, 4, 6, 9)
