/** Lists dated Trash entries and exposes explicit recovery and empty-trash actions. */
package com.paperloom.pdf.trash

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.R
import com.paperloom.pdf.core.domain.file.TrashRepository
import com.paperloom.pdf.core.domain.file.TrashedPdf
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import java.util.concurrent.TimeUnit
import kotlinx.serialization.Serializable

/** Opens Trash from Files or Settings. */
@Serializable
internal data object TrashRoute

/** Shows only app-private recovery copies, with explicit permanent deletion. */
@Composable
internal fun TrashScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    model: TrashViewModel = hiltViewModel()
) {
    val state by model.state.collectAsStateWithLifecycle()
    val spacing = PaperloomTheme.spacing
    var confirm by rememberSaveable { mutableStateOf(false) }
    val restore = rememberTrashRestore(model)
    LifecycleResumeEffect(model) {
        model.refresh()
        onPauseOrDispose { }
    }
    Scaffold(
        modifier = modifier,
        containerColor = PaperloomTheme.colors.background,
        topBar = { AppTopBar(stringResource(R.string.batch_d_trash), onBack = onBack) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            item { TrashSummary(state) }
            if (state.loading) item { SkeletonLoader() }
            items(state.entries, key = { it.id }) { entry ->
                TrashRow(entry, state.nowMillis, !state.busy) { restore(entry.id) }
            }
            if (state.entries.isNotEmpty()) item {
                SecondaryButton(stringResource(R.string.batch_d_empty_trash), { confirm = true }, enabled = !state.busy)
            }
        }
    }
    if (confirm) EmptyTrashDialog(
        onDismiss = { confirm = false },
        onEmpty = {
            confirm = false
            model.empty()
        }
    )
}

@Composable
private fun rememberTrashRestore(model: TrashViewModel): (String) -> Unit {
    val context = LocalContext.current
    var requested by rememberSaveable { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val id = requested
        requested = null
        if (granted && id != null) model.restore(id) else model.restoreDenied()
    }
    return { id ->
        val storage = Manifest.permission.WRITE_EXTERNAL_STORAGE
        val granted = ContextCompat.checkSelfPermission(context, storage) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P && !granted) {
            requested = id
            permission.launch(storage)
        } else {
            model.restore(id)
        }
    }
}

@Composable
private fun TrashSummary(state: TrashState) {
    val context = LocalContext.current
    val count = state.entries.size
    val bytes = Formatter.formatFileSize(context, state.entries.sumOf { it.sizeBytes })
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
        Text(pluralStringResource(R.plurals.batch_d_trash_count, count, count, bytes))
        Text(stringResource(R.string.batch_d_trash_retention, TrashRepository.RETENTION_DAYS))
        Text(stringResource(R.string.batch_d_restore_location))
        if (count == 0 && !state.loading && state.error == null) Text(stringResource(R.string.batch_d_trash_empty))
        state.notice?.let { Text(stringResource(it)) }
        state.error?.let { Text(it.toUiMessage().title.asString(), color = PaperloomTheme.colors.error) }
    }
}

@Composable
private fun TrashRow(item: TrashedPdf, now: Long, enabled: Boolean, restore: () -> Unit) {
    val context = LocalContext.current
    val remaining = (item.expiresAtMillis - now).coerceAtLeast(0)
    val dayMillis = TimeUnit.DAYS.toMillis(1)
    val days = ((remaining + dayMillis - 1) / dayMillis).coerceAtMost(TrashRepository.RETENTION_DAYS).toInt()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.name, style = PaperloomTheme.typography.titleMedium)
            Text(pluralStringResource(R.plurals.batch_d_days_left, days, days))
            Text(Formatter.formatFileSize(context, item.sizeBytes))
        }
        TextButton(onClick = restore, enabled = enabled && remaining > 0) {
            Text(stringResource(R.string.batch_d_restore))
        }
    }
}

@Composable
private fun EmptyTrashDialog(onDismiss: () -> Unit, onEmpty: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.batch_d_empty_trash)) },
        text = { Text(stringResource(R.string.batch_d_empty_confirm)) },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(android.R.string.cancel)) } },
        confirmButton = { TextButton(onEmpty) { Text(stringResource(R.string.batch_d_empty_trash)) } }
    )
}
