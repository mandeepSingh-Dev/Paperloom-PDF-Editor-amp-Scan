/** Versioned release notes shown once automatically and available from Settings. */
package com.paperloom.pdf.engagement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.R
import com.paperloom.pdf.batch.BatchScaffold
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.ui.component.AppBottomSheet
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** Opens release notes manually from Settings. */
@Serializable
internal data object WhatsNewRoute

/** Determines whether the current release has been seen on this existing installation. */
@HiltViewModel
internal class WhatsNewViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    /** Fresh installations save the first-run version when finishing onboarding. */
    val show = settings.settings.map {
        it.onboardingCompleted && it.whatsNewSeenVersion < BuildConfig.VERSION_CODE
    }.distinctUntilChanged()

    /** Persists acknowledgement before the next visit to Home. */
    fun acknowledge() {
        viewModelScope.launch {
            settings.update { current ->
                current.copy(whatsNewSeenVersion = maxOf(current.whatsNewSeenVersion, BuildConfig.VERSION_CODE))
            }
        }
    }
}

/** Shows the upgrade sheet only when Home is the foreground destination. */
@Composable
internal fun WhatsNewNotice(
    visibleOnHome: Boolean,
    onTryTranslate: () -> Unit,
    viewModel: WhatsNewViewModel = hiltViewModel()
) {
    if (!visibleOnHome) return
    val eligible by viewModel.show.collectAsStateWithLifecycle(initialValue = false)
    var closed by rememberSaveable { mutableStateOf(false) }
    if (eligible && !closed) {
        val dismiss = {
            closed = true
            viewModel.acknowledge()
        }
        AppBottomSheet(onDismissRequest = dismiss, title = stringResource(R.string.batch_e_whats_new)) {
            Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
                ReleaseNotes()
                PrimaryButton(
                    stringResource(R.string.batch_e_try_translate),
                    {
                        dismiss()
                        onTryTranslate()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryButton(stringResource(R.string.batch_e_got_it), dismiss, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Release notes reopened from Settings. */
@Composable
internal fun WhatsNewScreen(onBack: () -> Unit, onTryTranslate: () -> Unit, modifier: Modifier = Modifier) {
    BatchScaffold(R.string.batch_e_whats_new, onBack, modifier) {
        ReleaseNotes()
        PrimaryButton(
            stringResource(R.string.batch_e_try_translate), onTryTranslate, modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ReleaseNotes() {
    Text(
        stringResource(R.string.batch_e_version, BuildConfig.VERSION_NAME),
        style = PaperloomTheme.typography.labelLarge
    )
    for ((title, body) in RELEASE_NOTES) {
        Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.xs)) {
            Text(stringResource(title), style = PaperloomTheme.typography.titleMedium)
            Text(stringResource(body))
        }
    }
}

private val RELEASE_NOTES = listOf(
    R.string.batch_e_news_translate to R.string.batch_e_news_translate_body,
    R.string.batch_e_news_compress to R.string.batch_e_news_compress_body,
    R.string.batch_e_news_vault to R.string.batch_e_news_vault_body
)
