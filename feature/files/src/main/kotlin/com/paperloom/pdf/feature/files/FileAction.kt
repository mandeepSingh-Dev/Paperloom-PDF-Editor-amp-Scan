/**
 * The actions of the file actions sheet (`feature:files`, P5.2, canvas `Files` actions sheet).
 *
 * `FileActionsSheet` renders them; `FilesViewModel` decides what each one does. Share, Favourite,
 * Rename, Delete and Print work now; the tool rows say "coming soon" until their tools exist
 * (Phases 8–12, 17).
 */
package com.paperloom.pdf.feature.files

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/**
 * One action.
 *
 * @property label row or tile label.
 * @property icon its icon.
 * @property pro true shows the soft PRO tag (the action will need Pro).
 */
enum class FileAction(@StringRes val label: Int, @DrawableRes val icon: Int, val pro: Boolean = false) {
    // Quick row (tiles). Favourite's label and icon change with the state; see FileActionsSheet.
    Share(R.string.files_action_share, R.drawable.ic_share),
    Favourite(R.string.files_action_favourite, R.drawable.ic_star),
    Rename(R.string.files_action_rename, R.drawable.ic_rename),
    Delete(R.string.files_action_delete, R.drawable.ic_delete),

    // Rows, in canvas order; Print isn't on the canvas but the plan asks for it (P5.2).
    Annotate(R.string.files_action_annotate, R.drawable.ic_annotate),
    FillSign(R.string.files_action_fill_sign, R.drawable.ic_sign),
    Organize(R.string.files_action_organize, R.drawable.ic_organize),
    Protect(R.string.files_action_protect, R.drawable.ic_lock),
    Compress(R.string.files_action_compress, R.drawable.ic_compress),
    Print(R.string.files_action_print, R.drawable.ic_print),
    Vault(R.string.files_action_vault, R.drawable.ic_vault, pro = true),
    Info(R.string.files_action_info, R.drawable.ic_info);

    /** Groups used by the sheet layout. */
    companion object {
        /** The four pastel tiles at the top. */
        val quick: List<FileAction> = listOf(Share, Favourite, Rename, Delete)

        /** The rows under the tiles. */
        val rows: List<FileAction> = listOf(Annotate, FillSign, Organize, Protect, Compress, Print, Vault, Info)
    }
}
