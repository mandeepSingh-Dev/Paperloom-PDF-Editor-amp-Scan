/** Local certificate import, validation and signing preferences. */
package com.paperloom.pdf.batch

import android.content.ActivityNotFoundException
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.R
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.tool.SigningIdentity
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton

/** Opens a provider-backed certificate and lets the owner choose a valid signing identity. */
@Composable
internal fun DigitalSignatureScreen(
    onBack: () -> Unit,
    onStart: (ToolOptions.DigitalSignature) -> Unit,
    modifier: Modifier = Modifier,
    model: BatchCViewModel = hiltViewModel()
) {
    var alias by remember { mutableStateOf<String?>(null) }
    var tried by remember { mutableStateOf(false) }
    var pickerError by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    val loaded by model.identities.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { chosen ->
        if (chosen != null) {
            model.chooseCertificate(chosen.toString())
            alias = null
            tried = false
            pickerError = false
        }
    }
    val identities = (loaded as? AppResult.Success)?.value.orEmpty()
    val selected = identities.firstOrNull { it.alias == alias } ?: identities.firstOrNull()
    BatchScaffold(R.string.batch_c_sign, onBack, modifier) {
        SecondaryButton(stringResource(R.string.batch_c_import), {
            try {
                picker.launch(arrayOf("*/*"))
            } catch (_: ActivityNotFoundException) {
                pickerError = true
            }
        })
        if (pickerError) Text(stringResource(R.string.batch_c_picker_error))
        val source = model.certificateUri
        if (source != null) {
            BatchCPassword(R.string.batch_c_cert_password, model.certificatePassword, {
                model.editCertificatePassword(it)
                tried = false
                alias = null
            })
            SecondaryButton(
                stringResource(R.string.batch_c_check_cert),
                {
                    tried = true
                    model.readCertificate()
                },
                enabled = !tried || loaded != null
            )
        }
        if (tried && loaded == null) Text(stringResource(R.string.batch_c_checking_cert))
        val failure = loaded as? AppResult.Failure
        if (failure != null) {
            BatchBError(failure.error)
            Text(stringResource(R.string.batch_c_cert_requirements))
        }
        CertificateChoices(identities, selected) { alias = it }
        BatchCCheck(R.string.batch_c_visible_sign, visible) { visible = it }
        BatchCField(R.string.batch_c_reason, reason, { reason = it.take(MAX_DETAILS) })
        BatchCField(R.string.batch_c_location, location, { location = it.take(MAX_DETAILS) })
        Text(stringResource(R.string.batch_c_signature_warning))
        PrimaryButton(
            stringResource(R.string.batch_c_sign_copy),
            {
                if (source != null && selected != null) onStart(ToolOptions.DigitalSignature(
                    model.stage(source), model.stage(model.certificatePassword), model.stage(selected.alias),
                    model.stage(reason), model.stage(location), visible
                ))
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = source != null && selected != null
        )
    }
}

@Composable
private fun CertificateChoices(
    identities: List<SigningIdentity>,
    selected: SigningIdentity?,
    select: (String) -> Unit
) {
    for (identity in identities) {
        FilterChip(
            selected = identity == selected,
            onClick = { select(identity.alias) },
            label = { Text(identity.subject) }
        )
    }
    if (selected != null) {
        Text(stringResource(R.string.batch_c_cert_issuer, selected.issuer))
        Text(stringResource(R.string.batch_c_cert_expires, DateFormat.format("yyyy-MM-dd", selected.expiresAtMillis)))
    }
}

/** Masks a password and keeps platform suggestions disabled. */
@Composable
internal fun BatchCPassword(label: Int, value: String, change: (String) -> Unit, isError: Boolean = false) {
    OutlinedTextField(
        value = value, onValueChange = change, singleLine = true, isError = isError,
        label = { Text(stringResource(label)) },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}

private const val MAX_DETAILS = 160
