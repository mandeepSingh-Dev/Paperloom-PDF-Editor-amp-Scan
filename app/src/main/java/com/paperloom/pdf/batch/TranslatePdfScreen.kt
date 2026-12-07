/** Local PDF translation and explicit UTF-8 export. */
package com.paperloom.pdf.batch

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.R
import com.paperloom.pdf.core.domain.tool.TranslationOutcome
import com.paperloom.pdf.core.domain.tool.TranslationRequest
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import java.util.Locale

/** Select languages and pages, preview both texts, and choose whether to export the translation. */
@Composable
internal fun TranslatePdfScreen(
    ref: PdfDocumentRef?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    model: TranslateViewModel = hiltViewModel()
) {
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) {
        model.save(it?.let { uri -> PdfDocumentRef(uri.toString()) })
    }
    var source by rememberSaveable { mutableStateOf("en") }
    var target by rememberSaveable { mutableStateOf("hi") }
    var scope by rememberSaveable { mutableStateOf(TranslationScope.Page) }
    var range by rememberSaveable { mutableStateOf("1") }
    val editable = !state.busy && state.downloadCount == 0
    BatchScaffold(R.string.batch_translate, onBack, modifier) {
        TranslationControls(
            source, target,
            onSource = {
                source = it
                model.cancel()
            },
            onTarget = {
                target = it
                model.cancel()
            },
            scope = scope, range = range, enabled = editable, showPages = ref != null, languages = model.languages,
            onScope = {
                scope = it
                range = if (it == TranslationScope.Page) "1" else ""
                model.cancel()
            },
            onRange = {
                range = it.take(MAX_RANGE_LENGTH)
                model.cancel()
            }
        )
        Text(stringResource(R.string.batch_translate_plain))
        val message = state.message
        val error = state.error
        if (message != null) Text(stringResource(message))
        if (error != null) Text(error.toUiMessage().title.asString(), color = PaperloomTheme.colors.error)
        val validScope = when (scope) {
            TranslationScope.Page -> (range.toIntOrNull() ?: 0) > 0
            TranslationScope.Range -> range.isNotBlank()
            TranslationScope.All -> true
        }
        PrimaryButton(
            stringResource(R.string.batch_translate),
            {
                val pages = if (scope == TranslationScope.All) null else range
                model.translate(ref, TranslationRequest(source, target, pages))
            },
            enabled = editable && source != target && (ref == null || validScope),
            loading = state.busy,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.busy && state.result == null) {
            TextButton(onClick = model::cancel) { Text(stringResource(android.R.string.cancel)) }
        }
        state.result?.let { result ->
            TranslationResult(
                result, enabled = editable,
                share = {
                    val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_TEXT, result.translated)
                    try {
                        context.startActivity(Intent.createChooser(send, null))
                    } catch (_: ActivityNotFoundException) {
                        model.exportError(R.string.batch_share_failed)
                    }
                },
                save = {
                    if (model.beginSave()) {
                        try {
                            picker.launch("Translation.txt")
                        } catch (_: ActivityNotFoundException) {
                            model.save(null)
                            model.exportError(R.string.batch_save_picker_failed)
                        }
                    }
                }
            )
        }
    }
    if (state.downloadCount > 0) DownloadPrompt(state.downloadCount, model::confirmDownload, model::cancel)
}

@Composable
private fun TranslationControls(
    source: String,
    target: String,
    onSource: (String) -> Unit,
    onTarget: (String) -> Unit,
    scope: TranslationScope,
    range: String,
    enabled: Boolean,
    showPages: Boolean,
    languages: List<String>,
    onScope: (TranslationScope) -> Unit,
    onRange: (String) -> Unit
) {
    val spacing = PaperloomTheme.spacing
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
        LanguagePicker(R.string.batch_from, source, languages, enabled, onSource)
        LanguagePicker(R.string.batch_to, target, languages, enabled, onTarget)
    }
    if (!showPages) return
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        for (choice in TranslationScope.entries) {
            FilterChip(
                selected = scope == choice, onClick = { onScope(choice) },
                label = { Text(stringResource(choice.label)) }, enabled = enabled
            )
        }
    }
    if (scope != TranslationScope.All) {
        OutlinedTextField(
            value = range, onValueChange = onRange, enabled = enabled, singleLine = true,
            label = {
                val id = if (scope == TranslationScope.Page) R.string.batch_page else R.string.batch_ranges
                Text(stringResource(id))
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (scope == TranslationScope.Page) KeyboardType.Number else KeyboardType.Text
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LanguagePicker(
    label: Int,
    selected: String,
    languages: List<String>,
    enabled: Boolean,
    choose: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(stringResource(label))
        TextButton(onClick = { open = true }, enabled = enabled) { Text(languageName(selected)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (language in languages.sortedBy(::languageName)) {
                DropdownMenuItem(text = { Text(languageName(language)) }, onClick = {
                    open = false
                    choose(language)
                })
            }
        }
    }
}

@Composable
private fun TranslationResult(result: TranslationOutcome.Text, enabled: Boolean, share: () -> Unit, save: () -> Unit) {
    Text(stringResource(R.string.batch_original), style = PaperloomTheme.typography.titleMedium)
    SelectionContainer { Text(result.original) }
    Text(stringResource(R.string.batch_translated), style = PaperloomTheme.typography.titleMedium)
    SelectionContainer { Text(result.translated) }
    Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        TextButton(onClick = share, enabled = enabled) { Text(stringResource(R.string.batch_share)) }
        TextButton(onClick = save, enabled = enabled) { Text(stringResource(R.string.batch_save_txt)) }
    }
}

@Composable
private fun DownloadPrompt(models: Int, confirm: () -> Unit, dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.batch_download_title)) },
        text = { Text(pluralStringResource(R.plurals.batch_download_size, models, models)) },
        confirmButton = { TextButton(onClick = confirm) { Text(stringResource(R.string.batch_allow_mobile)) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(android.R.string.cancel)) } }
    )
}

private fun languageName(tag: String): String = Locale.forLanguageTag(tag).getDisplayLanguage(Locale.getDefault())

private enum class TranslationScope(val label: Int) {
    Page(R.string.batch_one_page), Range(R.string.batch_pick_pages), All(R.string.batch_whole_pdf)
}

private const val MAX_RANGE_LENGTH = 250
