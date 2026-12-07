/** App-layer Compose workspace shown inside the screenshot-protected Vault route. */
package com.paperloom.pdf.vault

import android.app.Activity
import android.content.ActivityNotFoundException
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import com.paperloom.pdf.R
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.vault.VaultEntry
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.motion.debouncedClickable
import com.paperloom.pdf.core.ui.system.sharePdf
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

internal class VaultLaunchers(val add: () -> Unit, val export: (VaultEntry) -> Unit, val move: (PdfDocumentRef) -> Unit)

/** Registers system result callbacks for the lifetime of the route, including after a lock. */
@Composable
internal fun rememberVaultLaunchers(workspace: VaultWorkspaceViewModel): VaultLaunchers {
    val add = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(), workspace::receiveImports
    )
    val export = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"), workspace::receiveExport
    )
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        workspace.receiveDelete(it.resultCode == Activity.RESULT_OK)
    }
    return VaultLaunchers(
        add = {
            if (workspace.beginPicker()) {
                try {
                    add.launch(arrayOf("application/pdf"))
                } catch (_: ActivityNotFoundException) {
                    workspace.receiveImports(emptyList())
                    workspace.notice(R.string.vault_picker_failed)
                }
            }
        },
        export = { entry ->
            if (workspace.beginExport(entry)) {
                try {
                    val safeName = entry.displayName.substringAfterLast('/').substringAfterLast('\\')
                    export.launch(safeName.ifBlank { "document.pdf" })
                } catch (_: ActivityNotFoundException) {
                    workspace.receiveExport(null)
                    workspace.notice(R.string.vault_picker_failed)
                }
            }
        },
        move = { source ->
            workspace.importFiles(listOf(source)) { sender ->
                try {
                    consent.launch(IntentSenderRequest.Builder(sender).build())
                } catch (_: ActivityNotFoundException) {
                    workspace.receiveDelete(false)
                }
            }
        }
    )
}

@Composable
internal fun VaultWorkspaceScreen(
    state: VaultWorkspaceState,
    preview: VaultPreview?,
    workspace: VaultWorkspaceViewModel,
    launchers: VaultLaunchers,
    sourceUri: String?,
    canImport: Boolean,
    onOpenPro: () -> Unit,
    onBack: () -> Unit,
    onLock: () -> Unit,
    onSecurity: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        containerColor = PaperloomTheme.colors.background,
        topBar = {
            AppTopBar(
                preview?.entry?.displayName ?: stringResource(R.string.settings_vault),
                onBack = onBack,
                actions = {
                    TextButton(onClick = onLock) { Text(stringResource(R.string.vault_access_lock)) }
                }
            )
        }
    ) { padding ->
        if (preview != null) {
            VaultPreviewContent(preview, workspace.preview::changePage, Modifier.padding(padding))
        } else {
            VaultDocumentList(state, workspace, launchers, sourceUri, canImport, onOpenPro, onSecurity, padding)
        }
    }
}

@Composable
private fun VaultDocumentList(
    state: VaultWorkspaceState,
    workspace: VaultWorkspaceViewModel,
    launchers: VaultLaunchers,
    sourceUri: String?,
    canImport: Boolean,
    onOpenPro: () -> Unit,
    onSecurity: () -> Unit,
    padding: PaddingValues
) {
    val spacing = PaperloomTheme.spacing
    var entry by remember { mutableStateOf<VaultEntry?>(null) }
    Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = spacing.lg)) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            item { VaultSummary(state.entries, onSecurity) }
            state.notice?.let { message -> item { Text(stringResource(message)) } }
            if (state.busy) item { CircularProgressIndicator() }
            if (!state.busy && state.entries.isEmpty()) item { Text(stringResource(R.string.vault_empty)) }
            if (state.notice == R.string.vault_list_failed) item {
                TextButton(onClick = workspace::refresh) { Text(stringResource(R.string.vault_access_retry)) }
            }
            items(state.entries, key = { it.id.toString() }) { document ->
                VaultDocumentRow(
                    document, enabled = !state.busy, onOpen = { workspace.preview.open(document) },
                    onActions = {
                        workspace.touch()
                        entry = document
                    }
                )
            }
        }
        Text(stringResource(R.string.vault_screenshot_notice))
        PrimaryButton(
            text = stringResource(R.string.vault_add),
            onClick = if (canImport) launchers.add else onOpenPro,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().padding(vertical = spacing.md)
        )
    }
    entry?.let { VaultDocumentActions(it, workspace, launchers, onDismiss = { entry = null }) }
    VaultIncomingDialog(sourceUri, !state.busy && canImport, workspace, launchers)
}

@Composable
private fun VaultSummary(entries: List<VaultEntry>, onSecurity: () -> Unit) {
    val context = LocalContext.current
    val spacing = PaperloomTheme.spacing
    val size = Formatter.formatFileSize(context, entries.sumOf { it.sizeBytes.coerceAtLeast(0) })
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Text(stringResource(R.string.vault_device_only), style = PaperloomTheme.typography.titleMedium)
            Text(pluralStringResource(R.plurals.vault_file_count, entries.size, entries.size))
            Text(stringResource(R.string.vault_stored, size))
            Text(stringResource(R.string.vault_auto_lock))
            TextButton(onClick = onSecurity) { Text(stringResource(R.string.vault_security_title)) }
        }
    }
}

@Composable
private fun VaultDocumentRow(
    document: VaultEntry,
    enabled: Boolean,
    onOpen: () -> Unit,
    onActions: () -> Unit
) {
    val spacing = PaperloomTheme.spacing
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(1f).heightIn(min = spacing.minTouchTarget)
                .debouncedClickable(enabled = enabled, onClick = onOpen).padding(vertical = spacing.md)
        ) {
            Text(document.displayName, style = PaperloomTheme.typography.titleMedium)
            if (document.sizeBytes >= 0) Text(Formatter.formatFileSize(context, document.sizeBytes))
        }
        TextButton(onClick = onActions, enabled = enabled) { Text(stringResource(R.string.vault_actions)) }
    }
    HorizontalDivider()
}

@Composable
private fun VaultDocumentActions(
    selected: VaultEntry,
    workspace: VaultWorkspaceViewModel,
    launchers: VaultLaunchers,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var confirmation by remember(selected.id) { mutableStateOf<VaultAction?>(null) }
    val action = confirmation
    if (action == null) {
        AlertDialog(
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
            onDismissRequest = onDismiss,
            title = { Text(selected.displayName) },
            text = {
                Column {
                    TextButton(onClick = {
                        workspace.touch()
                        confirmation = VaultAction.Export
                    }) {
                        Text(stringResource(R.string.vault_export))
                    }
                    TextButton(onClick = {
                        workspace.touch()
                        confirmation = VaultAction.Share
                    }) {
                        Text(stringResource(R.string.vault_share))
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } }
        )
    }
    if (action != null) {
        val label = if (action == VaultAction.Export) R.string.vault_export else R.string.vault_share
        val warning = if (action == VaultAction.Export) R.string.vault_export_warning else R.string.vault_share_warning
        AlertDialog(
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
            onDismissRequest = onDismiss,
            title = { Text(stringResource(label)) },
            text = { Text(stringResource(warning)) },
            confirmButton = {
                TextButton(onClick = {
                    onDismiss()
                    if (action == VaultAction.Export) launchers.export(selected)
                    else workspace.share(selected) { uri ->
                        sharePdf(context, uri, onNoApp = { workspace.notice(R.string.vault_share_failed) })
                    }
                }) { Text(stringResource(label)) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun VaultIncomingDialog(
    sourceUri: String?,
    ready: Boolean,
    workspace: VaultWorkspaceViewModel,
    launchers: VaultLaunchers
) {
    var incoming by remember { mutableStateOf<PdfDocumentRef?>(null) }
    LaunchedEffect(sourceUri, ready) {
        if (ready && incoming == null) incoming = workspace.takeIncoming(sourceUri)
    }
    incoming?.let { source ->
        AlertDialog(
            properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
            onDismissRequest = { incoming = null },
            title = { Text(stringResource(R.string.vault_add)) },
            text = {
                Column {
                    Text(stringResource(R.string.vault_import_choice))
                    TextButton(onClick = {
                        incoming = null
                        launchers.move(source)
                    }) {
                        Text(stringResource(R.string.vault_move_in))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    incoming = null
                    workspace.importFiles(listOf(source))
                }) {
                    Text(stringResource(R.string.vault_copy_in))
                }
            },
            dismissButton = {
                TextButton(onClick = { incoming = null }) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun VaultPreviewContent(preview: VaultPreview, onPage: (Int) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Column(modifier.fillMaxSize().padding(spacing.md)) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val image = preview.bitmap
            val error = preview.error
            when {
                error != null -> Text(stringResource(error))
                image != null -> Image(
                    image.asImageBitmap(),
                    contentDescription = stringResource(R.string.vault_preview_page, preview.page + 1, preview.pages),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
                else -> CircularProgressIndicator()
            }
        }
        if (preview.pages > 0) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { onPage(-1) }, enabled = preview.page > 0) {
                    Text(stringResource(R.string.vault_preview_previous))
                }
                Text(stringResource(R.string.vault_preview_page, preview.page + 1, preview.pages))
                TextButton(onClick = { onPage(1) }, enabled = preview.page + 1 < preview.pages) {
                    Text(stringResource(R.string.vault_preview_next))
                }
            }
        }
    }
}

private enum class VaultAction { Export, Share }
