/**
 * Build file for `:core:pdf`.
 *
 * PDF engine: PdfBox-Android operations, page rendering with `PdfRenderer`, `CoordinateMapper`, `TempFileManager`, `PageOps` engine (Phase 4, ADR-004).
 *
 * Shared configuration (SDK levels, Java 17, namespace, test setup) comes from the
 * `paperloom.android.library` convention plugin in `build-logic`; this file only lists dependencies.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.library)
    alias(libs.plugins.paperloom.hilt)
}

dependencies {
    implementation(projects.core.domain)
    // Apache-2.0 PDF engine for editing operations (ADR-004). Initialised in P4.1.
    implementation(libs.pdfbox.android)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.mlkit.text.recognition.devanagari)
    implementation(libs.mlkit.translate)
    implementation(libs.kotlinx.coroutines.android)
    // String.toUri, createBitmap (lint UseKtx).
    implementation(libs.androidx.core.ktx)
}
