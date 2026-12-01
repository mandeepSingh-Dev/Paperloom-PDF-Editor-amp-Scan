/**
 * Build file for `:core:model`.
 *
 * Pure-Kotlin domain models with no behaviour beyond validation: `PdfDocumentRef`, `PageRange`, `Tool`, `ToolId`, `FileEntry` and similar.
 *
 * Shared configuration (Java 17 bytecode, JUnit) comes from the
 * `paperloom.jvm.library` convention plugin in `build-logic`; this file only lists dependencies.
 * Module rules: see `README.md` in this folder and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.jvm.library)
}

