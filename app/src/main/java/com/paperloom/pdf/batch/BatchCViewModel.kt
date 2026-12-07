/** App state and private input staging for the Phase 18 Pro tools. */
package com.paperloom.pdf.batch

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.pdf.PdfRepository
import com.paperloom.pdf.core.domain.tool.SigningCertificates
import com.paperloom.pdf.core.domain.tool.SigningIdentity
import com.paperloom.pdf.core.domain.tool.ToolSecretStore
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Resolves source facts and stages secrets without serializing them into jobs. */
@HiltViewModel
internal class BatchCViewModel @Inject constructor(
    private val pdf: PdfRepository,
    private val files: FileRepository,
    private val certificates: SigningCertificates,
    private val secrets: ToolSecretStore
) : ViewModel() {
    private val mutable = MutableStateFlow<AppResult<List<SigningIdentity>>?>(null)
    /** Certificate identities or a catalogued error. */
    val identities = mutable.asStateFlow()
    private var inspection: Job? = null

    /** Certificate source retained in the active view model only. */
    var certificateUri by mutableStateOf<String?>(null)
        private set

    /** Password held only while this configuration remains active. */
    var certificatePassword by mutableStateOf("")
        private set

    /** Takes the certificate from the Android document picker. */
    fun chooseCertificate(uri: String) {
        clearCertificate()
        certificateUri = uri
        certificatePassword = ""
    }

    /** Clears verified identities as soon as their password changes. */
    fun editCertificatePassword(password: String) {
        clearCertificate()
        certificatePassword = password
    }

    /** Reads the picked certificate with its password. */
    fun readCertificate() {
        val uri = certificateUri ?: return
        val password = certificatePassword
        clearCertificate()
        inspection = viewModelScope.launch {
            mutable.value = certificates.inspect(uri, password)
        }
    }

    /** Drops the previously validated identity when the file or password changes. */
    private fun clearCertificate() {
        inspection?.cancel()
        mutable.value = null
    }

    /** Holds a value in memory and returns the worker's opaque handle. */
    fun stage(value: String): String = secrets.put(value)

    /** Reads the requested PDF's page count. */
    suspend fun inspect(ref: PdfDocumentRef) = pdf.inspect(ref)

    /** Reads the provider's display name for the PDF. */
    suspend fun describe(ref: PdfDocumentRef) = files.describe(ref)
}
