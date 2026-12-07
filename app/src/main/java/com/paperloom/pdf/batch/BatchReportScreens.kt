/** Read-only Word count and Document info screens for Phase 18 Batch B. */
package com.paperloom.pdf.batch

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.DocumentContent
import com.paperloom.pdf.core.domain.tool.WordStatistics
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Counts the whole document by default and supports selected 1-based page ranges. */
@Composable
internal fun WordCountScreen(
    ref: PdfDocumentRef,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    model: BatchBViewModel = hiltViewModel()
) {
    val file by produceState<FileEntry?>(null, ref) { value = model.file(ref) }
    var scope by rememberSaveable(ref.uri) { mutableStateOf(WordScope.All) }
    var range by rememberSaveable(ref.uri) { mutableStateOf("") }
    var applied by rememberSaveable(ref.uri) { mutableStateOf<String?>(null) }
    var attempt by remember(ref) { mutableStateOf(0) }
    var result by remember(ref) { mutableStateOf<AppResult<WordStatistics>?>(null) }
    LaunchedEffect(ref, attempt) {
        result = null
        result = model.words(ref, applied)
    }
    BatchScaffold(R.string.batch_b_word_count, onBack, modifier) {
        PdfName(file)
        Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
            for (choice in WordScope.entries) {
                FilterChip(
                    selected = scope == choice,
                    onClick = { scope = choice },
                    label = { Text(stringResource(choice.label)) }
                )
            }
        }
        if (scope == WordScope.Custom) {
            OutlinedTextField(
                value = range,
                onValueChange = { range = it.take(MAX_COUNT_RANGE) },
                singleLine = true,
                label = { Text(stringResource(R.string.batch_ranges)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        PrimaryButton(
            text = stringResource(R.string.batch_b_count),
            onClick = {
                applied = if (scope == WordScope.All) null else range
                attempt++
            },
            enabled = scope == WordScope.All || range.isNotBlank()
        )
        when (val stats = result) {
            null -> SkeletonLoader()
            is AppResult.Failure -> BatchBError(stats.error)
            is AppResult.Success -> WordCountReport(stats.value)
        }
    }
}

@Composable
private fun WordCountReport(stats: WordStatistics) {
    val format = java.text.NumberFormat.getIntegerInstance()
    Detail(R.string.batch_b_words, format.format(stats.words))
    Detail(R.string.batch_b_characters, format.format(stats.characters))
    Detail(R.string.batch_b_non_whitespace, format.format(stats.nonWhitespace))
    Detail(R.string.batch_b_pages, format.format(stats.pages))
    Detail(R.string.batch_b_words_per_page, format.format(stats.words / stats.pages.coerceAtLeast(1)))
    val minutes = (stats.words + WORDS_PER_MINUTE - 1) / WORDS_PER_MINUTE
    Detail(R.string.batch_b_reading_time, stringResource(R.string.batch_b_minutes, format.format(minutes)))
    if (stats.pagesWithoutText > 0) {
        Text(pluralStringResource(R.plurals.batch_b_no_text_pages, stats.pagesWithoutText, stats.pagesWithoutText))
    }
}

/** Reports file, content and security facts without editing the document. */
@Composable
internal fun DocumentInfoScreen(
    ref: PdfDocumentRef,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    model: BatchBViewModel = hiltViewModel()
) {
    val file by produceState<FileEntry?>(null, ref) { value = model.file(ref) }
    val facts by produceState<DocumentFacts?>(null, ref) {
        value = coroutineScope {
            val summary = async { model.summary(ref) }
            val content = async { model.content(ref) }
            DocumentFacts(summary.await(), content.await())
        }
    }
    BatchScaffold(R.string.batch_b_info, onBack, modifier) {
        PdfName(file)
        FileFacts(file, facts?.summary)
        when (val loaded = facts) {
            null -> SkeletonLoader()
            else -> {
                if (loaded.summary is AppResult.Success) SecurityFacts(loaded.summary.value)
                when (val content = loaded.content) {
                    is AppResult.Success -> ContentFacts(content.value)
                    is AppResult.Failure -> if (loaded.summary is AppResult.Success) BatchBError(content.error)
                }
            }
        }
    }
}

@Composable
private fun FileFacts(file: FileEntry?, summary: AppResult<PdfDocumentInfo>?) {
    val context = LocalContext.current
    Text(stringResource(R.string.batch_b_file), style = PaperloomTheme.typography.titleMedium)
    if (file != null && file.sizeBytes >= 0) {
        Detail(R.string.batch_b_size, Formatter.formatFileSize(context, file.sizeBytes))
    }
    when (summary) {
        null -> Unit
        is AppResult.Failure -> BatchBError(summary.error)
        is AppResult.Success -> {
            val info = summary.value
            Detail(R.string.batch_b_pages, info.pageCount.toString())
            info.version?.let { Detail(R.string.batch_b_version, it.toString()) }
            info.firstPageSize?.let {
                val dimensions = stringResource(
                    R.string.batch_b_page_dimensions, it.widthPt.toInt(), it.heightPt.toInt()
                )
                Detail(R.string.batch_b_page_size, dimensions)
            }
        }
    }
}

@Composable
private fun SecurityFacts(info: PdfDocumentInfo) {
    Text(stringResource(R.string.batch_b_security), style = PaperloomTheme.typography.titleMedium)
    val encrypted = if (info.isEncrypted) R.string.batch_b_yes else R.string.batch_b_no
    Detail(R.string.batch_b_encryption, stringResource(encrypted))
    Detail(R.string.batch_b_signed, stringResource(if (info.isSigned) R.string.batch_b_yes else R.string.batch_b_no))
    Detail(
        R.string.batch_b_printing,
        stringResource(if (info.permissions.canPrint) R.string.batch_b_allowed else R.string.batch_b_restricted)
    )
}

@Composable
private fun ContentFacts(content: DocumentContent) {
    Text(stringResource(R.string.batch_b_content), style = PaperloomTheme.typography.titleMedium)
    Detail(R.string.batch_b_fonts, stringResource(R.string.batch_b_fonts_value, content.fonts, content.embeddedFonts))
    Detail(R.string.batch_b_images, content.images.toString())
    Detail(R.string.batch_b_annotations, content.annotations.toString())
    Detail(R.string.batch_b_forms, content.formFields.toString())
}

/** Displays a catalogued app error without PDF paths or content. */
@Composable
internal fun BatchBError(error: AppError) {
    val message = error.toUiMessage()
    Text(message.title.asString(), color = PaperloomTheme.colors.error)
    Text(message.body.asString())
}

/** Displays the provider's PDF name or a neutral fallback. */
@Composable
internal fun PdfName(file: FileEntry?) {
    Text(
        file?.displayName ?: stringResource(R.string.batch_selected_pdf),
        style = PaperloomTheme.typography.titleMedium
    )
}

@Composable
private fun Detail(label: Int, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(label))
        Text(value)
    }
}

private data class DocumentFacts(val summary: AppResult<PdfDocumentInfo>, val content: AppResult<DocumentContent>)

private enum class WordScope(val label: Int) { All(R.string.batch_b_all_pages), Custom(R.string.batch_b_custom_pages) }

private const val MAX_COUNT_RANGE = 200
private const val WORDS_PER_MINUTE = 250
