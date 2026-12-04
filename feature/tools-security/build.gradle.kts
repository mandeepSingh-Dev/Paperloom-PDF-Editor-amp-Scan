/**
 * Build file for `:feature:tools-security`.
 *
 * The size & security tools of Phase 9: Compress (P9.1), Protect (P9.2) and Unlock / Remove
 * password (P9.3). Each tool's own configure screen lives here; the shared steps (file picker,
 * Processing, Result, Save as) stay in `:feature:tools`, and `:app` chains them (features never
 * depend on each other, ADR-005). The PDF work runs in the tools' `ToolProcessor`s in `:core:pdf`,
 * started through `ToolJobRepository` with the screen's `ToolOptions`; passwords travel through
 * the in-memory `ToolSecretStore` (ADR-010).
 *
 * Everything shared (Compose, Hilt, navigation, allowed core modules, screenshot setup) comes from
 * the `paperloom.android.feature` convention plugin. Module rules: see `README.md` and ADR-005.
 */

plugins {
    alias(libs.plugins.paperloom.android.feature)
}
