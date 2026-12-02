/**
 * Single activity hosting all Compose UI (`:app` module).
 *
 * `@AndroidEntryPoint` lets Hilt inject into this activity and makes `hiltViewModel()` work in
 * the composables it hosts. Content is the navigation shell `PaperloomApp` (P2.3), which replaced
 * the template greeting. `PaperloomTheme` (core:ui, P3.1) replaced the template theme;
 * "open PDF" intent filters are added in P6.2.
 */
package com.paperloom.pdf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.navigation.PaperloomApp
import dagger.hilt.android.AndroidEntryPoint

/** The app's only activity; sets up edge-to-edge drawing and the Compose content. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PaperloomTheme {
                PaperloomApp()
            }
        }
    }
}
