/**
 * Conversion Result actions and the Canvas PDF to text preview.
 */
package com.paperloom.pdf.feature.tools.create.conversion

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.ConversionText
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImageExportTarget
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.component.ToolCta
import com.paperloom.pdf.core.ui.component.ToolScaffold
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.system.sharePdf
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.tools.create.R
import kotlinx.coroutines.launch

/**
 * Displays generated files and launches the platform share, save and folder pickers.
 *
 * @param onBack leaves the result.
 * @param viewModel manages the selected text variant and file actions.
 * @param resultAd app-owned placement shown when an export is ready.
 */
@Composable
internal fun ConversionResultScreen(
    onBack: () -> Unit,
    viewModel: ConversionResultViewModel = hiltViewModel(),
    resultAd: @Composable () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboardLabel = stringResource(R.string.pdf_convert_text)
    val copied = stringResource(R.string.pdf_convert_copied)
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(state.mime)) { uri ->
        uri?.let { viewModel.save(PdfDocumentRef(it.toString())) }
    }
    val folder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.publish(it.toString()) }
    }
    val storage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) viewModel.publish(null) else viewModel.permissionDenied()
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is ConversionResultEffect.Message ->
                scope.launch { snackbar.showSnackbar(effect.message.asString(context)) }
            is ConversionResultEffect.Share -> sharePdf(
                context, effect.uri, { message -> scope.launch { snackbar.showSnackbar(message) } }, state.mime
            )
            is ConversionResultEffect.Clipboard -> {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                clipboard?.setPrimaryClip(ClipData.newPlainText(clipboardLabel, effect.text))
                scope.launch { snackbar.showSnackbar(copied) }
            }
        }
    }
    ConversionResultContent(
        state = state,
        onBack = onBack,
        onCopy = viewModel::copyText,
        onShare = viewModel::share,
        onBreaks = viewModel::keepPageBreaks,
        snackbar = snackbar,
        resultAd = resultAd,
        onSave = {
            when {
                state.textMode || state.destination == ImageExportTarget.Zip -> state.name?.let { create.launch(it) }
                state.destination == ImageExportTarget.Folder -> folder.launch(null)
                Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && ContextCompat.checkSelfPermission(
                    context, Manifest.permission.WRITE_EXTERNAL_STORAGE
                ) != PackageManager.PERMISSION_GRANTED -> storage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                else -> viewModel.publish(null)
            }
        }
    )
}

/** Result layout with a fixed Save action and the appropriate content for each format. */
@Composable
private fun ConversionResultContent(
    state: ConversionResultState,
    onBack: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onBreaks: (Boolean) -> Unit,
    onSave: () -> Unit,
    snackbar: SnackbarHostState,
    resultAd: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ready = state.name != null && state.error == null && !state.busy
    val action = when {
        state.textMode -> R.string.pdf_convert_save
        state.destination == ImageExportTarget.Folder -> R.string.pdf_convert_save_folder
        state.destination == ImageExportTarget.Gallery -> R.string.pdf_convert_save_gallery
        else -> R.string.pdf_convert_save_zip
    }
    val size = if (state.bytes >= 0) UiText.FileSize(state.bytes).asString() else null
    val subtitle = when {
        state.name != null && size != null -> stringResource(R.string.pdf_convert_file_details, state.name, size)
        else -> state.name
    }
    val didPublish = state.publishedCount != null
    ToolScaffold(
        title = stringResource(if (state.textMode) R.string.pdf_convert_text else R.string.pdf_convert_images_ready),
        subtitle = subtitle,
        onBack = onBack,
        cta = ToolCta(stringResource(action), enabled = ready && !didPublish, loading = state.busy),
        onCta = onSave,
        modifier = modifier,
        snackbarHostState = snackbar,
        validationError = state.error?.asString()
    ) {
        if (state.name == null && state.error == null) SkeletonLoader()
        if (state.textMode && state.preview != null) TextPreview(state, onBreaks)
        state.publishedCount?.let {
            Text(pluralStringResource(R.plurals.pdf_convert_images_saved, it, it))
        }
        if (state.name != null) {
            if (state.error == null) resultAd()
            Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
                if (state.textMode) {
                    SecondaryButton(
                        text = stringResource(R.string.pdf_convert_copy),
                        modifier = Modifier.weight(1f),
                        onClick = onCopy,
                        enabled = ready
                    )
                }
                SecondaryButton(
                    text = stringResource(
                        if (state.textMode) R.string.pdf_convert_share else R.string.pdf_convert_share_zip
                    ),
                    modifier = Modifier.weight(1f),
                    onClick = onShare,
                    enabled = ready
                )
            }
        }
    }
}

/** A bounded, monospaced text viewport with a toggle that also selects the full export file. */
@Composable
private fun TextPreview(state: ConversionResultState, onBreaks: (Boolean) -> Unit) {
    val preview = state.preview ?: return
    val spacing = PaperloomTheme.spacing
    val blank = state.plain?.let { !it.truncated && it.text.isBlank() } == true
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = PaperloomTheme.sizes.cropPreviewHeight)
                .background(PaperloomTheme.colors.surface, RoundedCornerShape(PaperloomTheme.radii.lg))
                .verticalScroll(rememberScrollState())
                .padding(spacing.md)
        ) {
            Text(
                text = if (blank) stringResource(R.string.pdf_convert_no_text) else preview.text,
                style = PaperloomTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace
            )
        }
        if (preview.truncated && !blank) Text(stringResource(R.string.pdf_convert_preview_limit))
        if (state.marked != null) {
            Text(stringResource(R.string.pdf_convert_breaks), style = PaperloomTheme.typography.labelLarge)
            ChipRow(
                labels = listOf(
                    stringResource(R.string.pdf_convert_breaks_on),
                    stringResource(R.string.pdf_convert_breaks_off)
                ),
                selectedIndex = if (state.keepPageBreaks) 0 else 1,
                enabled = !state.busy,
                onSelect = { onBreaks(it == 0) }
            )
            Text(stringResource(R.string.pdf_convert_breaks_hint), style = PaperloomTheme.typography.bodySmall)
        }
    }
}

/** Preview of the numbered text variant under both palettes. */
@PreviewLightDark
@Composable
private fun TextResultPreview() {
    PaperloomTheme {
        val text = ConversionText("A text result", false)
        ConversionResultContent(
            state = ConversionResultState(
                textMode = true,
                destination = ImageExportTarget.Zip,
                name = "Preview.txt",
                plain = text,
                marked = text
            ),
            onBack = {},
            onCopy = {},
            onShare = {},
            onBreaks = {},
            onSave = {},
            snackbar = remember { SnackbarHostState() }
        )
    }
}
