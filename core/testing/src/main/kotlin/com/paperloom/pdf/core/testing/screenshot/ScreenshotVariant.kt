/**
 * Screenshot helper used by every component and screen test (`core:testing`, P2.4).
 *
 * CLAUDE.md requires each screenshot in light and dark, at font scale 1.0 and 2.0. Instead of
 * repeating that in every test, call `captureVariants("primary_button") { PrimaryButton(...) }`
 * from a Robolectric test; it renders all four variants into `src/test/screenshots/`.
 *
 * The test class must use `@RunWith(RobolectricTestRunner::class)`; the module must apply the
 * `paperloom.android.screenshot` convention plugin (native graphics, Android resources).
 */
package com.paperloom.pdf.core.testing.screenshot

import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import org.robolectric.RuntimeEnvironment

/**
 * One rendering configuration.
 *
 * @property dark render with the system in dark mode (`isSystemInDarkTheme() == true`).
 * @property fontScale system font size multiplier; 2.0 is the largest Android offers.
 * @property suffix appended to the file name, e.g. `primary_button_dark_font200.png`.
 */
enum class ScreenshotVariant(val dark: Boolean, val fontScale: Float, val suffix: String) {
    Light(dark = false, fontScale = 1f, suffix = "light"),
    Dark(dark = true, fontScale = 1f, suffix = "dark"),
    LightLargeFont(dark = false, fontScale = 2f, suffix = "light_font200"),
    DarkLargeFont(dark = true, fontScale = 2f, suffix = "dark_font200");

    companion object {
        /** Folder (relative to the module) where screenshots are written and compared. */
        const val DIR = "src/test/screenshots"
    }
}

/**
 * Renders [content] once per [variants] entry and saves `<name>_<suffix>.png`.
 *
 * Each capture launches a fresh activity, so the qualifiers set here (night mode, font scale)
 * apply to that capture only.
 *
 * @param name file-name stem, lowercase with underscores, unique per module.
 * @param variants which variants to render; all four by default.
 * @param content the composable under test, already wrapped in the app theme by the caller.
 */
fun captureVariants(
    name: String,
    variants: List<ScreenshotVariant> = ScreenshotVariant.entries,
    content: @Composable () -> Unit
) {
    variants.forEach { variant ->
        RuntimeEnvironment.setQualifiers(if (variant.dark) "+night" else "+notnight")
        RuntimeEnvironment.setFontScale(variant.fontScale)
        captureRoboImage(filePath = "${ScreenshotVariant.DIR}/${name}_${variant.suffix}.png", content = content)
    }
}
