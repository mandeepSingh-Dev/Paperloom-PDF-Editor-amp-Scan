/**
 * Settings tab (:app). Assembles the canvas groups with the shared title, settings rows and dialogs.
 */
package com.paperloom.pdf.settings

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.R
import com.paperloom.pdf.applock.LocalAppLock
import com.paperloom.pdf.firebase.UpdateNotificationsSwitch
import com.paperloom.pdf.language.AppLanguages
import com.paperloom.pdf.language.label
import com.paperloom.pdf.core.model.settings.AppSettings
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.model.settings.SaveLocation
import com.paperloom.pdf.core.model.settings.ThemeMode
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.component.ScreenTitleBar
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.component.SettingsRow
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.motion.PaperloomCrossfade
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.ToolCategory
import com.paperloom.pdf.core.ui.R as UiR

/** Routes from Settings to the completed language, recovery and help pages. */
internal class SettingsDestinations(
    val language: () -> Unit,
    val trash: () -> Unit,
    val help: () -> Unit,
    val feedback: () -> Unit,
    val whatsNew: () -> Unit
)

/**
 * Settings tab entry point.
 *
 * @param onAbout opens the About destination.
 * @param onOpenAppLock opens the App lock preferences.
 * @param onOpenPro opens the paywall.
 * @param isPro whether to show active membership.
 * @param modifier positions the screen above the bottom navigation.
 * @param viewModel preferences and preview cache state.
 * @param onAdPrivacy opens the privacy options form when required.
 * @param extra optional build-specific rows, including the debug gallery.
 */
@Composable
internal fun SettingsScreen(
    onAbout: () -> Unit,
    onOpenPro: () -> Unit,
    onOpenVault: () -> Unit,
    isPro: Boolean,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
    onAdPrivacy: (() -> Unit)? = null,
    onOpenAppLock: (() -> Unit)? = null,
    destinations: SettingsDestinations? = null,
    extra: @Composable () -> Unit = {}
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onEvent(SettingsEvent.RefreshCache)
        onPauseOrDispose { }
    }
    val host = remember { SnackbarHostState() }
    val cleared = stringResource(R.string.settings_cache_cleared)
    CollectEffects(viewModel.effects) { host.showSnackbar(cleared) }
    Scaffold(
        modifier = modifier,
        containerColor = PaperloomTheme.colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { AppSnackbarHost(host) }
    ) { padding ->
        SettingsContent(
            state, viewModel::onEvent, onAbout, Modifier.padding(padding),
            onOpenPro = onOpenPro, isPro = isPro, onAdPrivacy = onAdPrivacy,
            onOpenAppLock = onOpenAppLock, destinations = destinations, extra = extra
        )
    }
    SettingsDialogs(
        state = state,
        onEvent = viewModel::onEvent,
        onOpenVault = {
            viewModel.onEvent(SettingsEvent.Dismiss)
            onOpenVault()
        }
    )
}

@Composable
private fun SettingsContent(
    state: SettingsState,
    onEvent: (SettingsEvent) -> Unit,
    onAbout: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPro: (() -> Unit)? = null,
    isPro: Boolean = false,
    onAdPrivacy: (() -> Unit)? = null,
    onOpenAppLock: (() -> Unit)? = null,
    destinations: SettingsDestinations? = null,
    extra: @Composable () -> Unit = {}
) {
    val spacing = PaperloomTheme.spacing
    Column(
        modifier.fillMaxSize().background(PaperloomTheme.colors.background).verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.md),
        verticalArrangement = Arrangement.spacedBy(spacing.md)
    ) {
        ScreenTitleBar(title = stringResource(R.string.nav_settings))
        PaperloomCrossfade(targetState = state.settings != null, label = "settingsLoading") { loaded ->
            if (!loaded) {
                SkeletonLoader()
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    val open: (SettingsPanel) -> Unit = { onEvent(SettingsEvent.Open(it)) }
                    SettingsProBanner(
                        enabled = !state.busy,
                        onClick = onOpenPro ?: { open(SettingsPanel.Pro) },
                        isPro = isPro
                    )
                    GeneralSettings(state.settings ?: AppSettings(), state.busy, open, destinations?.language)
                    PrivacySettings(
                        state, open, onAdPrivacy = onAdPrivacy,
                        onOpenAppLock = onOpenAppLock, onOpenTrash = destinations?.trash,
                        onShareUsage = { onEvent(SettingsEvent.ShareUsage(it)) },
                        onReceiveUpdates = { onEvent(SettingsEvent.ReceiveUpdates(it)) }
                    )
                    HelpSettings(state.busy, open, onAbout, destinations)
                    extra()
                }
            }
        }
    }
}

@Composable
private fun GeneralSettings(
    settings: AppSettings,
    busy: Boolean,
    open: (SettingsPanel) -> Unit,
    onOpenLanguage: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val gradients = PaperloomTheme.gradients
    SettingsGroup(modifier, title = stringResource(R.string.settings_general)) {
        SettingsRow(
            title = stringResource(R.string.settings_appearance),
            icon = painterResource(UiR.drawable.ic_visibility),
            iconGradient = gradients.brand,
            value = stringResource(settings.themeMode.labelRes),
            onClick = if (busy) null else ({ open(SettingsPanel.Appearance) }),
            showDivider = true
        )
        SettingsRow(
            title = stringResource(R.string.settings_language),
            icon = painterResource(UiR.drawable.ic_tool_translate),
            iconGradient = gradients.forCategory(ToolCategory.CreateConvert),
            value = stringResource(AppLanguages.selected(LocalContext.current).label),
            onClick = if (busy) null else (onOpenLanguage ?: { open(SettingsPanel.Language) }),
            showDivider = true
        )
        SettingsRow(
            title = stringResource(R.string.settings_save_location),
            icon = painterResource(UiR.drawable.ic_folder),
            iconGradient = gradients.folder,
            value = stringResource(settings.saveLocation.labelRes),
            onClick = if (busy) null else ({ open(SettingsPanel.SaveLocation) })
        )
    }
}

@Composable
private fun PrivacySettings(
    state: SettingsState,
    open: (SettingsPanel) -> Unit,
    modifier: Modifier = Modifier,
    onAdPrivacy: (() -> Unit)? = null,
    onOpenAppLock: (() -> Unit)? = null,
    onOpenTrash: (() -> Unit)? = null,
    onShareUsage: (Boolean) -> Unit,
    onReceiveUpdates: (Boolean) -> Unit
) {
    val gradients = PaperloomTheme.gradients
    val context = LocalContext.current
    val locked = LocalAppLock.current?.state?.policy?.enabled == true
    SettingsGroup(modifier, title = stringResource(R.string.settings_privacy)) {
        if (BuildConfig.FIREBASE_SERVICES_ENABLED) {
            UpdateNotificationsSwitch(
                checked = state.settings?.receivePaperloomUpdates == true,
                enabled = !state.busy,
                onCheckedChange = onReceiveUpdates
            )
        }
        if (BuildConfig.ANALYTICS_ENABLED) {
            AppSwitch(
                checked = state.settings?.shareUsageData == true,
                onCheckedChange = onShareUsage,
                label = stringResource(R.string.settings_share_usage),
                description = stringResource(R.string.settings_share_usage_description),
                enabled = !state.busy
            )
        }
        SettingsRow(
            title = stringResource(R.string.settings_app_lock),
            icon = painterResource(UiR.drawable.ic_tool_protect),
            iconGradient = gradients.success,
            value = stringResource(if (locked) R.string.app_lock_on else R.string.settings_off),
            onClick = if (state.busy) null else (onOpenAppLock ?: { open(SettingsPanel.AppLock) }),
            showDivider = true
        )
        SettingsRow(
            title = stringResource(R.string.settings_vault),
            icon = painterResource(UiR.drawable.ic_tool_digital_id),
            iconGradient = gradients.neutral,
            onClick = if (state.busy) null else ({ open(SettingsPanel.Vault) }),
            showDivider = true
        )
        if (onOpenTrash != null) {
            SettingsRow(
                title = stringResource(R.string.batch_d_trash),
                icon = painterResource(UiR.drawable.ic_tool_clean),
                iconGradient = gradients.neutral,
                onClick = if (state.busy) null else onOpenTrash,
                showDivider = true
            )
        }
        SettingsRow(
            title = stringResource(R.string.settings_clear_cache),
            icon = painterResource(UiR.drawable.ic_tool_clean),
            iconGradient = gradients.accent,
            value = state.cacheBytes?.let { Formatter.formatShortFileSize(context, it) },
            onClick = if (state.busy) null else ({ open(SettingsPanel.Cache) }),
            showDivider = onAdPrivacy != null
        )
        if (onAdPrivacy != null) {
            SettingsRow(
                title = stringResource(R.string.ad_privacy_options),
                icon = painterResource(UiR.drawable.ic_tool_digital_id),
                iconGradient = gradients.neutral,
                onClick = if (state.busy) null else onAdPrivacy
            )
        }
    }
}

@Composable
private fun HelpSettings(
    busy: Boolean,
    open: (SettingsPanel) -> Unit,
    onAbout: () -> Unit,
    destinations: SettingsDestinations?,
    modifier: Modifier = Modifier
) {
    val gradients = PaperloomTheme.gradients
    SettingsGroup(modifier, title = stringResource(R.string.settings_help)) {
        SettingsRow(
            title = stringResource(R.string.settings_faq),
            icon = painterResource(UiR.drawable.ic_tool_info),
            iconGradient = gradients.forCategory(ToolCategory.MergeSplit),
            onClick = if (busy) null else (destinations?.help ?: { open(SettingsPanel.Help) }),
            showDivider = true
        )
        if (destinations != null) {
            SettingsRow(
                title = stringResource(R.string.batch_e_whats_new),
                icon = painterResource(UiR.drawable.ic_tool_info),
                iconGradient = gradients.neutral,
                onClick = if (busy) null else destinations.whatsNew,
                showDivider = true
            )
            SettingsRow(
                title = stringResource(R.string.batch_d_feedback),
                icon = painterResource(UiR.drawable.ic_description),
                iconGradient = gradients.neutral,
                onClick = if (busy) null else destinations.feedback,
                showDivider = true
            )
        }
        SettingsRow(
            title = stringResource(R.string.settings_about),
            icon = painterResource(UiR.drawable.ic_description),
            iconGradient = gradients.neutral,
            onClick = if (busy) null else onAbout
        )
    }
}

/** String resource for this appearance choice. */
internal val ThemeMode.labelRes: Int get() = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_system
    ThemeMode.LIGHT -> R.string.settings_light
    ThemeMode.DARK -> R.string.settings_dark
}

/** String resource for this save destination. */
internal val SaveLocation.labelRes: Int get() = when (this) {
    SaveLocation.DOWNLOADS -> R.string.settings_downloads
    SaveLocation.ASK -> R.string.settings_ask
}

@PreviewLightDark
@Composable
private fun SettingsPreview() {
    PaperloomTheme(reduceMotion = true) { SettingsContent(SettingsState(settings = AppSettings()), {}, {}) }
}

@PreviewLightDark
@Composable
private fun SettingsLoadingPreview() {
    PaperloomTheme(reduceMotion = true) { SettingsContent(SettingsState(), {}, {}) }
}
