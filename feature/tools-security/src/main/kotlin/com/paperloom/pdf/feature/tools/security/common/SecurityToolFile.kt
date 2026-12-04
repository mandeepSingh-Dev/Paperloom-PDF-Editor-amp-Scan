/**
 * The one input of a size & security tool (`feature:tools-security`, Phase 9).
 *
 * Compress, Protect and Unlock all start from one picked PDF and show it in the scaffold's file
 * card ("Report.pdf", "24 pages · 24.6 MB", "Locked · 1.9 MB"). [loadSecurityToolFile] reads name
 * and size through `FileRepository` (IO inside the repository, CLAUDE.md); each screen adds what
 * it needs on top (page count, lock state).
 */
package com.paperloom.pdf.feature.tools.security.common

import androidx.compose.runtime.Composable
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.text.UiText
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfThumbnailRequest
import com.paperloom.pdf.core.ui.component.SelectedFileInfo
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.feature.tools.security.R

/**
 * What a security tool knows about its input.
 *
 * @property ref the file. Never logged.
 * @property name display name with `.pdf`. User data: never logged.
 * @property sizeBytes size in bytes, or -1 when unknown.
 */
data class SecurityToolFile(val ref: PdfDocumentRef, val name: String, val sizeBytes: Long) {

    /** The size as text, or null when unknown. */
    val size: UiText? get() = if (sizeBytes >= 0) UiText.FileSize(sizeBytes) else null

    /** First-page image for the file card (not for locked files: they can't be rendered). */
    val thumbnail: PdfThumbnailRequest get() = PdfThumbnailRequest(ref)

    /** Hides the name and URI (ADR-007). */
    override fun toString(): String = "SecurityToolFile(size=$sizeBytes)"
}

/**
 * "first · second", or just the one that is there ("24 pages · 24.6 MB", "Locked · 1.9 MB").
 *
 * @return the joined line, or null when both are null.
 */
fun joinDetails(first: UiText?, second: UiText?): UiText? = when {
    first != null && second != null -> UiText.Resource(R.string.security_tool_two, listOf(first, second))
    else -> first ?: second
}

/**
 * The scaffold's file card for [file].
 *
 * @param details the muted line under the name.
 * @param value optional big value on the right (Compress: the size).
 * @param withThumbnail false for files that can't be rendered (locked).
 */
@Composable
fun SecurityToolFile.cardInfo(
    details: UiText?,
    value: UiText? = null,
    withThumbnail: Boolean = true
): SelectedFileInfo =
    SelectedFileInfo(
        name = name,
        details = details?.asString().orEmpty(),
        thumbnail = if (withThumbnail) thumbnail else null,
        value = value?.asString()
    )

/**
 * Reads name and size of [ref].
 *
 * @return the details, or E01 `FileNotFound` / E02 `PermissionLost`.
 */
suspend fun loadSecurityToolFile(files: FileRepository, ref: PdfDocumentRef): AppResult<SecurityToolFile> =
    files.describe(ref).flatMap { entry ->
        AppResult.Success(SecurityToolFile(ref, entry.displayName, entry.sizeBytes))
    }
