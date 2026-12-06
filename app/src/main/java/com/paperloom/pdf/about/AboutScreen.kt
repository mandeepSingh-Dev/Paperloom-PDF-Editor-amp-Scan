/**
 * About screen content (:app). Shows the installed build, license rows, and Paperloom's offline documents.
 */
package com.paperloom.pdf.about

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.oss.licenses.v2.OssLicensesMenuActivity
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppTextButton
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.component.StartupMark
import com.paperloom.pdf.core.ui.motion.AnimatedMeshGradient
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.theme.PaperloomTheme

/**
 * Hosts About beneath the existing navigation header.
 *
 * @param modifier positions the content within the destination.
 * @param viewModel loads bundled documents and handles activity launches.
 */
@Composable
internal fun AboutScreen(modifier: Modifier = Modifier, viewModel: AboutViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    CollectEffects(viewModel.effects) { effect ->
        try {
            val intent = when (effect) {
                is AboutEffect.Browser -> Intent(Intent.ACTION_VIEW, context.getString(effect.urlRes).toUri())
                AboutEffect.AllLicenses -> {
                    OssLicensesMenuActivity.setActivityTitle(context.getString(R.string.about_open_source))
                    Intent(context, OssLicensesMenuActivity::class.java)
                }
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            viewModel.onEvent(AboutEvent.Unavailable)
        } catch (_: SecurityException) {
            viewModel.onEvent(AboutEvent.Unavailable)
        }
    }
    AboutContent(viewModel::onEvent, modifier)
    AboutReader(state, viewModel::onEvent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutContent(onEvent: (AboutEvent) -> Unit, modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    Column(
        modifier = modifier.fillMaxSize().background(PaperloomTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.sm),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        AboutVersionCard()
        SettingsGroup(title = stringResource(R.string.about_open_source)) {
            AboutLicenseRows(onEvent)
        }
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            AppTextButton(
                text = stringResource(R.string.about_privacy),
                onClick = { onEvent(AboutEvent.Read(AboutDocument.Privacy)) }
            )
            AppTextButton(
                text = stringResource(R.string.about_terms),
                onClick = { onEvent(AboutEvent.Read(AboutDocument.Terms)) }
            )
        }
    }
}

@Composable
private fun AboutVersionCard(modifier: Modifier = Modifier) {
    val spacing = PaperloomTheme.spacing
    val ink = PaperloomTheme.colors.onGradient
    AnimatedMeshGradient(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(PaperloomTheme.radii.tile)),
        colors = PaperloomTheme.gradients.startupMesh
    ) {
        Row(
            modifier = Modifier.padding(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
        ) {
            StartupMark(Modifier.size(PaperloomTheme.sizes.buttonHeight))
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xxs)) {
                Text(
                    text = stringResource(R.string.first_run_brand),
                    color = ink,
                    style = PaperloomTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    color = ink,
                    style = PaperloomTheme.typography.bodyMedium
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun AboutPreview() {
    PaperloomTheme(reduceMotion = true) { AboutContent({}) }
}
