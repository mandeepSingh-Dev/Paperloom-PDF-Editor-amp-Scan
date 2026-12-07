/**
 * Protected vault credential screens based on the SetPin Canvas.
 */
package com.paperloom.pdf.vault

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.component.PrimaryButton
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.component.SkeletonLoader
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import kotlinx.coroutines.delay

/** Opens vault access with an optional shared-storage PDF to import after authentication. */
@kotlinx.serialization.Serializable
internal data class VaultAccessRoute(val sourceUri: String? = null) {
    override fun toString(): String = "VaultAccessRoute(<redacted>)"
}

/**
 * Presents setup, unlock and recovery using the private in-memory ViewModel.
 *
 * @param onBack leaves the locked vault route.
 * @param viewModel holds the keypad and authentication state.
 */
@Composable
internal fun VaultAccessScreen(
    sourceUri: String?,
    canImport: Boolean,
    onOpenPro: () -> Unit,
    onBack: () -> Unit,
    viewModel: VaultAccessViewModel = hiltViewModel(),
    workspace: VaultWorkspaceViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context.findActivity()
    val canPrompt = remember(context) { context.canPromptForVaultBiometrics() }
    val workspaceState by workspace.state.collectAsStateWithLifecycle()
    val preview by workspace.preview.state.collectAsStateWithLifecycle()
    val launchers = rememberVaultLaunchers(workspace)
    val unlocked = state.stage == VaultStage.Unlocked
    var security by remember { mutableStateOf(false) }
    val lock = {
        viewModel.lock()
        workspace.clear()
        security = false
    }
    val exit: () -> Unit = {
        when {
            preview != null -> workspace.preview.closePreview()
            unlocked && security -> security = false
            else -> {
                lock()
                onBack()
            }
        }
    }
    SecureVaultWindow(
        activity,
        onStop = { if (!workspace.hasSystemRequest() || workspace.expired()) lock() },
        onStart = { if (workspace.expired()) lock() }
    )
    BackHandler(onBack = exit)
    LaunchedEffect(unlocked) {
        if (unlocked) {
            workspace.activate()
            while (!workspace.expired()) delay(COUNTDOWN_TICK)
            lock()
        } else {
            workspace.clear()
        }
    }
    val waiting = state.status.retryAfterSeconds > 0 || state.status.recoveryRetryAfterSeconds > 0
    LaunchedEffect(waiting) {
        if (waiting) {
            while (true) {
                delay(COUNTDOWN_TICK)
                viewModel.onEvent(VaultAccessEvent.Tick)
            }
        }
    }
    state.biometric?.let { VaultBiometricPrompt(it, viewModel::onEvent) }
    Box(Modifier.fillMaxSize().pointerInput(workspace) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.any { it.pressed }) workspace.touch()
            }
        }
    }) {
        if (unlocked && !security) {
            VaultWorkspaceScreen(
                workspaceState, preview, workspace, launchers, sourceUri, canImport, onOpenPro,
                onBack = exit, onLock = lock, onSecurity = { security = true }
            )
        } else {
            VaultAccessContent(state, canPrompt, onEvent = { event ->
                if (event == VaultAccessEvent.Lock) lock() else viewModel.onEvent(event)
            }, onBack = exit)
        }
    }
}

/** Adds screenshot protection and locks when the app goes to the background. */
@Composable
private fun SecureVaultWindow(activity: Activity?, onStop: () -> Unit, onStart: () -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val currentOnStop by rememberUpdatedState(onStop)
    val currentOnStart by rememberUpdatedState(onStart)
    DisposableEffect(activity, lifecycle) {
        val window = activity?.window
        val secure = WindowManager.LayoutParams.FLAG_SECURE
        val originallySecure = window?.attributes?.flags?.and(secure) == secure
        if (!originallySecure) window?.addFlags(secure)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && activity?.isChangingConfigurations != true) currentOnStop()
            if (event == Lifecycle.Event.ON_START) currentOnStart()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (!originallySecure) window?.clearFlags(secure)
        }
    }
}

/** Reads the real [Activity] behind a Compose context wrapper if one exists. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Displays one credential screen within the Settings navigation chrome. */
@Composable
private fun VaultAccessContent(
    state: VaultAccessState,
    canPrompt: Boolean,
    onEvent: (VaultAccessEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spacing = PaperloomTheme.spacing
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = PaperloomTheme.colors.background,
        topBar = { AppTopBar(stringResource(R.string.settings_vault), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            Text(stringResource(state.stage.title()), style = PaperloomTheme.typography.headlineMedium)
            state.error?.let { Text(it.asString(), color = PaperloomTheme.colors.error) }
            when (state.stage) {
                VaultStage.Loading -> SkeletonLoader()
                VaultStage.Unavailable -> VaultPrimary(R.string.vault_access_retry, state, onEvent)
                VaultStage.RecoveryInput -> RecoveryEntry(state, onEvent)
                VaultStage.RecoveryDisplay -> RecoveryDisclosure(state, onEvent)
                VaultStage.OfferBiometric, VaultStage.Unlocked -> BiometricChoices(state, canPrompt, onEvent)
                else -> VaultPinScreen(state, canPrompt, onEvent)
            }
        }
    }
}

/** Renders the page title for each credential step. */
private fun VaultStage.title(): Int = when (this) {
    VaultStage.Loading -> R.string.vault_access_loading
    VaultStage.Unavailable -> R.string.vault_access_unavailable
    VaultStage.ChoosePin, VaultStage.RecoveryPin -> R.string.vault_pin_choose
    VaultStage.ConfirmPin, VaultStage.RecoveryConfirm -> R.string.vault_pin_confirm
    VaultStage.Unlock -> R.string.vault_access_unlock
    VaultStage.RecoveryInput -> R.string.vault_access_recover
    VaultStage.RecoveryDisplay -> R.string.vault_code_title
    VaultStage.OfferBiometric -> R.string.vault_bio_title
    VaultStage.Unlocked -> R.string.vault_security_title
}

/** Shows code entry and independent recovery cooldown feedback. */
@Composable
private fun RecoveryEntry(state: VaultAccessState, onEvent: (VaultAccessEvent) -> Unit) {
    Text(stringResource(R.string.vault_recovery_help))
    OutlinedTextField(
        value = state.recoveryInput,
        onValueChange = { onEvent(VaultAccessEvent.RecoveryText(it)) },
        label = { Text(stringResource(R.string.vault_code_title)) },
        enabled = !state.busy,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
    )
    VaultRetryWait(state.status.recoveryRetryAfterSeconds)
    VaultPrimary(R.string.vault_access_continue, state, onEvent, enabled = state.recoveryReady)
}

/** One-time code display. No clipboard access or saved state is used. */
@Composable
private fun RecoveryDisclosure(state: VaultAccessState, onEvent: (VaultAccessEvent) -> Unit) {
    val code = state.recoveryCode ?: return
    Text(stringResource(R.string.vault_code_store))
    Text(
        text = code.display,
        style = PaperloomTheme.typography.titleMedium,
        fontFamily = FontFamily.Monospace
    )
    Text(stringResource(R.string.vault_code_loss))
    VaultPrimary(R.string.vault_code_saved, state, onEvent)
}

/** Shows the optional strong biometric enrollment and available session actions. */
@Composable
private fun BiometricChoices(state: VaultAccessState, canPrompt: Boolean, onEvent: (VaultAccessEvent) -> Unit) {
    val offer = state.stage == VaultStage.OfferBiometric
    if (offer) Text(stringResource(R.string.vault_bio_explanation))
    if (state.managesCredentials && canPrompt) {
        PrimaryButton(
            text = stringResource(
                if (state.status.biometricEnabled) R.string.vault_bio_enable_again else R.string.vault_bio_enable
            ),
            onClick = { onEvent(VaultAccessEvent.BeginBiometric(enroll = true)) },
            enabled = !state.busy && state.biometric == null,
            loading = state.busy,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (offer) {
        SecondaryButton(
            text = stringResource(R.string.vault_bio_pin_only),
            onClick = { onEvent(VaultAccessEvent.UsePinOnly) },
            enabled = !state.busy && state.biometric == null,
            modifier = Modifier.fillMaxWidth()
        )
    } else {
        Text(stringResource(R.string.vault_security_help))
        if (state.managesCredentials) SecondaryButton(
            text = stringResource(R.string.vault_code_replace),
            onClick = { onEvent(VaultAccessEvent.ReplaceCode) },
            enabled = !state.busy && state.biometric == null,
            modifier = Modifier.fillMaxWidth()
        )
        SecondaryButton(
            text = stringResource(R.string.vault_access_lock),
            onClick = { onEvent(VaultAccessEvent.Lock) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** A localized, non-secret retry counter shared by PIN and recovery screens. */
@Composable
internal fun VaultRetryWait(seconds: Long) {
    if (seconds > 0) Text(pluralStringResource(R.plurals.vault_wait_seconds, seconds.toInt(), seconds))
}

/** Consistent full-width confirmation button for a credential step. */
@Composable
internal fun VaultPrimary(
    label: Int,
    state: VaultAccessState,
    onEvent: (VaultAccessEvent) -> Unit,
    enabled: Boolean = true
) {
    PrimaryButton(
        text = stringResource(label),
        onClick = { onEvent(VaultAccessEvent.Continue) },
        enabled = enabled && !state.busy && state.biometric == null,
        loading = state.busy,
        modifier = Modifier.fillMaxWidth()
    )
}

@PreviewLightDark
@Composable
private fun VaultPinPreview() {
    PaperloomTheme {
        VaultAccessContent(VaultAccessState(stage = VaultStage.ChoosePin), canPrompt = true, onEvent = {}, onBack = {})
    }
}

private const val COUNTDOWN_TICK = 1000L
