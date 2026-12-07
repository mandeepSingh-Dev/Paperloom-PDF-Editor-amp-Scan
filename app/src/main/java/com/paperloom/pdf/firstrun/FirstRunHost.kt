/**
 * Startup host (:app). Bridges the first-run ViewModel to Android system permissions and the main navigation shell.
 */
package com.paperloom.pdf.firstrun

import android.content.ActivityNotFoundException
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.Window
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.paperloom.pdf.R
import com.paperloom.pdf.core.ui.component.AppSnackbarHost
import com.paperloom.pdf.core.ui.error.UiMessage
import com.paperloom.pdf.core.ui.state.CollectEffects
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.feature.files.legacyStoragePermissions
import com.paperloom.pdf.feature.files.openAllFilesAccessSettings

/**
 * Displays the startup screens until the main navigation shell can handle normal and external launches.
 *
 * @param window activity window whose system bar icons need to contrast with the startup background.
 * @param appearanceReady whether the saved appearance has been read.
 * @param modifier applied to the startup surface.
 * @param viewModel activity-scoped first-run state.
 * @param content main navigation shell, composed once startup is complete.
 */
@Composable
internal fun FirstRunHost(
    window: Window,
    appearanceReady: Boolean,
    modifier: Modifier = Modifier,
    viewModel: FirstRunViewModel = hiltViewModel(),
    content: @Composable () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The first-run and appearance flows can deliver in either order on a cold start.
    val target = if (appearanceReady) state.page else FirstRunPage.Splash
    val appSurface = target == FirstRunPage.FilesAccess || target == FirstRunPage.Main
    val backdrop = if (appSurface) PaperloomTheme.colors.background else colorResource(R.color.startup_background)
    val lightBars = appSurface && !PaperloomTheme.colors.isDark
    LaunchedEffect(window, backdrop, lightBars) {
        window.setBackgroundDrawable(ColorDrawable(backdrop.toArgb()))
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = lightBars
            isAppearanceLightNavigationBars = lightBars
        }
    }
    FilesAccessEffects(viewModel)
    val canGoBack = target == FirstRunPage.Scan || target == FirstRunPage.Tools || target == FirstRunPage.FilesAccess
    BackHandler(enabled = canGoBack) { viewModel.onEvent(FirstRunEvent.Back) }

    val motion = PaperloomTheme.motion
    Box(modifier.fillMaxSize().background(backdrop)) {
        Crossfade(
            targetState = target,
            modifier = Modifier.fillMaxSize(),
            animationSpec = motion.standard(motion.mediumMillis),
            label = "firstRun"
        ) { page ->
            // Disable the outgoing screen immediately, even while its visual transition is running.
            val busy = state.busy || page != target
            when (page) {
                FirstRunPage.Splash -> StartupSplash()
                FirstRunPage.Welcome, FirstRunPage.Scan, FirstRunPage.Tools ->
                    WelcomeScreen(state.copy(page = page, busy = busy), viewModel::onEvent)
                FirstRunPage.FilesAccess -> FilesAccessScreen(state.copy(busy = busy), viewModel::onEvent)
                FirstRunPage.Main -> content()
            }
        }
        StartupError(state.error, Modifier.align(Alignment.BottomCenter).safeDrawingPadding())
    }
}

@Composable
private fun StartupError(error: UiMessage?, modifier: Modifier = Modifier) {
    val snackbar = remember { SnackbarHostState() }
    val text = error?.let {
        stringResource(R.string.first_run_save_error, it.title.asString(), it.codeLabel.asString())
    }
    LaunchedEffect(text) {
        if (text != null) snackbar.showSnackbar(text)
    }
    AppSnackbarHost(snackbar, modifier)
}

@Composable
private fun FilesAccessEffects(viewModel: FirstRunViewModel) {
    val context = LocalContext.current
    val settings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        viewModel.onEvent(FirstRunEvent.PermissionReturned)
    }
    val legacy = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.onEvent(FirstRunEvent.PermissionReturned)
    }
    CollectEffects(viewModel.effects) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                openAllFilesAccessSettings(context) { intent -> settings.launch(intent) }
            } else {
                legacy.launch(legacyStoragePermissions())
            }
        } catch (_: ActivityNotFoundException) {
            viewModel.onEvent(FirstRunEvent.PermissionReturned)
        } catch (_: SecurityException) {
            viewModel.onEvent(FirstRunEvent.PermissionReturned)
        }
    }
}
