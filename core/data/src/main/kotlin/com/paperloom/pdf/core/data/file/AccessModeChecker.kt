/**
 * Decides which ADR-002 strategy is active (`core:data`, P4.4).
 *
 * `ContentFileRepository` asks on every call, because the user can toggle All files access in
 * system Settings while the app is running.
 */
package com.paperloom.pdf.core.data.file

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import com.paperloom.pdf.core.model.file.FileAccessMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Reads the current broad-storage permission state. */
internal class AccessModeChecker @Inject constructor(@ApplicationContext private val context: Context) {

    /**
     * [FileAccessMode.ALL_FILES] when the app may read every file in shared storage:
     * - Android 11+ (API 30): the user granted All files access (`MANAGE_EXTERNAL_STORAGE`).
     * - Android 9–10 (API 28–29): `READ_EXTERNAL_STORAGE` is granted. On API 29 this only reaches
     *   other apps' PDFs because the manifest sets `requestLegacyExternalStorage`.
     *
     * Otherwise [FileAccessMode.SCOPED].
     */
    fun current(): FileAccessMode {
        val broad = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
        return if (broad) FileAccessMode.ALL_FILES else FileAccessMode.SCOPED
    }
}
