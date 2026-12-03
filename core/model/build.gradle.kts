/**
 * Build file for `:core:model`.
 *
 * Pure-Kotlin domain models with no behaviour beyond validation: `PdfDocumentRef`, `PageRange`, `Tool`, `ToolId`, `FileEntry` and similar.
 *
 * Shared configuration (Java 17 bytecode, JUnit) comes from the
 * `paperloom.jvm.library` convention plugin in `build-logic`; this file only lists dependencies.
 * kotlinx-serialization (pure Kotlin) encodes `tool/ToolOptions` into one string, so a tool's
 * options can travel through navigation routes and WorkManager `Data` (session 8A).
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
}
