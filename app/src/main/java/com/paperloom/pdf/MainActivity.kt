/**
 * Single activity hosting all Compose UI (`:app` module).
 *
 * `@AndroidEntryPoint` lets Hilt inject into this activity and makes `hiltViewModel()` work in
 * the composables it hosts. The template greeting stays until the navigation shell replaces it
 * (P2.3); "open PDF" intent filters are added in P6.2.
 */
package com.paperloom.pdf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.paperloom.pdf.ui.theme.PDFEditorScanTheme
import dagger.hilt.android.AndroidEntryPoint

/** The app's only activity; sets up edge-to-edge drawing and the Compose content. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PDFEditorScanTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = "Android",
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
private fun GreetingPreview() {
    PDFEditorScanTheme {
        Greeting("Android")
    }
}
