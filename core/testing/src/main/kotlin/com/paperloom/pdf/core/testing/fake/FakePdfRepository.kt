/**
 * In-memory [PdfRepository] for ViewModel and use-case tests (`core:testing`, P4.1).
 *
 * Register what each document should return with [documents] (or [setDocument]); unknown
 * documents return E01 `FileNotFound`. Force any call to fail with [nextError]. Every call is
 * recorded in [inspectCalls] for assertions.
 */
package com.paperloom.pdf.core.testing.fake

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.model.pdf.PdfDocumentInfo
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.pdf.PdfPermissions

/** Fake PDF engine backed by a map. */
class FakePdfRepository : PdfRepository {

    /** One recorded [inspect] call. */
    data class InspectCall(val document: PdfDocumentRef, val password: String?)

    /** What [inspect] returns per document. */
    val documents: MutableMap<PdfDocumentRef, AppResult<PdfDocumentInfo>> = mutableMapOf()

    /** If set, the next call returns this error (once), whatever the document. */
    var nextError: AppError? = null

    private val calls = mutableListOf<InspectCall>()
    private val passwords = mutableMapOf<PdfDocumentRef, String?>()

    /** Every [inspect] call so far, oldest first. */
    val inspectCalls: List<InspectCall> get() = calls.toList()

    /**
     * Registers an openable document. If [password] is set, [inspect] returns E21 without a
     * password and E22 with a different one, like the real engine.
     */
    fun setDocument(document: PdfDocumentRef, info: PdfDocumentInfo = info(), password: String? = null) {
        passwords[document] = password
        documents[document] = AppResult.Success(info)
    }

    override suspend fun inspect(document: PdfDocumentRef, password: String?): AppResult<PdfDocumentInfo> {
        calls += InspectCall(document, password)
        nextError?.let {
            nextError = null
            return AppResult.Failure(it)
        }
        val required = passwords[document]
        return when {
            required != null && password.isNullOrEmpty() -> AppResult.Failure(AppError.PasswordRequired())
            required != null && password != required -> AppResult.Failure(AppError.WrongPassword())
            else -> documents[document] ?: AppResult.Failure(AppError.FileNotFound())
        }
    }

    /** Builders for test data. */
    companion object {
        /** A plain, unencrypted document summary. */
        fun info(
            pageCount: Int = 1,
            isEncrypted: Boolean = false,
            needsPassword: Boolean = false,
            permissions: PdfPermissions = PdfPermissions.All,
            hasXfa: Boolean = false,
            isSigned: Boolean = false
        ) = PdfDocumentInfo(pageCount, isEncrypted, needsPassword, permissions, hasXfa, isSigned)
    }
}
