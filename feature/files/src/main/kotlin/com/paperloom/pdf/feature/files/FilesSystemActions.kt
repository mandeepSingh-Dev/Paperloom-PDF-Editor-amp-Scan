/**
 * System calls behind the Files tab's effects (`feature:files`, P5.1–P5.3).
 *
 * `FilesScreen` turns `FilesEffect`s into these: the All files access settings page and storage
 * permissions (P5.1), the share sheet and the print framework (P5.2), the Undo snackbar and the
 * scoped-storage confirmation dialog (P5.3, BUILD_PLAN §9.2). Kept apart from the composables so
 * `FilesScreen.kt` stays small. No file work happens here: printing streams through the
 * repository via `FilesEffect.Print.write`.
 */
package com.paperloom.pdf.feature.files

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.print.PrintManager
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.annotation.RequiresApi
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.core.net.toUri
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.ui.system.PdfPrintAdapter
import com.paperloom.pdf.core.ui.text.asString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Constants shared by the Files screen and these helpers. */
internal object FilesSystemConstants {
    /** MIME type for the picker and the share intent. */
    const val PDF_MIME_TYPE = "application/pdf"

    /** Scheme of the per-app settings URI. */
    const val PACKAGE_SCHEME = "package"
}

/**
 * Opens this app's "All files access" page (Android 11+). Some OEM builds lack the per-app page;
 * fall back to the list of all apps with that access.
 *
 * @param context provides the app package and the default launcher.
 * @param launch starts the intent; first run supplies an activity-result launcher.
 * @throws ActivityNotFoundException if neither settings intent can be handled.
 */
@RequiresApi(Build.VERSION_CODES.R)
fun openAllFilesAccessSettings(context: Context, launch: (Intent) -> Unit = { context.startActivity(it) }) {
    val perApp = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.fromParts(FilesSystemConstants.PACKAGE_SCHEME, context.packageName, null)
    )
    try {
        launch(perApp)
    } catch (_: ActivityNotFoundException) {
        launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
    }
}

/**
 * @return READ on Android 9–10, plus WRITE on Android 9 (rename/delete need it there).
 */
fun legacyStoragePermissions(): Array<String> = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
} else {
    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
}

/**
 * Opens the system share sheet for one PDF. The read grant travels with the intent (and its
 * ClipData, which the chooser needs to pass it on).
 *
 * @param onNoApp shows a message when nothing can handle the share.
 */
internal fun sharePdf(context: Context, uri: String, onNoApp: (String) -> Unit) {
    val contentUri = uri.toUri()
    val send = Intent(Intent.ACTION_SEND).apply {
        type = FilesSystemConstants.PDF_MIME_TYPE
        putExtra(Intent.EXTRA_STREAM, contentUri)
        clipData = ClipData.newRawUri(null, contentUri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.files_share_title)))
    } catch (_: ActivityNotFoundException) {
        onNoApp(context.getString(R.string.files_share_none))
    }
}

/** Starts a print job for the PDF in [effect]. Needs an Activity context (Compose provides one). */
internal fun printPdf(context: Context, scope: CoroutineScope, effect: FilesEffect.Print) {
    val printManager = context.getSystemService(PrintManager::class.java) ?: return
    val adapter = PdfPrintAdapter(
        jobName = effect.jobName,
        scope = scope,
        write = effect.write,
        failureMessage = context.getString(R.string.files_print_failed)
    )
    printManager.print(effect.jobName, adapter, null)
}

/**
 * Launches the scoped-storage confirmation in [request] (an `IntentSender`, see `SystemConsent`).
 *
 * @param onUnavailable called when [request] isn't an `IntentSender`, so the ViewModel can treat
 *   it as declined.
 */
internal fun launchConsent(
    launcher: ActivityResultLauncher<IntentSenderRequest>,
    request: Any,
    onUnavailable: () -> Unit
) {
    val sender = request as? IntentSender
    if (sender != null) launcher.launch(IntentSenderRequest.Builder(sender).build()) else onUnavailable()
}

/**
 * Remembers which file the Undo snackbar on screen belongs to, so [hide] only dismisses that one
 * (a newer delete replaces the snackbar while the older one's window is still running).
 */
internal class UndoSnackbarSlot {
    private var ref: PdfDocumentRef? = null
    private var job: Job? = null

    /**
     * Replaces any Undo snackbar with "File deleted · Undo" for [effect]. It stays until the
     * ViewModel ends the 5 s window with `HideUndo`, or the action is tapped ([onUndo]).
     */
    fun show(
        scope: CoroutineScope,
        hostState: SnackbarHostState,
        context: Context,
        effect: FilesEffect.ShowUndo,
        onUndo: () -> Unit
    ) {
        job?.cancel()
        ref = effect.ref
        val message = effect.message.asString(context)
        val actionLabel = context.getString(R.string.files_undo)
        job = scope.launch {
            val result = hostState.showSnackbar(message, actionLabel, duration = SnackbarDuration.Indefinite)
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }

    /** Dismisses the snackbar if it still belongs to [ref] (cancelling `showSnackbar` dismisses it). */
    fun hide(ref: PdfDocumentRef) {
        if (this.ref == ref) {
            job?.cancel()
            this.ref = null
        }
    }
}

/** Shares multiple granted PDF [uris] in a single Android chooser. */
internal fun sharePdfs(context: Context, uris: List<String>, onNoApp: (String) -> Unit) {
    val streams = ArrayList(uris.map { it.toUri() })
    val first = streams.firstOrNull() ?: return
    val clips = ClipData.newRawUri(null, first)
    streams.drop(1).forEach { clips.addItem(ClipData.Item(it)) }
    val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = FilesSystemConstants.PDF_MIME_TYPE
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, streams)
        clipData = clips
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        context.startActivity(Intent.createChooser(send, context.getString(R.string.files_share_title)))
    } catch (_: ActivityNotFoundException) {
        onNoApp(context.getString(R.string.files_share_none))
    }
}
