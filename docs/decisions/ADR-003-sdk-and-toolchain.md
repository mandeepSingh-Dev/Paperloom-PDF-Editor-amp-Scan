# ADR-003 — SDK levels and toolchain

**Status:** Accepted · 2026-12-01

## Decision
| Item | Value |
|------|-------|
| minSdk | **28** (Android 9) — already set in the project |
| compileSdk / targetSdk | **37** |
| Android Gradle Plugin | 9.5.3 (uses AGP's built-in Kotlin support; no separate `kotlin-android` plugin) |
| Kotlin | 2.2.10 (Compose compiler plugin) |
| JVM target | Move from 11 to **17** in Phase 1 (matches the JDK AGP 9 needs and current library baselines) |
| Dependencies | Gradle version catalog `gradle/libs.versions.toml` only; no hard-coded versions in build files |

## Why minSdk 28
- Rev 1 of the plan said 24. 28 removes a lot of old-device edge cases (notification channels, adaptive icons, fonts, `PdfRenderer` behaviour) while still covering the large majority of active Android devices in India.
- ML Kit Document Scanner, Photo Picker (backported) and Play Billing all support it.

## Consequences
- Scoped storage rules (ADR-002) apply to most users anyway (Android 10+).
- Re-check minSdk once a year against Play Console's device stats.
