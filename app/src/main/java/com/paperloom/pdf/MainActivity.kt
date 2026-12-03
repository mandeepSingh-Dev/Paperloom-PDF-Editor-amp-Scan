/**
 * Single activity hosting all Compose UI (`:app` module).
 *
 * `@AndroidEntryPoint` lets Hilt inject into this activity and makes `hiltViewModel()` work in
 * the composables it hosts. Content is the navigation shell `PaperloomApp` (P2.3), which replaced
 * the template greeting. `PaperloomTheme` (core:ui, P3.1) replaced the template theme;
 * incoming VIEW and SEND PDF intents are parsed and handled in P6.2.
 */
package com.paperloom.pdf

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.intent.ExternalOpenParser
import com.paperloom.pdf.intent.ExternalOpenViewModel
import com.paperloom.pdf.navigation.PaperloomApp
import dagger.hilt.android.AndroidEntryPoint

/** The app's only activity; sets up edge-to-edge drawing, intent parsing, and Compose content. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val externalOpenViewModel: ExternalOpenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            ExternalOpenParser.parse(intent)?.let { ref ->
                externalOpenViewModel.handleExternalOpen(ref)
            }
        }

        setContent {
            PaperloomTheme {
                PaperloomApp(
                    externalOpenViewModel = externalOpenViewModel,
                    onFinishActivity = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ExternalOpenParser.parse(intent)?.let { ref ->
            externalOpenViewModel.handleExternalOpen(ref)
        }
    }
}
