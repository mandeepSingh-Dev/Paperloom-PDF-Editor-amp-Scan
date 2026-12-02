/**
 * Validates and normalises PDF file names typed by the user (`core:common`, P4.4).
 *
 * Used by the file layer when saving (P4.4, P7.7) and by Rename (P5.3), so both reject the same
 * names with the same error. Pure Kotlin.
 */
package com.paperloom.pdf.core.common.file

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult

/** Checks names against the rules every Android storage provider accepts. */
object FileNameValidator {

    /** The extension every saved document gets. */
    const val PDF_EXTENSION = ".pdf"

    /**
     * Most Android file systems (ext4, f2fs, FAT long names) cap a single name at 255 bytes, so the
     * limit is counted in UTF-8 bytes, not characters: a Hindi name hits it much sooner.
     */
    private const val MAX_NAME_BYTES = 255

    // Characters FAT/exFAT SD cards and most providers reject, plus control characters.
    private val illegalCharacters = Regex("""[\\/:*?"<>|\u0000-\u001F\u007F]""")

    /**
     * Trims [raw], appends `.pdf` when missing and checks the result.
     *
     * @param raw the name as typed, with or without extension.
     * @return the normalised name, or E06 `NameInvalid` when it is blank, only dots, contains an
     *   illegal character or is too long.
     */
    fun normalizePdfName(raw: String): AppResult<String> {
        val trimmed = raw.trim()
        val withExtension = if (trimmed.endsWith(PDF_EXTENSION, ignoreCase = true)) {
            trimmed
        } else {
            trimmed + PDF_EXTENSION
        }
        val baseName = withExtension.dropLast(PDF_EXTENSION.length)
        val invalid = baseName.isBlank() ||
            baseName.all { it == '.' } ||
            illegalCharacters.containsMatchIn(withExtension) ||
            withExtension.toByteArray(Charsets.UTF_8).size > MAX_NAME_BYTES
        return if (invalid) AppResult.Failure(AppError.NameInvalid()) else AppResult.Success(withExtension)
    }
}
