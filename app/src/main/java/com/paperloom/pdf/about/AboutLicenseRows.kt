/**
 * About license rows (:app). Presents the canvas libraries and the full build-generated dependency notices.
 */
package com.paperloom.pdf.about

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.SettingsRow

private enum class ExternalLicense(val title: Int, val caption: Int, val url: Int) {
    MlKit(R.string.about_ml_kit, R.string.about_ml_kit_terms, R.string.about_ml_kit_url),
    AndroidX(R.string.about_androidx, R.string.about_apache, R.string.about_androidx_url),
    Coil(R.string.about_coil, R.string.about_apache, R.string.about_coil_url),
    BouncyCastle(R.string.about_bouncy_castle, R.string.about_bc_license, R.string.about_bouncy_castle_url),
    Coroutines(R.string.about_coroutines, R.string.about_apache, R.string.about_coroutines_url),
    Hilt(R.string.about_hilt, R.string.about_apache, R.string.about_hilt_url)
}

/**
 * Library shortcuts and entry to the complete OSS list.
 *
 * @param onEvent opens the selected notice.
 * @param modifier applied to the group rows.
 */
@Composable
internal fun AboutLicenseRows(onEvent: (AboutEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        LicenseRow(R.string.about_pdfbox, R.string.about_apache) {
            onEvent(AboutEvent.Read(AboutDocument.PdfBox))
        }
        ExternalLicense.entries.forEach { license ->
            LicenseRow(license.title, license.caption) { onEvent(AboutEvent.Visit(license.url)) }
        }
        SettingsRow(
            title = stringResource(R.string.about_all_licenses),
            onClick = { onEvent(AboutEvent.AllLicenses) }
        )
    }
}

@Composable
private fun LicenseRow(title: Int, caption: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    SettingsRow(
        title = stringResource(title),
        subtitle = stringResource(caption),
        modifier = modifier,
        onClick = onClick,
        showDivider = true
    )
}
