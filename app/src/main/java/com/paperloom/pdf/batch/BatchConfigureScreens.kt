/** Compose configuration for Text to PDF and Clean up. */
package com.paperloom.pdf.batch

import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.TextPdfPaper
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Holds the private text draft across configuration changes and keeps worker data opaque. */
@HiltViewModel
internal class TextDraftViewModel @Inject constructor(private val drafts: ToolSecretStore) : ViewModel() {
    /** Unsaved editor contents. Never persisted in a Compose saver. */
    var text by mutableStateOf("")
        private set

    /** Replaces the draft within the worker's supported size. */
    fun edit(value: String) {
        val bounded = value.take(ToolOptions.TextToPdf.MAX_CHARACTERS)
        text = if (bounded.lastOrNull()?.isHighSurrogate() == true) bounded.dropLast(1) else bounded
    }

    /** Stages the current text and returns an opaque worker handle with the selected style. */
    fun stage(paper: TextPdfPaper, landscape: Boolean, font: Int, narrow: Boolean): ToolOptions.TextToPdf =
        ToolOptions.TextToPdf(drafts.put(text), paper, landscape, font, narrow)
}

/** Resolves the chosen PDF's title through the app's file repository. */
@HiltViewModel
internal class CleanPdfViewModel @Inject constructor(private val files: FileRepository) : ViewModel() {
    /** Returns the display name, or null if the provider cannot describe this document. */
    suspend fun name(ref: PdfDocumentRef): String? = files.describe(ref).getOrNull()?.displayName
}

/** Edit a plain-text draft and choose its output PDF page style. */
@Composable
internal fun TextToPdfScreen(
    onBack: () -> Unit,
    onStart: (ToolOptions.TextToPdf) -> Unit,
    modifier: Modifier = Modifier,
    model: TextDraftViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var paper by rememberSaveable { mutableStateOf(TextPdfPaper.A4) }
    var landscape by rememberSaveable { mutableStateOf(false) }
    var font by rememberSaveable { mutableStateOf(DEFAULT_FONT) }
    var narrow by rememberSaveable { mutableStateOf(false) }
    val words = model.text.wordCount()
    BatchScaffold(R.string.batch_text_pdf, onBack, modifier) {
        TextButton(onClick = {
            val clipboard = context.getSystemService(ClipboardManager::class.java)
            val clip = clipboard?.primaryClip
            if (clip != null && clip.itemCount > 0) {
                clip.getItemAt(0).text?.let { model.edit(model.text + it) }
            }
        }) { Text(stringResource(R.string.batch_paste)) }
        OutlinedTextField(
            value = model.text,
            onValueChange = model::edit,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.batch_text_label)) },
            minLines = EDITOR_LINES
        )
        Text(pluralStringResource(R.plurals.batch_word_count, words, words))
        TextPdfStyle(
            paper, { paper = it }, font, { font = it }, landscape, { landscape = it }, narrow, { narrow = it }
        )
        PrimaryButton(
            stringResource(R.string.batch_create_pdf),
            { onStart(model.stage(paper, landscape, font, narrow)) },
            modifier = Modifier.fillMaxWidth(),
            enabled = model.text.isNotBlank()
        )
    }
}

@Composable
private fun TextPdfStyle(
    paper: TextPdfPaper,
    onPaper: (TextPdfPaper) -> Unit,
    font: Int,
    onFont: (Int) -> Unit,
    landscape: Boolean,
    onLandscape: (Boolean) -> Unit,
    narrow: Boolean,
    onNarrow: (Boolean) -> Unit
) {
    val spacing = PaperloomTheme.spacing
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        FilterChip(paper == TextPdfPaper.A4, { onPaper(TextPdfPaper.A4) },
            label = { Text(stringResource(R.string.batch_a4)) })
        FilterChip(
            paper == TextPdfPaper.Letter, { onPaper(TextPdfPaper.Letter) },
            label = { Text(stringResource(R.string.batch_letter)) }
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
        for (points in FONT_CHOICES) {
            FilterChip(font == points, { onFont(points) }, { Text(stringResource(R.string.batch_points, points)) })
        }
    }
    BatchToggle(R.string.batch_landscape, landscape, onLandscape)
    BatchToggle(R.string.batch_narrow_margins, narrow, onNarrow)
}

/** Select cleanup operations and save a separate copy through the normal worker flow. */
@Composable
internal fun CleanPdfScreen(
    ref: PdfDocumentRef,
    onBack: () -> Unit,
    onChange: () -> Unit,
    onStart: (ToolOptions.CleanUp) -> Unit,
    modifier: Modifier = Modifier,
    model: CleanPdfViewModel = hiltViewModel()
) {
    var title by remember(ref) { mutableStateOf<String?>(null) }
    LaunchedEffect(ref) { title = model.name(ref) }
    val defaults = ToolOptions.CleanUp()
    var metadata by rememberSaveable { mutableStateOf(defaults.metadata) }
    var rewrite by rememberSaveable { mutableStateOf(defaults.rewrite) }
    var thumbnails by rememberSaveable { mutableStateOf(defaults.thumbnails) }
    var scripts by rememberSaveable { mutableStateOf(defaults.scripts) }
    var annotations by rememberSaveable { mutableStateOf(defaults.annotations) }
    var bookmarks by rememberSaveable { mutableStateOf(defaults.bookmarks) }
    val options = ToolOptions.CleanUp(metadata, rewrite, thumbnails, scripts, annotations, bookmarks)
    BatchScaffold(R.string.batch_clean_pdf, onBack, modifier) {
        Text(title ?: stringResource(R.string.batch_selected_pdf), style = PaperloomTheme.typography.titleMedium)
        TextButton(onClick = onChange) { Text(stringResource(R.string.batch_change_pdf)) }
        Text(stringResource(R.string.batch_remove), style = PaperloomTheme.typography.titleMedium)
        BatchToggle(R.string.batch_metadata, metadata, { metadata = it })
        BatchToggle(R.string.batch_orphans, rewrite, { rewrite = it })
        BatchToggle(R.string.batch_thumbnails, thumbnails, { thumbnails = it })
        BatchToggle(R.string.batch_scripts, scripts, { scripts = it })
        BatchToggle(R.string.batch_annotations, annotations, { annotations = it })
        BatchToggle(R.string.batch_bookmarks, bookmarks, { bookmarks = it })
        Text(stringResource(R.string.batch_clean_summary))
        PrimaryButton(
            stringResource(R.string.batch_clean_pdf),
            { onStart(options) },
            enabled = options.hasSelection,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** Applies the same header and scrolling surface to the Batch A tool screens. */
@Composable
internal fun BatchScaffold(
    title: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val spacing = PaperloomTheme.spacing
    Scaffold(
        modifier = modifier,
        containerColor = PaperloomTheme.colors.background,
        topBar = { AppTopBar(stringResource(title), onBack = onBack) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState())
                .padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            content = content
        )
    }
}

@Composable
private fun BatchToggle(label: Int, checked: Boolean, change: (Boolean) -> Unit) {
    val spacing = PaperloomTheme.spacing
    Row(
        Modifier.fillMaxWidth().heightIn(min = spacing.minTouchTarget)
            .toggleable(checked, role = Role.Checkbox, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
    ) {
        Checkbox(checked, onCheckedChange = null)
        Text(stringResource(label))
    }
}

private fun String.wordCount(): Int {
    var words = 0
    var inWord = false
    for (char in this) {
        val nonSpace = !char.isWhitespace()
        if (nonSpace && !inWord) words++
        inWord = nonSpace
    }
    return words
}

private val FONT_CHOICES = listOf(10, 12, 16, 20)
private const val DEFAULT_FONT = 12
private const val EDITOR_LINES = 7
