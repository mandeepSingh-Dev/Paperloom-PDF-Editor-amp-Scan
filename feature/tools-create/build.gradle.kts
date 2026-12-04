/**
 * Build file for `:feature:tools-create`.
 *
 * The create & scan tools of Phase 10: Images to PDF (P10.1), Blank PDF (from the Create sheet,
 * P10.2) and Scan with Scan review (P10.3). These tools take no input PDF, so they skip the file
 * picker: `:app` opens their screens straight from the Tools hub or Home's Create sheet. The shared
 * steps after them (Processing, Result, Save as) stay in `:feature:tools`, and `:app` chains them
 * (features never depend on each other, ADR-005). The PDF work runs in the tools' `ToolProcessor`s
 * in `:core:pdf`, started with the screen's `ToolOptions`.
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. On top of that this module needs the ML Kit
 * Document Scanner (Google Play services; the version lives in `gradle/libs.versions.toml`, ADR-004),
 * which opens Google's scanner UI from an Activity. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}

dependencies {
    // ML Kit Document Scanner (P10.3): full scanner UI with gallery import, returns page JPEGs.
    implementation(libs.mlkit.document.scanner)
}
